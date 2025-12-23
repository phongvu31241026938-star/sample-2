package com.taskflow.controller;

import com.taskflow.model.Board;
import com.taskflow.service.BoardService;
import com.taskflow.state.AppStateStore;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.util.List;

/**
 * Controller for the board switcher overlay (Trello-like).
 * Allows searching and selecting boards.
 */
public class BoardSwitcherController {
    
    @FXML private TextField boardSearchField;
    @FXML private ListView<Board> boardsListView;
    
    private final BoardService boardService;
    private final AppStateStore appState;
    private final Stage stage;
    
    private ObservableList<Board> allBoards;
    private FilteredList<Board> filteredBoards;
    private boolean boardChanged = false;
    
    public BoardSwitcherController(BoardService boardService, AppStateStore appState, Stage stage) {
        this.boardService = boardService;
        this.appState = appState;
        this.stage = stage;
    }
    
    @FXML
    private void initialize() {
        loadBoards();
        setupSearch();
        setupSelection();
    }
    
    /**
     * Load all boards from database
     */
    private void loadBoards() {
        try {
            List<Board> boards = boardService.getBoards();
            allBoards = FXCollections.observableArrayList(boards);
            filteredBoards = new FilteredList<>(allBoards, b -> true);
            
            boardsListView.setItems(filteredBoards);
            
            // Custom cell factory to display board names
            boardsListView.setCellFactory(lv -> new ListCell<Board>() {
                @Override
                protected void updateItem(Board board, boolean empty) {
                    super.updateItem(board, empty);
                    if (empty || board == null) {
                        setText(null);
                        setGraphic(null);
                    } else {
                        setText(board.getName());
                        // Highlight current board
                        if (appState.getSelectedBoardId() != null && 
                            board.getId().equals(appState.getSelectedBoardId())) {
                            setStyle("-fx-font-weight: bold; -fx-text-fill: #579DFF;");
                        } else {
                            setStyle("");
                        }
                    }
                }
            });
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    /**
     * Setup search filtering
     */
    private void setupSearch() {
        boardSearchField.textProperty().addListener((obs, oldVal, newVal) -> {
            String query = newVal == null ? "" : newVal.toLowerCase().trim();
            
            filteredBoards.setPredicate(board -> {
                if (query.isEmpty()) {
                    return true;
                }
                return board.getName().toLowerCase().contains(query);
            });
        });
    }
    
    /**
     * Setup board selection handling
     */
    private void setupSelection() {
        // Double-click or Enter to select
        boardsListView.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                selectBoard();
            }
        });
        
        boardsListView.setOnKeyPressed(event -> {
            switch (event.getCode()) {
                case ENTER:
                    selectBoard();
                    break;
                case ESCAPE:
                    stage.close();
                    break;
            }
        });
    }
    
    /**
     * Select the highlighted board and close
     */
    private void selectBoard() {
        Board selected = boardsListView.getSelectionModel().getSelectedItem();
        if (selected != null) {
            appState.setSelectedBoardId(selected.getId());
            appState.refreshBoard();
            boardChanged = true;
            stage.close();
        }
    }
    
    @FXML
    private void onCreateNewBoard() {
        // Close switcher and trigger new board creation in main controller
        // For now, just close - full implementation can be added later
        stage.close();
    }
    
    @FXML
    private void onCloseSwitcher() {
        stage.close();
    }
    
    public boolean isBoardChanged() {
        return boardChanged;
    }
}
