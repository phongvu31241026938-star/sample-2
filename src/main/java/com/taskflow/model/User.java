package com.taskflow.model;

import java.time.LocalDateTime;

/**
 * Model class representing a user in the TaskFlow application.
 */
public class User {
    private Integer id;
    private String username;
    private String passwordHash;
    private LocalDateTime createdAt;

    /**
     * No-argument constructor.
     */
    public User() {
    }

    /**
     * Main constructor.
     *
     * @param id           the user ID
     * @param username     the username
     * @param passwordHash the hashed password
     * @param createdAt    the creation timestamp
     */
    public User(Integer id, String username, String passwordHash, LocalDateTime createdAt) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.createdAt = createdAt;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    // Backward-compatible aliases for DAO compatibility
    public String getPassword() {
        return passwordHash;
    }

    public void setPassword(String password) {
        this.passwordHash = password;
    }
}
