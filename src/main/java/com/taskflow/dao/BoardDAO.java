package com.taskflow.dao;

import com.taskflow.db.DBConnection;
import com.taskflow.model.Board;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class BoardDAO {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * List all boards (single-user app, so no userId filter needed).
     */
    public List<Board> listBoards() throws SQLException {
        String sql = "SELECT * FROM boards ORDER BY created_at DESC";
        List<Board> boards = new ArrayList<>();
        try (Connection conn = DBConnection.getInstance().getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                boards.add(mapResultSetToBoard(rs));
            }
        }
        return boards;
    }

    /**
     * Create a new board with the given name.
     */
    public Board create(String name) throws SQLException {
        String sql = "INSERT INTO boards (name) VALUES (?)";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, name);
            pstmt.executeUpdate();

            ResultSet rs = pstmt.getGeneratedKeys();
            if (rs.next()) {
                return findById(rs.getInt(1));
            }
        }
        return null;
    }

    /**
     * Rename a board.
     */
    public void rename(Integer id, String name) throws SQLException {
        String sql = "UPDATE boards SET name = ? WHERE id = ?";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, name);
            pstmt.setInt(2, id);
            pstmt.executeUpdate();
        }
    }

    /**
     * Find all boards (single-user MVP - no user filtering needed).
     */
    public List<Board> findAll() throws SQLException {
        String sql = "SELECT * FROM boards ORDER BY id ASC";
        List<Board> boards = new ArrayList<>();
        try (Connection conn = DBConnection.getInstance().getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                boards.add(mapResultSetToBoard(rs));
            }
        }
        return boards;
    }

    public Board findById(Integer id) throws SQLException {
        String sql = "SELECT * FROM boards WHERE id = ?";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return mapResultSetToBoard(rs);
            }
        }
        return null;
    }

    public void update(Board board) throws SQLException {
        String sql = "UPDATE boards SET name = ? WHERE id = ?";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, board.getName());
            pstmt.setInt(2, board.getId());
            pstmt.executeUpdate();
        }
    }

    public void delete(Integer id) throws SQLException {
        String sql = "DELETE FROM boards WHERE id = ?";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            pstmt.executeUpdate();
        }
    }

    private Board mapResultSetToBoard(ResultSet rs) throws SQLException {
        Board board = new Board();
        board.setId(rs.getInt("id"));
        
        // user_id and position may not exist in single-user schema
        try {
            board.setUserId(rs.getInt("user_id"));
        } catch (SQLException e) {
            board.setUserId(null); // Column doesn't exist, ignore
        }
        
        board.setName(rs.getString("name"));
        
        try {
            board.setPosition(rs.getInt("position"));
        } catch (SQLException e) {
            board.setPosition(0); // Column doesn't exist, default to 0
        }

        String createdAtStr = rs.getString("created_at");
        if (createdAtStr != null) {
            board.setCreatedAt(LocalDateTime.parse(createdAtStr, FORMATTER));
        }

        return board;
    }
}
