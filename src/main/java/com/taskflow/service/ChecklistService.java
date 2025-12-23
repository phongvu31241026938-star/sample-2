package com.taskflow.service;

import com.taskflow.dao.ChecklistItemDAO;
import com.taskflow.dao.DatabaseConnection;
import com.taskflow.model.ChecklistItem;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Service class for managing checklist items.
 */
public class ChecklistService {
    private final ChecklistItemDAO checklistItemDAO;

    public ChecklistService() {
        try {
            Connection connection = DatabaseConnection.getConnection();
            this.checklistItemDAO = new ChecklistItemDAO(connection);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to initialize ChecklistService", e);
        }
    }

    /**
     * Create a new checklist item.
     */
    public ChecklistItem createItem(ChecklistItem item) throws SQLException {
        return checklistItemDAO.create(item);
    }

    /**
     * Get all checklist items for a task.
     */
    public List<ChecklistItem> getItemsByTaskId(Integer taskId) throws SQLException {
        return checklistItemDAO.getByTaskId(taskId);
    }

    /**
     * Update a checklist item.
     */
    public void updateItem(ChecklistItem item) throws SQLException {
        checklistItemDAO.update(item);
    }

    /**
     * Delete a checklist item.
     */
    public void deleteItem(Integer id) throws SQLException {
        checklistItemDAO.delete(id);
    }

    /**
     * Get completion percentage for a task.
     */
    public int getCompletionPercentage(Integer taskId) throws SQLException {
        return checklistItemDAO.getCompletionPercentage(taskId);
    }

    /**
     * Toggle checklist item completion status.
     */
    public void toggleCompletion(ChecklistItem item) throws SQLException {
        item.setCompleted(!item.isCompleted());
        checklistItemDAO.update(item);
    }
}
