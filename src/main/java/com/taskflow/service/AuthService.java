package com.taskflow.service;

import com.taskflow.dao.UserDAO;
import com.taskflow.model.User;
import com.taskflow.util.PasswordHasher;

import java.sql.SQLException;
import java.util.Optional;

/**
 * Authentication service handling user registration and login.
 * Provides business logic and validation for user authentication.
 */
public class AuthService {
    private final UserDAO userDAO;
    private User currentUser;

    public AuthService() {
        this.userDAO = new UserDAO();
    }

    /**
     * Check if any user exists in the system.
     * Used to determine if initial setup is needed.
     */
    public boolean hasAnyUser() throws SQLException {
        return userDAO.hasAnyUser();
    }

    /**
     * Register a new user with username and password.
     * 
     * @param username the username (will be trimmed)
     * @param rawPassword the plain text password
     * @return the ID of the created user
     * @throws IllegalArgumentException if validation fails
     * @throws SQLException if database error occurs
     */
    public long register(String username, String rawPassword) throws SQLException {
        // Validate inputs
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Username cannot be blank");
        }
        if (rawPassword == null || rawPassword.isEmpty()) {
            throw new IllegalArgumentException("Password cannot be blank");
        }

        String trimmedUsername = username.trim();

        // Check if username already exists
        User existing = userDAO.findByUsername(trimmedUsername);
        if (existing != null) {
            throw new IllegalArgumentException("Username already exists");
        }

        // Hash password
        String passwordHash = PasswordHasher.hashPassword(rawPassword);

        // Create user
        User user = userDAO.createUser(trimmedUsername, passwordHash);
        if (user == null || user.getId() == null) {
            throw new SQLException("Failed to create user");
        }

        return user.getId().longValue();
    }

    /**
     * Login with username and password.
     * 
     * @param username the username
     * @param rawPassword the plain text password
     * @return the User if login successful, null otherwise
     * @throws SQLException if database error occurs
     */
    public User login(String username, String rawPassword) throws SQLException {
        // Validate inputs
        if (username == null || username.trim().isEmpty()) {
            return null;
        }
        if (rawPassword == null || rawPassword.isEmpty()) {
            return null;
        }

        String trimmedUsername = username.trim();

        // Find user by username
        User user = userDAO.findByUsername(trimmedUsername);
        if (user == null) {
            return null;
        }

        // Verify password
        String storedHash = user.getPasswordHash();
        if (storedHash == null) {
            return null;
        }

        boolean passwordValid = PasswordHasher.verifyPassword(rawPassword, storedHash);
        if (!passwordValid) {
            return null;
        }

        // Set as current user
        this.currentUser = user;
        return user;
    }

    public void logout() {
        this.currentUser = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }
}
