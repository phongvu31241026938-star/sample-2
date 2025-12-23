package com.taskflow.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Set;

/**
 * Model class representing a task in the TaskFlow application.
 */
public class Task {
    private Integer id;
    private Integer columnId;
    private String title;
    private String description;
    private Integer position;
    private LocalDate dueDate;
    private LocalTime dueTime;
    private RepeatType repeatType;
    private Integer repeatInterval;
    private RepeatUnit repeatUnit;
    private LocalDate repeatEndDate;
    private Set<DayOfWeek> repeatDaysOfWeek;
    private Integer durationMinutes;
    private boolean isCompleted;
    private LocalDateTime completedAt;
    private LocalDateTime archivedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /**
     * No-argument constructor.
     */
    public Task() {
    }

    /**
     * Main constructor.
     *
     * @param id             the task ID
     * @param columnId       the column ID this task belongs to
     * @param title          the task title
     * @param description    the task description
     * @param position       the position of the task in the column
     * @param dueDate        the due date (nullable)
     * @param dueTime        the due time (nullable)
     * @param repeatType     the repeat type
     * @param repeatInterval the repeat interval (nullable, used for CUSTOM type)
     * @param repeatUnit     the repeat unit (nullable, used for CUSTOM type)
     * @param durationMinutes the duration in minutes (nullable)
     * @param createdAt      the creation timestamp
     */
    public Task(Integer id, Integer columnId, String title, String description, Integer position,
                LocalDate dueDate, LocalTime dueTime, RepeatType repeatType, Integer repeatInterval,
                RepeatUnit repeatUnit, Integer durationMinutes, LocalDateTime createdAt) {
        this.id = id;
        this.columnId = columnId;
        this.title = title;
        this.description = description;
        this.position = position;
        this.dueDate = dueDate;
        this.dueTime = dueTime;
        this.repeatType = repeatType;
        this.repeatInterval = repeatInterval;
        this.repeatUnit = repeatUnit;
        this.durationMinutes = durationMinutes;
        this.createdAt = createdAt;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getColumnId() {
        return columnId;
    }

    public void setColumnId(Integer columnId) {
        this.columnId = columnId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getPosition() {
        return position;
    }

    public void setPosition(Integer position) {
        this.position = position;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public LocalTime getDueTime() {
        return dueTime;
    }

    public void setDueTime(LocalTime dueTime) {
        this.dueTime = dueTime;
    }

    public RepeatType getRepeatType() {
        return repeatType;
    }

    public void setRepeatType(RepeatType repeatType) {
        this.repeatType = repeatType;
    }

    public Integer getRepeatInterval() {
        return repeatInterval;
    }

    public void setRepeatInterval(Integer repeatInterval) {
        this.repeatInterval = repeatInterval;
    }

    public RepeatUnit getRepeatUnit() {
        return repeatUnit;
    }

    public void setRepeatUnit(RepeatUnit repeatUnit) {
        this.repeatUnit = repeatUnit;
    }

    public LocalDate getRepeatEndDate() {
        return repeatEndDate;
    }

    public void setRepeatEndDate(LocalDate repeatEndDate) {
        this.repeatEndDate = repeatEndDate;
    }

    public Set<DayOfWeek> getRepeatDaysOfWeek() {
        return repeatDaysOfWeek;
    }

    public void setRepeatDaysOfWeek(Set<DayOfWeek> repeatDaysOfWeek) {
        this.repeatDaysOfWeek = repeatDaysOfWeek;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(Integer durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public boolean isCompleted() {
        return isCompleted;
    }

    public void setCompleted(boolean completed) {
        isCompleted = completed;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public LocalDateTime getArchivedAt() {
        return archivedAt;
    }

    public void setArchivedAt(LocalDateTime archivedAt) {
        this.archivedAt = archivedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
