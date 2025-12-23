package com.taskflow.controller;

import com.taskflow.model.Task;
import com.taskflow.service.TaskService;
import com.taskflow.state.AppStateStore;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;

/**
 * Controller for pane-inbox.fxml
 */
public class InboxPaneController {
    
    @FXML private TextField inboxTitleField;
    @FXML private ListView<Task> inboxListView;
    
    private AppStateStore appState;
    private TaskService taskService;
    private MainController mainController;
    
    public void setAppState(AppStateStore appState) {
        this.appState = appState;
    }
    
    public void setTaskService(TaskService taskService) {
        this.taskService = taskService;
    }
    
    public void setMainController(MainController mainController) {
        this.mainController = mainController;
    }
    
    public TextField getInboxTitleField() {
        return inboxTitleField;
    }
    
    public ListView<Task> getInboxListView() {
        return inboxListView;
    }
    
    @FXML
    private void onAddInboxTask() {
        String title = inboxTitleField.getText();
        if (title == null || title.trim().isEmpty()) {
            return;
        }
        
        try {
            taskService.createInboxTask(title.trim());
            inboxTitleField.clear();
            appState.refreshInbox();
        } catch (Exception e) {
            showError("Lỗi tạo task: " + e.getMessage());
        }
    }
    
    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Lỗi");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
