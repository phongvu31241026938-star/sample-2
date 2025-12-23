package com.taskflow.model;

import java.time.LocalDateTime;

/**
 * Model class representing a board in the TaskFlow application.
 */
public class Board {
    private Integer id;
    private Integer userId;
    private String name;
    private Integer position;
    private LocalDateTime createdAt;

    /**
     * No-argument constructor.
     */
    public Board() {
    }

    /**
     * Main constructor.
     *
     * @param id        the board ID
     * @param name      the board name
     * @param createdAt the creation timestamp
     */
    public Board(Integer id, String name, LocalDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.createdAt = createdAt;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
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
}
