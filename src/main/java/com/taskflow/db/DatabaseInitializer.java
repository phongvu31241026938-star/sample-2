package com.taskflow.db;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Initializes the database schema on first run.
 * Checks if tables exist and runs schema.sql if needed.
 */
public final class DatabaseInitializer {

    private DatabaseInitializer() {}

    /**
     * Initialize the database schema if tables do not exist.
     * This method should be called at application startup.
     */
    public static void init() {
        try (Connection conn = DBConnection.getInstance().getConnection()) {
            if (!tablesExist(conn)) {
                runSchemaScript(conn);
            }
            // Always run migrations to ensure schema is up-to-date
            runMigrations(conn);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to initialize database", e);
        }
    }

    /**
     * Check if required tables exist in the database.
     */
    private static boolean tablesExist(Connection conn) throws SQLException {
        // Check one known table is enough
        String checkQuery = "SELECT name FROM sqlite_master WHERE type='table' AND name='users'";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(checkQuery)) {
            return rs.next();
        }
    }

    /**
     * Execute the schema.sql script to create database tables.
     */
    private static void runSchemaScript(Connection conn) {
        try (InputStream is = DatabaseInitializer.class.getResourceAsStream("/db/schema.sql")) {
            if (is == null) {
                throw new IllegalStateException("schema.sql not found. Expected at src/main/resources/db/schema.sql");
            }

            String sql = readAll(is);

            // Split by semicolon; execute each statement
            String[] parts = sql.split(";");
            try (Statement stmt = conn.createStatement()) {
                for (String part : parts) {
                    String s = stripLineComments(part).trim();
                    if (!s.isEmpty()) {
                        stmt.execute(s);
                    }
                }
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to execute schema.sql", e);
        }
    }

    private static String readAll(InputStream is) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append('\n');
            }
        }
        return sb.toString();
    }

    /**
     * Remove '-- comment' parts line-by-line to avoid breaking SQL execution.
     */
    private static String stripLineComments(String sqlChunk) {
        String[] lines = sqlChunk.split("\\R");
        StringBuilder out = new StringBuilder();
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.startsWith("--")) continue;
            int idx = line.indexOf("--");
            out.append(idx >= 0 ? line.substring(0, idx) : line).append('\n');
        }
        return out.toString();
    }

    /**
     * Run database migrations to add new columns or update schema.
     * This is idempotent and safe to run on every startup.
     */
    private static void runMigrations(Connection conn) throws SQLException {
        // Migration 1: Add archived_at and completed_at columns if they don't exist
        addColumnIfNotExists(conn, "tasks", "archived_at", "TEXT");
        addColumnIfNotExists(conn, "tasks", "completed_at", "TEXT");
        addColumnIfNotExists(conn, "tasks", "is_completed", "INTEGER NOT NULL DEFAULT 0");
        
        // Migration 2: Add repeat end date and days of week
        addColumnIfNotExists(conn, "tasks", "repeat_end_date", "TEXT");
        addColumnIfNotExists(conn, "tasks", "repeat_days_of_week", "TEXT");
    }

    /**
     * Check if a column exists in a table using PRAGMA table_info.
     */
    private static boolean columnExists(Connection conn, String tableName, String columnName) throws SQLException {
        String sql = "PRAGMA table_info(" + tableName + ")";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                String name = rs.getString("name");
                if (columnName.equalsIgnoreCase(name)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Add a column to a table if it doesn't already exist.
     * Uses ALTER TABLE ADD COLUMN which is safe and idempotent.
     */
    private static void addColumnIfNotExists(Connection conn, String tableName, String columnName, String columnType) throws SQLException {
        if (!columnExists(conn, tableName, columnName)) {
            String sql = "ALTER TABLE " + tableName + " ADD COLUMN " + columnName + " " + columnType;
            try (Statement stmt = conn.createStatement()) {
                stmt.execute(sql);
                System.out.println("Added column: " + tableName + "." + columnName);
            }
        }
    }
}
