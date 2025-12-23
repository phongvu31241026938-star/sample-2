package com.taskflow.service;

import com.taskflow.dao.TaskDAO;
import com.taskflow.model.RepeatType;
import com.taskflow.model.RepeatUnit;
import com.taskflow.model.Task;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collections;
import java.util.List;

public class TaskService {
    private final TaskDAO taskDAO;

    public TaskService() {
        this.taskDAO = new TaskDAO();
    }

    public Task createTask(Task task) throws SQLException {
        if (task.getPosition() == null) {
            task.setPosition(getNextPosition(task.getColumnId()));
        }
        return taskDAO.create(task);
    }

    public Task getTask(Integer id) throws SQLException {
        return taskDAO.findById(id);
    }

    public List<Task> getColumnTasks(Integer columnId) throws SQLException {
        return taskDAO.findByColumnId(columnId);
    }

    public List<Task> searchTasks(String searchTerm) throws SQLException {
        return taskDAO.searchByTitle(searchTerm);
    }

    public List<Task> searchTasksInBoard(Integer boardId, String keyword) throws SQLException {
        return taskDAO.searchTasksInBoard(boardId, keyword);
    }

    public void updateTask(Task task) throws SQLException {
        taskDAO.update(task);
    }

    /**
     * Move a task to a different column at a specific position.
     * Uses transaction-safe DAO operation to ensure consistent ordering.
     * 
     * @param taskId the task ID to move
     * @param newColumnId the target column ID
     * @param newPosition the target position (0-based, will be clamped to valid range)
     * @throws IllegalArgumentException if taskId or newColumnId is null
     * @throws SQLException if database error occurs
     */
    public void moveTask(Integer taskId, Integer newColumnId, Integer newPosition) throws SQLException {
        if (taskId == null || newColumnId == null) {
            throw new IllegalArgumentException("taskId and newColumnId are required");
        }
        if (newPosition == null) {
            newPosition = 0; // Default to start if not specified
        }
        taskDAO.moveTask(taskId, newColumnId, newPosition);
    }

    /**
     * Reorder tasks within a column.
     * Uses transaction-safe DAO operation to ensure consistent ordering.
     * 
     * @param columnId the column ID
     * @param orderedTaskIds list of task IDs in desired order (0-based positions)
     * @throws IllegalArgumentException if columnId is null or orderedTaskIds is empty
     * @throws SQLException if database error occurs
     */
    public void reorderTasks(Integer columnId, List<Integer> orderedTaskIds) throws SQLException {
        if (columnId == null) {
            throw new IllegalArgumentException("columnId is required");
        }
        if (orderedTaskIds == null || orderedTaskIds.isEmpty()) {
            throw new IllegalArgumentException("orderedTaskIds cannot be empty");
        }
        taskDAO.reorderTasks(columnId, orderedTaskIds);
    }

    public void deleteTask(Integer id) throws SQLException {
        taskDAO.delete(id);
    }

    // ========== INBOX TASK OPERATIONS ==========

    /**
     * Create a new inbox task (quick capture, unassigned to any column).
     * Inbox tasks have column_id = NULL and are sorted by creation date.
     * 
     * @param title the task title (required)
     * @return the created inbox task
     * @throws IllegalArgumentException if title is blank
     * @throws SQLException if database error occurs
     */
    public Task createInboxTask(String title) throws SQLException {
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Task title cannot be blank");
        }

        Task task = new Task();
        task.setColumnId(null);  // NULL = inbox task
        task.setTitle(title.trim());
        task.setPosition(0);  // Inbox tasks don't use position ordering
        task.setRepeatType(RepeatType.NONE);
        task.setRepeatInterval(1);
        task.setRepeatUnit(RepeatUnit.DAY);
        
