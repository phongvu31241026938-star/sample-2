package com.taskflow.dao;

import com.taskflow.db.DBConnection;
import com.taskflow.model.RepeatType;
import com.taskflow.model.RepeatUnit;
import com.taskflow.model.Task;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class TaskDAO {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * List all tasks in a column, ordered by position.
     */
    public List<Task> listByColumn(Integer columnId) throws SQLException {
        return findByColumnId(columnId);
    }

    public Task create(Task task) throws SQLException {
        String sql = "INSERT INTO tasks (column_id, title, description, position, due_date, " +
                "repeat_type, repeat_interval, repeat_unit, repeat_end_date, repeat_days_of_week, duration_minutes, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            // Handle NULL column_id for inbox tasks
            if (task.getColumnId() == null) {
                pstmt.setNull(1, Types.INTEGER);
            } else {
                pstmt.setInt(1, task.getColumnId());
            }
            pstmt.setString(2, task.getTitle());
            pstmt.setString(3, task.getDescription());
            pstmt.setInt(4, task.getPosition());
            
            // Combine LocalDate and LocalTime into LocalDateTime for storage
            if (task.getDueDate() != null) {
                LocalDateTime dueDateTime = task.getDueTime() != null 
                    ? task.getDueDate().atTime(task.getDueTime())
                    : task.getDueDate().atStartOfDay();
                pstmt.setString(5, dueDateTime.format(FORMATTER));
            } else {
                pstmt.setString(5, null);
            }
            
            pstmt.setString(6, task.getRepeatType().name());
            
            // Handle NULL repeat fields when RepeatType is NONE
            if (task.getRepeatType() == RepeatType.NONE || task.getRepeatInterval() == null) {
                pstmt.setNull(7, Types.INTEGER);
            } else {
                pstmt.setInt(7, task.getRepeatInterval());
            }
            
            if (task.getRepeatType() == RepeatType.NONE || task.getRepeatUnit() == null) {
                pstmt.setNull(8, Types.VARCHAR);
            } else {
                pstmt.setString(8, task.getRepeatUnit().name());
            }
            
            // Handle repeat_end_date
            if (task.getRepeatEndDate() != null) {
                pstmt.setString(9, task.getRepeatEndDate().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")));
            } else {
                pstmt.setNull(9, Types.VARCHAR);
            }
            
            // Handle repeat_days_of_week (comma-separated)
            if (task.getRepeatDaysOfWeek() != null && !task.getRepeatDaysOfWeek().isEmpty()) {
                String daysStr = task.getRepeatDaysOfWeek().stream()
                    .map(Enum::name)
                    .sorted()
                    .collect(java.util.stream.Collectors.joining(","));
                pstmt.setString(10, daysStr);
            } else {
                pstmt.setNull(10, Types.VARCHAR);
            }
            
            // Handle NULL duration_minutes
            if (task.getDurationMinutes() == null) {
                pstmt.setNull(11, Types.INTEGER);
            } else {
                pstmt.setInt(11, task.getDurationMinutes());
            }
            
            pstmt.setString(12, LocalDateTime.now().format(FORMATTER));
            pstmt.executeUpdate();

            ResultSet rs = pstmt.getGeneratedKeys();
            if (rs.next()) {
                return findById(rs.getInt(1));
            }
        }
        return null;
    }

    public Task findById(Integer id) throws SQLException {
        String sql = "SELECT * FROM tasks WHERE id = ? AND archived_at IS NULL";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return mapResultSetToTask(rs);
            }
        }
        return null;
    }

    public List<Task> findByColumnId(Integer columnId) throws SQLException {
        String sql = "SELECT * FROM tasks WHERE column_id = ? AND archived_at IS NULL ORDER BY position ASC";
        List<Task> tasks = new ArrayList<>();
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, columnId);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                tasks.add(mapResultSetToTask(rs));
            }
        }
        return tasks;
    }

    /**
     * Find all inbox tasks (tasks not assigned to any column).
     * Returns tasks ordered by creation date (most recent first).
     */
    public List<Task> findInboxTasks() throws SQLException {
        String sql = "SELECT * FROM tasks WHERE column_id IS NULL AND archived_at IS NULL ORDER BY created_at DESC";
        List<Task> tasks = new ArrayList<>();
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                tasks.add(mapResultSetToTask(rs));
            }
        }
        return tasks;
    }

    /**
     * Find tasks scheduled for a specific date (with specific time, not all-day).
     * Returns tasks where due_date matches the date and time is NOT 00:00:00.
     * 
     * @param date the target date
     * @return list of scheduled tasks for that date
     */
    public List<Task> findScheduledTasksByDate(java.time.LocalDate date) throws SQLException {
        String datePrefix = date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        // Match date and ensure time is NOT 00:00:00 (all-day tasks have 00:00:00)
        String sql = "SELECT * FROM tasks WHERE due_date LIKE ? AND due_date NOT LIKE ? AND archived_at IS NULL ORDER BY due_date ASC";
        List<Task> tasks = new ArrayList<>();
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, datePrefix + "%");
            pstmt.setString(2, datePrefix + " 00:00:00");
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                tasks.add(mapResultSetToTask(rs));
            }
        }
        return tasks;
    }

    /**
     * Find all-day tasks for a specific date (date set but no specific time).
     * Returns tasks where due_date matches the date and time is 00:00:00.
     * 
     * @param date the target date
     * @return list of all-day tasks for that date
     */
    public List<Task> findAllDayTasksByDate(java.time.LocalDate date) throws SQLException {
        String dateString = date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) + " 00:00:00";
        String sql = "SELECT * FROM tasks WHERE due_date = ? AND archived_at IS NULL ORDER BY created_at ASC";
        List<Task> tasks = new ArrayList<>();
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, dateString);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                tasks.add(mapResultSetToTask(rs));
            }
        }
        return tasks;
    }

    public List<Task> searchByTitle(String searchTerm) throws SQLException {
        String sql = "SELECT * FROM tasks WHERE title LIKE ? AND archived_at IS NULL ORDER BY created_at DESC";
        List<Task> tasks = new ArrayList<>();
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, "%" + searchTerm + "%");
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                tasks.add(mapResultSetToTask(rs));
            }
        }
        return tasks;
    }

    /**
     * Find all repeating tasks (tasks with repeat_type != 'NONE').
     * Used for generating occurrences in planner view.
     * 
     * @return list of all repeating tasks
     */
    public List<Task> findAllRepeatingTasks() throws SQLException {
        String sql = "SELECT * FROM tasks WHERE repeat_type != 'NONE' AND archived_at IS NULL ORDER BY due_date ASC";
        List<Task> tasks = new ArrayList<>();
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                tasks.add(mapResultSetToTask(rs));
            }
        }
        return tasks;
    }

    public void update(Task task) throws SQLException {
        String sql = "UPDATE tasks SET column_id = ?, title = ?, description = ?, position = ?, " +
                "due_date = ?, repeat_type = ?, repeat_interval = ?, repeat_unit = ?, repeat_end_date = ?, repeat_days_of_week = ?, duration_minutes = ?, " +
                "is_completed = ?, completed_at = ?, archived_at = ?, updated_at = ? WHERE id = ?";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            // Handle NULL column_id for inbox tasks
            if (task.getColumnId() == null) {
                pstmt.setNull(1, Types.INTEGER);
            } else {
                pstmt.setInt(1, task.getColumnId());
            }
            pstmt.setString(2, task.getTitle());
            pstmt.setString(3, task.getDescription());
            pstmt.setInt(4, task.getPosition());
            
            // Combine LocalDate and LocalTime into LocalDateTime for storage
            if (task.getDueDate() != null) {
                LocalDateTime dueDateTime = task.getDueTime() != null 
                    ? task.getDueDate().atTime(task.getDueTime())
                    : task.getDueDate().atStartOfDay();
                pstmt.setString(5, dueDateTime.format(FORMATTER));
            } else {
                pstmt.setString(5, null);
            }
            
            pstmt.setString(6, task.getRepeatType().name());
            
            // Handle NULL repeat fields when RepeatType is NONE
            if (task.getRepeatType() == RepeatType.NONE || task.getRepeatInterval() == null) {
                pstmt.setNull(7, Types.INTEGER);
            } else {
                pstmt.setInt(7, task.getRepeatInterval());
            }
            
            if (task.getRepeatType() == RepeatType.NONE || task.getRepeatUnit() == null) {
                pstmt.setNull(8, Types.VARCHAR);
            } else {
                pstmt.setString(8, task.getRepeatUnit().name());
            }
            
            // Handle repeat_end_date
            if (task.getRepeatEndDate() != null) {
                pstmt.setString(9, task.getRepeatEndDate().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")));
            } else {
                pstmt.setNull(9, Types.VARCHAR);
            }
            
            // Handle repeat_days_of_week (comma-separated)
            if (task.getRepeatDaysOfWeek() != null && !task.getRepeatDaysOfWeek().isEmpty()) {
                String daysStr = task.getRepeatDaysOfWeek().stream()
                    .map(Enum::name)
                    .sorted()
                    .collect(java.util.stream.Collectors.joining(","));
                pstmt.setString(10, daysStr);
            } else {
                pstmt.setNull(10, Types.VARCHAR);
            }
            
            // Handle NULL duration_minutes
            if (task.getDurationMinutes() == null) {
                pstmt.setNull(11, Types.INTEGER);
            } else {
                pstmt.setInt(11, task.getDurationMinutes());
            }
            
            // Archive/complete fields
            pstmt.setInt(12, task.isCompleted() ? 1 : 0);
            
            if (task.getCompletedAt() != null) {
                pstmt.setString(13, task.getCompletedAt().format(FORMATTER));
            } else {
                pstmt.setNull(13, Types.VARCHAR);
            }
            
            if (task.getArchivedAt() != null) {
                pstmt.setString(14, task.getArchivedAt().format(FORMATTER));
            } else {
                pstmt.setNull(14, Types.VARCHAR);
            }
            
            pstmt.setString(15, LocalDateTime.now().format(FORMATTER));
            pstmt.setInt(16, task.getId());
            pstmt.executeUpdate();
        }
    }

    public void updatePosition(Integer taskId, Integer columnId, Integer position) throws SQLException {
        String sql = "UPDATE tasks SET column_id = ?, position = ?, updated_at = ? WHERE id = ?";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, columnId);
            pstmt.setInt(2, position);
            pstmt.setString(3, LocalDateTime.now().format(FORMATTER));
            pstmt.setInt(4, taskId);
            pstmt.executeUpdate();
        }
    }

    public void delete(Integer id) throws SQLException {
        String sql = "DELETE FROM tasks WHERE id = ?";
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            pstmt.executeUpdate();
        }
    }

    /**
     * Reorder tasks within a column. Transaction-safe.
     * @param columnId the column ID
     * @param orderedTaskIds list of task IDs in desired order
     */
    public void reorderTasks(Integer columnId, List<Integer> orderedTaskIds) throws SQLException {
        Connection conn = DBConnection.getInstance().getConnection();
        boolean originalAutoCommit = conn.getAutoCommit();
        try {
            conn.setAutoCommit(false);

            String sql = "UPDATE tasks SET position = ?, updated_at = ? WHERE id = ? AND column_id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                String timestamp = LocalDateTime.now().format(FORMATTER);
                for (int i = 0; i < orderedTaskIds.size(); i++) {
                    pstmt.setInt(1, i);
                    pstmt.setString(2, timestamp);
                    pstmt.setInt(3, orderedTaskIds.get(i));
                    pstmt.setInt(4, columnId);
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

    /**
     * Move a task to a different column at a specific position. Transaction-safe.
     * @param taskId the task ID to move
     * @param targetColumnId the target column ID
     * @param targetIndex the target position (0-based index, will be clamped to valid range)
     */
    public void moveTask(Integer taskId, Integer targetColumnId, Integer targetIndex) throws SQLException {
        Connection conn = DBConnection.getInstance().getConnection();
        boolean originalAutoCommit = conn.getAutoCommit();
        try {
            conn.setAutoCommit(false);

            // Get source column ID
            Integer sourceColumnId = null;
            String getSourceSql = "SELECT column_id FROM tasks WHERE id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(getSourceSql)) {
                pstmt.setInt(1, taskId);
                ResultSet rs = pstmt.executeQuery();
                if (rs.next()) {
                    sourceColumnId = rs.getInt("column_id");
                }
            }

            if (sourceColumnId == null) {
                throw new SQLException("Task not found: " + taskId);
            }

            // Get target column size to clamp index
            List<Task> targetTasks = findByColumnId(targetColumnId);
            int targetSize = targetTasks.size();
            if (!sourceColumnId.equals(targetColumnId)) {
                targetSize++; // Account for the moved task being added
            }
            
            // Clamp targetIndex to valid range [0, targetSize-1]
            int clampedIndex = targetIndex;
            if (clampedIndex < 0) {
                clampedIndex = 0;
            } else if (clampedIndex >= targetSize) {
                clampedIndex = targetSize - 1;
            }

            String timestamp = LocalDateTime.now().format(FORMATTER);

            // Move the task to new column and position
            String moveSql = "UPDATE tasks SET column_id = ?, position = ?, updated_at = ? WHERE id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(moveSql)) {
                pstmt.setInt(1, targetColumnId);
                pstmt.setInt(2, clampedIndex);
                pstmt.setString(3, timestamp);
                pstmt.setInt(4, taskId);
                pstmt.executeUpdate();
            }

            // Reorder tasks in source column (if different from target)
            if (!sourceColumnId.equals(targetColumnId)) {
                String reorderSourceSql = "UPDATE tasks SET position = position - 1, updated_at = ? " +
                        "WHERE column_id = ? AND id != ? AND position > " +
                        "(SELECT position FROM (SELECT position FROM tasks WHERE id = ?) AS temp)";
                // Note: SQLite doesn't support this complex subquery well, so use simpler approach
                List<Task> sourceTasks = findByColumnId(sourceColumnId);
                String updatePosSql = "UPDATE tasks SET position = ?, updated_at = ? WHERE id = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(updatePosSql)) {
                    int pos = 0;
                    for (Task t : sourceTasks) {
                        if (!t.getId().equals(taskId)) {
                            pstmt.setInt(1, pos++);
                            pstmt.setString(2, timestamp);
                            pstmt.setInt(3, t.getId());
                            pstmt.addBatch();
                        }
                    }
                    pstmt.executeBatch();
                }
            }

            // Reorder tasks in target column to make room
            targetTasks = findByColumnId(targetColumnId);
            String updatePosSql = "UPDATE tasks SET position = ?, updated_at = ? WHERE id = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(updatePosSql)) {
                int pos = 0;
                for (Task t : targetTasks) {
                    if (t.getId().equals(taskId)) {
                        // Already updated above
                        continue;
                    }
                    if (pos == clampedIndex) {
                        pos++; // Skip the position for moved task
                    }
                    pstmt.setInt(1, pos++);
                    pstmt.setString(2, timestamp);
                    pstmt.setInt(3, t.getId());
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

    /**
     * Search tasks by title within a specific board.
     * @param boardId the board ID
     * @param keyword the search keyword
     * @return list of matching tasks
     */
    public List<Task> searchTasksInBoard(Integer boardId, String keyword) throws SQLException {
        String sql = "SELECT t.* FROM tasks t " +
                "INNER JOIN columns c ON t.column_id = c.id " +
                "WHERE c.board_id = ? AND t.title LIKE ? " +
                "ORDER BY t.created_at DESC";
        List<Task> tasks = new ArrayList<>();
        try (Connection conn = DBConnection.getInstance().getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, boardId);
            pstmt.setString(2, "%" + keyword + "%");
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                tasks.add(mapResultSetToTask(rs));
            }
        }
        return tasks;
    }

    private Task mapResultSetToTask(ResultSet rs) throws SQLException {
        Task task = new Task();
        task.setId(rs.getInt("id"));
        
        // Handle NULL column_id for inbox tasks
        int columnId = rs.getInt("column_id");
        task.setColumnId(rs.wasNull() ? null : columnId);
        
        task.setTitle(rs.getString("title"));
        task.setDescription(rs.getString("description"));
        task.setPosition(rs.getInt("position"));

        String dueDateStr = rs.getString("due_date");
        if (dueDateStr != null && !dueDateStr.isEmpty()) {
            LocalDateTime dueDateTime = LocalDateTime.parse(dueDateStr, FORMATTER);
            task.setDueDate(dueDateTime.toLocalDate());
            task.setDueTime(dueDateTime.toLocalTime());
        }

        String repeatTypeStr = rs.getString("repeat_type");
        task.setRepeatType(repeatTypeStr != null ? RepeatType.valueOf(repeatTypeStr) : RepeatType.NONE);

        task.setRepeatInterval(rs.getInt("repeat_interval"));

        String repeatUnitStr = rs.getString("repeat_unit");
        task.setRepeatUnit(repeatUnitStr != null ? RepeatUnit.valueOf(repeatUnitStr) : RepeatUnit.DAY);

        // Parse repeat_end_date
        String repeatEndDateStr = rs.getString("repeat_end_date");
        if (repeatEndDateStr != null && !repeatEndDateStr.isEmpty()) {
            task.setRepeatEndDate(LocalDate.parse(repeatEndDateStr));
        }

        // Parse repeat_days_of_week (comma-separated)
        String repeatDaysStr = rs.getString("repeat_days_of_week");
        if (repeatDaysStr != null && !repeatDaysStr.isEmpty()) {
            java.util.Set<java.time.DayOfWeek> daysOfWeek = java.util.Arrays.stream(repeatDaysStr.split(","))
                .map(String::trim)
                .map(java.time.DayOfWeek::valueOf)
                .collect(java.util.stream.Collectors.toSet());
            task.setRepeatDaysOfWeek(daysOfWeek);
        }

        // Handle NULL duration_minutes
        int durationMinutes = rs.getInt("duration_minutes");
        task.setDurationMinutes(rs.wasNull() ? null : durationMinutes);

        String createdAtStr = rs.getString("created_at");
        if (createdAtStr != null) {
            task.setCreatedAt(LocalDateTime.parse(createdAtStr, FORMATTER));
        }

        String updatedAtStr = rs.getString("updated_at");
        if (updatedAtStr != null) {
            task.setUpdatedAt(LocalDateTime.parse(updatedAtStr, FORMATTER));
        }

        // Handle archive/complete fields
        task.setCompleted(rs.getInt("is_completed") == 1);
        
        String completedAtStr = rs.getString("completed_at");
        if (completedAtStr != null) {
            task.setCompletedAt(LocalDateTime.parse(completedAtStr, FORMATTER));
        }
        
        String archivedAtStr = rs.getString("archived_at");
        if (archivedAtStr != null) {
            task.setArchivedAt(LocalDateTime.parse(archivedAtStr, FORMATTER));
        }

        return task;
    }
}
