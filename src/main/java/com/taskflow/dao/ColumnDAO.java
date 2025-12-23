package com.taskflow.dao;

import com.taskflow.db.DBConnection;
import com.taskflow.model.Column;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ColumnDAO {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * List all columns for a board, ordered by position.
     */
    public List<Column> listByBoard(Integer boardId) throws SQLException {
        return findByBoardId(boardId);
    }

    /**
     * Create a new column with the given title in the specified board.
     */
    public Column create(Integer boardId, String title) throws SQLException {
        // Get max position
        int nextPosition = 0;
        String maxPosSql = "SELECT COALESCE(MAX(position), -1) + 1 FROM columns WHERE board_id = ?";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(maxPosSql)) {
            pstmt.setInt(1, boardId);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                nextPosition = rs.getInt(1);
            }
        }

        String sql = "INSERT INTO columns (board_id, title, position) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setInt(1, boardId);
            pstmt.setString(2, title);
            pstmt.setInt(3, nextPosition);
            pstmt.executeUpdate();

            ResultSet rs = pstmt.getGeneratedKeys();
            if (rs.next()) {
                return findById(rs.getInt(1));
            }
        }
        return null;
    }

    /**
     * Rename a column.
     */
    public void rename(Integer id, String title) throws SQLException {
        String sql = "UPDATE columns SET title = ? WHERE id = ?";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, title);
            pstmt.setInt(2, id);
            pstmt.executeUpdate();
        }
    }

    /**
     * Reorder columns in a board. Transaction-safe.
     * @param boardId the board ID
     * @param orderedColumnIds list of column IDs in desired order
     */
    public void reorderColumns(Integer boardId, List<Integer> orderedColumnIds) throws SQLException {
        Connection conn = DBConnection.getInstance().getConnection();
        boolean originalAutoCommit = conn.getAutoCommit();
        try {
            conn.setAutoCommit(false);

            String sql = "UPDATE columns SET position = ? WHERE id = ? AND board_id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                for (int i = 0; i < orderedColumnIds.size(); i++) {
                    pstmt.setInt(1, i);
                    pstmt.setInt(2, orderedColumnIds.get(i));
                    pstmt.setInt(3, boardId);
                    pstmt.addBatch();
                }
                pstmt.executeBatch();
            }

            conn.commit();
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(originalAutoCommit);
        }
    }

    // Keep old create method for compatibility
    public Column create(Column column) throws SQLException {
        String sql = "INSERT INTO columns (board_id, title, position) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setInt(1, column.getBoardId());
            pstmt.setString(2, column.getName());
            pstmt.setInt(3, column.getPosition());
            pstmt.executeUpdate();

            ResultSet rs = pstmt.getGeneratedKeys();
            if (rs.next()) {
                return findById(rs.getInt(1));
            }
        }
        return null;
    }

    public Column findById(Integer id) throws SQLException {
        String sql = "SELECT * FROM columns WHERE id = ?";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return mapResultSetToColumn(rs);
            }
        }
        return null;
    }

    public List<Column> findByBoardId(Integer boardId) throws SQLException {
        String sql = "SELECT * FROM columns WHERE board_id = ? ORDER BY position ASC";
        List<Column> columns = new ArrayList<>();
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, boardId);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                columns.add(mapResultSetToColumn(rs));
            }
        }
        return columns;
    }

    public void update(Column column) throws SQLException {
        String sql = "UPDATE columns SET title = ?, position = ? WHERE id = ?";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, column.getName());
            pstmt.setInt(2, column.getPosition());
            pstmt.setInt(3, column.getId());
            pstmt.executeUpdate();
        }
    }

    public void delete(Integer id) throws SQLException {
        String sql = "DELETE FROM columns WHERE id = ?";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            pstmt.executeUpdate();
        }
    }

    private Column mapResultSetToColumn(ResultSet rs) throws SQLException {
        Column column = new Column();
        column.setId(rs.getInt("id"));
        column.setBoardId(rs.getInt("board_id"));
        column.setName(rs.getString("title"));
        column.setPosition(rs.getInt("position"));

        String createdAtStr = rs.getString("created_at");
        if (createdAtStr != null) {
            column.setCreatedAt(LocalDateTime.parse(createdAtStr, FORMATTER));
        }

        return column;
    }
}
