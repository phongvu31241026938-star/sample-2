package com.taskflow.controller;

import com.taskflow.App;
import com.taskflow.model.User;
import com.taskflow.service.AuthService;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.sql.SQLException;

/**
 * Controller for the login view.
 * ONLY UI logic - delegates all business logic to AuthService.
 */
public class LoginController {
    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Label errorLabel;

    private AuthService authService;

    /**
     * Setter injection for AuthService (called by controller factory in App.java)
     */
    public void setAuthService(AuthService authService) {
        this.authService = authService;
    }
    
    /**
     * Initialize method - setup Enter key handlers
     */
    @FXML
    private void initialize() {
        // Enter on username -> focus password
        usernameField.setOnAction(e -> passwordField.requestFocus());
        
        // Enter on password -> login
        passwordField.setOnAction(e -> handleLogin());
    }

    @FXML
    private void handleLogin() {
        // Clear previous error
        errorLabel.setText("");

        String username = usernameField.getText();
        String password = passwordField.getText();

        // Basic UI validation
        if (username == null || username.trim().isEmpty()) {
            errorLabel.setText("Vui lòng nhập tên đăng nhập!");
            return;
        }
        if (password == null || password.isEmpty()) {
            errorLabel.setText("Vui lòng nhập mật khẩu!");
            return;
        }

        try {
            // Call service layer for business logic
            User user = authService.login(username, password);
            if (user != null) {
                // Navigate to main view
                App.showMainView(user);
            } else {
                errorLabel.setText("Tên đăng nhập hoặc mật khẩu không đúng!");
            }
        } catch (SQLException e) {
            errorLabel.setText("Lỗi kết nối cơ sở dữ liệu!");
            e.printStackTrace();
        } catch (Exception e) {
            errorLabel.setText("Lỗi: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void handleRegister() {
        // Clear previous error
        errorLabel.setText("");

        String username = usernameField.getText();
        String password = passwordField.getText();

        // Basic UI validation
        if (username == null || username.trim().isEmpty()) {
            errorLabel.setText("Vui lòng nhập tên đăng nhập!");
            return;
        }
        if (password == null || password.isEmpty()) {
            errorLabel.setText("Vui lòng nhập mật khẩu!");
            return;
        }
        if (password.length() < 4) {
            errorLabel.setText("Mật khẩu phải có ít nhất 4 ký tự!");
            return;
        }

        try {
            // Call service layer for business logic
            long userId = authService.register(username, password);
            
            // Show success and auto-login
            showAlert(Alert.AlertType.INFORMATION, "Thành công", 
                "Đăng ký thành công! Đang đăng nhập...");
            
            // Auto login after registration
            User user = authService.login(username, password);
            if (user != null) {
                App.showMainView(user);
            }
        } catch (IllegalArgumentException e) {
            errorLabel.setText(e.getMessage());
        } catch (SQLException e) {
            errorLabel.setText("Lỗi kết nối cơ sở dữ liệu!");
            e.printStackTrace();
        } catch (Exception e) {
            errorLabel.setText("Lỗi: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
