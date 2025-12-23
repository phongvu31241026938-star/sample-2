package com.taskflow.dao;

import com.taskflow.model.ChecklistItem;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for checklist items.
 */
public class ChecklistItemDAO {
    private final Connection connection;

    public ChecklistItemDAO(Connection connection) {
        this.connection = connection;
    }

    /**
     * Create a new checklist item.
     */
    public ChecklistItem create(ChecklistItem item) throws SQLException {
        String sql = "INSERT INTO checklist_items (task_id, title, is_completed, position) VALUES (?, ?, ?, ?)";
        
        try (PreparedStatement stmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, item.getTaskId());
            stmt.setString(2, item.getTitle());
            stmt.setBoolean(3, item.isCompleted());
            stmt.setInt(4, item.getPosition());
            
            stmt.executeUpdate();
            
            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    item.setId(generatedKeys.getInt(1));
                }
            }
        }
        
        return item;
    }

    /**
     * Get all checklist items for a task.
     */
    public List<ChecklistItem> getByTaskId(Integer taskId) throws SQLException {
        List<ChecklistItem> items = new ArrayList<>();
        String sql = "SELECT * FROM checklist_items WHERE task_id = ? ORDER BY position";
        
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, taskId);
            
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    items.add(mapResultSetToItem(rs));
                }
            }
        }
        
        return items;
    }

    /**
     * Update a checklist item.
     */
    public void update(ChecklistItem item) throws SQLException {
        String sql = "UPDATE checklist_items SET title = ?, is_completed = ?, position = ? WHERE id = ?";
        
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, item.getTitle());
            stmt.setBoolean(2, item.isCompleted());
            stmt.setInt(3, item.getPosition());
            stmt.setInt(4, item.getId());
            
            stmt.executeUpdate();
        }
    }

    /**
     * Delete a checklist item.
     */
    public void delete(Integer id) throws SQLException {
        String sql = "DELETE FROM checklist_items WHERE id = ?";
        
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, id);
            stmt.executeUpdate();
        }
    }

    /**
     * Delete all checklist items for a task.
     */
    public void deleteByTaskId(Integer taskId) throws SQLException {
        String sql = "DELETE FROM checklist_items WHERE task_id = ?";
        
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, taskId);
            stmt.executeUpdate();
        }
    }

    /**
     * Get completion percentage for a task's checklist.
     */
    public int getCompletionPercentage(Integer taskId) throws SQLException {
        String sql = "SELECT COUNT(*) as total, SUM(is_completed) as completed FROM checklist_items WHERE task_id = ?";
        
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, taskId);
            
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    int total = rs.getInt("total");
                    int completed = rs.getInt("completed");
                    
                    if (total == 0) return 0;
                    return (int) Math.round((completed * 100.0) / total);
                }
            }
        }
        
        return 0;
    }

    /**
     * Map ResultSet to ChecklistItem.
     */
    private ChecklistItem mapResultSetToItem(ResultSet rs) throws SQLException {
        ChecklistItem item = new ChecklistItem();
        item.setId(rs.getInt("id"));
        item.setTaskId(rs.getInt("task_id"));
        item.setTitle(rs.getString("title"));
        item.setCompleted(rs.getBoolean("is_completed"));
        item.setPosition(rs.getInt("position"));
        
        String createdAtStr = rs.getString("created_at");
        if (createdAtStr != null) {
            item.setCreatedAt(LocalDateTime.parse(createdAtStr.replace(" ", "T")));
        }
        
        return item;
    }
}
