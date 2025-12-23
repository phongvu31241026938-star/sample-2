package com.taskflow.dao;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Scanner;

public class DatabaseConnection {
    private static final String DB_NAME = "taskflow.db";
    private static final String DB_URL = "jdbc:sqlite:" + DB_NAME;
    private static Connection connection;

    private DatabaseConnection() {
    }

    /**
     * Get the absolute path to the SQLite database file.
     * Useful for DEV debugging and manual database inspection.
     * 
     * @return absolute path to the database file
     */
    public static String getDatabasePath() {
        try {
            Path dbPath = Paths.get(DB_NAME).toAbsolutePath();
            return dbPath.toString();
        } catch (Exception e) {
            return DB_NAME; // Fallback to relative path
        }
    }

    /**
     * [DEV ONLY] Delete the database file to force schema re-initialization.
     * WARNING: This deletes all data! Use only for development/testing.
     * 
     * @return true if file was deleted, false if file didn't exist
     * @throws RuntimeException if deletion fails
     */
    public static boolean resetDatabase() {
        try {
            // Close connection first if open
            if (connection != null && !connection.isClosed()) {
                connection.close();
                connection = null;
            }

            Path dbPath = Paths.get(DB_NAME);
            if (Files.exists(dbPath)) {
                Files.delete(dbPath);
                System.out.println("[DEV] Reset DB: deleted " + dbPath.toAbsolutePath());
                return true;
            } else {
                System.out.println("[DEV] Reset DB: file not found at " + dbPath.toAbsolutePath());
                return false;
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to reset database: " + e.getMessage(), e);
        }
    }

    public static Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            connection = DriverManager.getConnection(DB_URL);
            initializeDatabase();
        }
        return connection;
    }

    private static void initializeDatabase() {
        try {
            // Check if database file exists and has tables
            Path dbPath = Paths.get(DB_NAME);
            boolean isNewDatabase = !Files.exists(dbPath) || Files.size(dbPath) == 0;

            if (isNewDatabase) {
                System.out.println("Initializing database...");
                executeSQLScript();
            } else {
                // Run migrations for existing databases
                runMigrations();
            }
        } catch (Exception e) {
            System.err.println("Error initializing database: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Run database migrations for existing databases.
     * Safely adds new columns without losing data.
     */
    private static void runMigrations() {
        System.out.println("Running database migrations...");
        try (Statement stmt = connection.createStatement()) {
            // Migration 1: Add archive/complete columns to tasks table
            var rs = stmt.executeQuery("PRAGMA table_info(tasks)");
            boolean hasIsCompleted = false;
            boolean hasCompletedAt = false;
            boolean hasArchivedAt = false;
            
            while (rs.next()) {
                String columnName = rs.getString("name");
                if ("is_completed".equals(columnName)) hasIsCompleted = true;
                if ("completed_at".equals(columnName)) hasCompletedAt = true;
                if ("archived_at".equals(columnName)) hasArchivedAt = true;
            }
            rs.close();
            
            System.out.println("Current schema status: is_completed=" + hasIsCompleted + 
                             ", completed_at=" + hasCompletedAt + ", archived_at=" + hasArchivedAt);
            
            // Add missing columns
            if (!hasIsCompleted) {
                stmt.execute("ALTER TABLE tasks ADD COLUMN is_completed INTEGER NOT NULL DEFAULT 0");
                System.out.println("✓ Migration: Added is_completed column to tasks table");
            }
            
            if (!hasCompletedAt) {
                stmt.execute("ALTER TABLE tasks ADD COLUMN completed_at TEXT NULL");
                System.out.println("✓ Migration: Added completed_at column to tasks table");
            }
            
            if (!hasArchivedAt) {
                stmt.execute("ALTER TABLE tasks ADD COLUMN archived_at TEXT NULL");
                System.out.println("✓ Migration: Added archived_at column to tasks table");
            }
            
            // Verification log
            if (hasIsCompleted && hasCompletedAt && hasArchivedAt) {
                System.out.println("✓ DB migration ok: all required columns present");
            } else {
                System.out.println("✓ DB migration completed: schema updated successfully");
            }
            
        } catch (SQLException e) {
            System.err.println("✗ CRITICAL: Migration failed: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Database migration failed - cannot continue", e);
        }
    }

    private static void executeSQLScript() {
        try (InputStream inputStream = DatabaseConnection.class.getResourceAsStream("/schema.sql")) {
            if (inputStream == null) {
                throw new RuntimeException("schema.sql not found in resources");
            }

            Scanner scanner = new Scanner(inputStream).useDelimiter(";");
            Statement statement = connection.createStatement();

            while (scanner.hasNext()) {
                String sql = scanner.next().trim();
                if (!sql.isEmpty()) {
                    statement.execute(sql);
                }
            }

            statement.close();
            scanner.close();
            System.out.println("Database initialized successfully.");
        } catch (Exception e) {
            System.err.println("Error executing SQL script: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Failed to initialize database", e);
        }
    }

    public static void closeConnection() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                System.out.println("Database connection closed.");
            }
        } catch (SQLException e) {
            System.err.println("Error closing database connection: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