        return taskDAO.create(task);
    }

    /**
     * Get all inbox tasks (tasks not assigned to any column).
     * Returns tasks ordered by creation date (most recent first).
     * 
     * @return list of inbox tasks
     * @throws SQLException if database error occurs
     */
    public List<Task> getInboxTasks() throws SQLException {
        return taskDAO.findInboxTasks();
    }

    /**
     * Assign an inbox task to a column at a specific position.
     * Moves task from inbox (column_id = NULL) to a board column.
     * 
     * @param taskId the task ID to assign
     * @param columnId the target column ID
     * @param position the target position in the column
     * @throws IllegalArgumentException if task not found or already assigned
     * @throws SQLException if database error occurs
     */
    public void assignTaskToColumn(Integer taskId, Integer columnId, Integer position) throws SQLException {
        if (taskId == null || columnId == null || position == null) {
            throw new IllegalArgumentException("taskId, columnId, and position are required");
        }

        Task task = taskDAO.findById(taskId);
        if (task == null) {
            throw new IllegalArgumentException("Task not found: " + taskId);
        }
        if (task.getColumnId() != null) {
            throw new IllegalArgumentException("Task is already assigned to a column");
        }

        task.setColumnId(columnId);
        task.setPosition(position);
        taskDAO.update(task);
    }

    // ========== PLANNER SCHEDULING OPERATIONS ==========

    /**
     * Schedule a task for a specific date and time (assign to Planner timeline).
     * Sets the task's due date and optional due time.
     * If time is null, task becomes an "all-day" task for that date.
     * 
     * @param taskId the task ID to schedule
     * @param date the due date (required)
     * @param time the due time (null for all-day tasks)
     * @throws IllegalArgumentException if taskId or date is null, or task not found
     * @throws SQLException if database error occurs
     */
    public void scheduleTask(Integer taskId, LocalDate date, LocalTime time) throws SQLException {
        if (taskId == null) {
            throw new IllegalArgumentException("taskId is required");
        }
        if (date == null) {
            throw new IllegalArgumentException("date is required");
        }

        Task task = taskDAO.findById(taskId);
        if (task == null) {
            throw new IllegalArgumentException("Task not found: " + taskId);
        }

        task.setDueDate(date);
        task.setDueTime(time);  // null = all-day task
        taskDAO.update(task);
    }

    /**
     * Unschedule a task (remove from Planner timeline).
     * Clears the task's due date and due time.
     * Task remains in the system (not deleted).
     * 
     * @param taskId the task ID to unschedule
     * @throws IllegalArgumentException if taskId is null or task not found
     * @throws SQLException if database error occurs
     */
    public void unscheduleTask(Integer taskId) throws SQLException {
        if (taskId == null) {
            throw new IllegalArgumentException("taskId is required");
        }

        Task task = taskDAO.findById(taskId);
        if (task == null) {
            throw new IllegalArgumentException("Task not found: " + taskId);
        }

        task.setDueDate(null);
        task.setDueTime(null);
        taskDAO.update(task);
    }

    /**
     * Get tasks scheduled for a specific date with a specific time.
     * Returns tasks that have both due_date and due_time set (not all-day tasks).
     * 
     * @param date the target date
     * @return list of scheduled tasks for that date, ordered by time
     * @throws IllegalArgumentException if date is null
     * @throws SQLException if database error occurs
     */
    public List<Task> getScheduledTasks(LocalDate date) throws SQLException {
        if (date == null) {
            throw new IllegalArgumentException("date is required");
        }
        return taskDAO.findScheduledTasksByDate(date);
    }

    /**
     * Get all-day tasks for a specific date.
     * Returns tasks that have due_date set but no specific due_time (time = 00:00:00).
     * 
     * @param date the target date
     * @return list of all-day tasks for that date
     * @throws IllegalArgumentException if date is null
     * @throws SQLException if database error occurs
     */
    public List<Task> getAllDayTasks(LocalDate date) throws SQLException {
        if (date == null) {
            throw new IllegalArgumentException("date is required");
        }
        return taskDAO.findAllDayTasksByDate(date);
    }

    /**
     * Get all repeating tasks (for planner view).
     * Returns tasks that have repeat_type set to anything other than NONE.
     * 
     * @return list of all repeating tasks
     * @throws SQLException if database error occurs
     */
    public List<Task> getAllRepeatingTasks() throws SQLException {
        return taskDAO.findAllRepeatingTasks();
    }

    // ========== COMPLETE & ARCHIVE OPERATIONS ==========

    /**
     * Mark a task as completed.
     * Sets is_completed = true and completed_at = now.
     * 
     * @param taskId the task ID to complete
     * @throws SQLException if database error occurs
     */
    public void completeTask(Integer taskId) throws SQLException {
        Task task = taskDAO.findById(taskId);
        if (task != null) {
            task.setCompleted(true);
            task.setCompletedAt(java.time.LocalDateTime.now());
            taskDAO.update(task);
        }
    }

    /**
     * Archive a task (soft delete).
     * Sets archived_at = now, which excludes it from all normal queries.
     * 
     * @param taskId the task ID to archive
     * @throws SQLException if database error occurs
     */
    public void archiveTask(Integer taskId) throws SQLException {
        Task task = taskDAO.findById(taskId);
        if (task != null) {
            task.setArchivedAt(java.time.LocalDateTime.now());
            taskDAO.update(task);
        }
    }

    /**
     * Update task duration (for time-blocking in planner).
     * 
     * @param taskId the task ID
     * @param durationMinutes the duration in minutes (can be null)
     * @throws SQLException if database error occurs
     */
    public void updateDuration(Integer taskId, Integer durationMinutes) throws SQLException {
        Task task = taskDAO.findById(taskId);
        if (task != null) {
            task.setDurationMinutes(durationMinutes);
            taskDAO.update(task);
        }
    }

    private int getNextPosition(Integer columnId) throws SQLException {
        if (columnId == null) {
            return 0;  // Inbox tasks don't use position
        }
        List<Task> tasks = taskDAO.findByColumnId(columnId);
        return tasks.size();
    }
}
