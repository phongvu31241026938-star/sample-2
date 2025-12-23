package com.taskflow.controller;

import com.taskflow.model.Board;
import com.taskflow.service.BoardService;
import com.taskflow.service.ColumnService;
import com.taskflow.state.AppStateStore;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;

import java.util.List;

/**
 * Controller for pane-board.fxml
 */
public class BoardPaneController {
    
    @FXML private Label boardNameLabel;
    @FXML private TextField taskSearchField;
    @FXML private HBox columnsContainer;
    
    private AppStateStore appState;
    private BoardService boardService;
    private ColumnService columnService;
    private MainController mainController;
    
    public void setAppState(AppStateStore appState) {
        this.appState = appState;
    }
    
    public void setBoardService(BoardService boardService) {
        this.boardService = boardService;
    }
    
    public void setColumnService(ColumnService columnService) {
        this.columnService = columnService;
    }
    
    public void setMainController(MainController mainController) {
        this.mainController = mainController;
        
        // Setup double-click to rename board
        if (boardNameLabel != null) {
            boardNameLabel.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && mainController != null) {
                    mainController.handleRenameBoard();
                }
            });
            // Add visual feedback that label is clickable
            boardNameLabel.setStyle(boardNameLabel.getStyle() + "; -fx-cursor: hand;");
        }
    }
    
    public Label getBoardNameLabel() {
        return boardNameLabel;
    }
    
    public TextField getTaskSearchField() {
        return taskSearchField;
    }
    
    public HBox getColumnsContainer() {
        return columnsContainer;
    }
    
    @FXML
    private void handleNewBoard() {
        if (mainController != null) {
            mainController.handleNewBoard();
        }
    }
    
    @FXML
    private void handleDeleteBoard() {
        if (mainController != null) {
            mainController.handleDeleteBoard();
        }
    }
    
    @FXML
    private void handleNewColumn() {
        if (mainController != null) {
            mainController.handleNewColumn();
        }
    }
    
    @FXML
    private void handleClearSearch() {
        taskSearchField.clear();
        if (mainController != null) {
            mainController.filterBoardTasks("");
        }
    }
    
    @FXML
    private void handleSearchInput() {
        String searchText = taskSearchField.getText();
        if (mainController != null) {
            mainController.filterBoardTasks(searchText);
        }
    }
}
