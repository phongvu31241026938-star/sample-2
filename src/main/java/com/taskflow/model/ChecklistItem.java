package com.taskflow.model;

import java.time.LocalDateTime;

/**
 * Model class representing a checklist item within a task.
 */
public class ChecklistItem {
    private Integer id;
    private Integer taskId;
    private String title;
    private boolean isCompleted;
    private Integer position;
    private LocalDateTime createdAt;

    /**
     * No-argument constructor.
     */
    public ChecklistItem() {
    }

    /**
     * Main constructor.
     */
    public ChecklistItem(Integer id, Integer taskId, String title, boolean isCompleted, Integer position, LocalDateTime createdAt) {
        this.id = id;
        this.taskId = taskId;
        this.title = title;
        this.isCompleted = isCompleted;
        this.position = position;
        this.createdAt = createdAt;
    }

    // Getters and Setters
    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getTaskId() {
        return taskId;
    }

    public void setTaskId(Integer taskId) {
        this.taskId = taskId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public boolean isCompleted() {
        return isCompleted;
    }

    public void setCompleted(boolean completed) {
        isCompleted = completed;
    }

    public Integer getPosition() {
        return position;
    }

    public void setPosition(Integer position) {
        this.position = position;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return "ChecklistItem{" +
                "id=" + id +
                ", taskId=" + taskId +
                ", title='" + title + '\'' +
                ", isCompleted=" + isCompleted +
                ", position=" + position +
                '}';
    }
}
