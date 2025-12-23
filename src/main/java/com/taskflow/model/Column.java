package com.taskflow.model;

import java.time.LocalDateTime;

/**
 * Model class representing a column in the TaskFlow application.
 */
public class Column {
    private Integer id;
    private Integer boardId;
    private String title;
    private Integer position;
    private LocalDateTime createdAt;

    /**
     * No-argument constructor.
     */
    public Column() {
    }

    /**
     * Main constructor.
     *
     * @param id       the column ID
     * @param boardId  the board ID this column belongs to
     * @param title    the column title
     * @param position the position of the column in the board
     */
    public Column(Integer id, Integer boardId, String title, Integer position) {
        this.id = id;
        this.boardId = boardId;
        this.title = title;
        this.position = position;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getBoardId() {
        return boardId;
    }

    public void setBoardId(Integer boardId) {
        this.boardId = boardId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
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

    // Backward-compatible aliases for DAO compatibility
    public String getName() {
        return title;
    }

    public void setName(String name) {
        this.title = name;
    }
}
