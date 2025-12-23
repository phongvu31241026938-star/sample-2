package com.taskflow.controller;

import com.taskflow.model.Board;
import com.taskflow.model.Column;
import com.taskflow.model.RepeatType;
import com.taskflow.model.Task;
import com.taskflow.model.User;
import com.taskflow.service.BoardService;
import com.taskflow.service.ColumnService;
import com.taskflow.service.RepeatService;
import com.taskflow.service.TaskService;
import com.taskflow.state.AppStateStore;
import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Controller for the main view (3-pane workspace: Inbox, Planner, Board).
 * Delegates all business logic to Services and uses AppStateStore for state management.
 */
public class MainController {
    
    // Services (injected by App.java)
    private BoardService boardService;
    private ColumnService columnService;
    private TaskService taskService;
    private RepeatService repeatService;
    
    // State store
    private final AppStateStore appState = AppStateStore.getInstance();
    
    // Current user and board
    private User currentUser;
    private Board currentBoard;
    
    // FXML fields - TOP BAR
    @FXML private Label userLabel;
    @FXML private TextField searchField;
    
    // FXML fields - LAYOUT CONTAINERS (Resizable split panes)
    @FXML private StackPane singleViewContainer;
    @FXML private SplitPane splitWorkspaceContainer;
    
    // FXML fields - BOTTOM NAV
    @FXML private Button navInbox;
    @FXML private Button navPlanner;
    @FXML private Button navBoard;
    @FXML private Button navSwitcher;
    
    // Pane references (loaded dynamically)
    private VBox inboxPane;
    private VBox plannerPane;
    private VBox boardPane;
    
    // Pane controller references
    private InboxPaneController inboxController;
    private PlannerPaneController plannerController;
    private BoardPaneController boardController;
    
    // Fields from pane FXMLs (accessed via pane controllers)
    private TextField inboxTitleField;
    private ListView<Task> inboxListView;
    private DatePicker plannerDatePicker;
    private StackPane plannerGridContainer;
    private Label boardNameLabel;
    private TextField taskSearchField;
    private HBox columnsContainer;
    
    // Planner Grid Components
    private Canvas gridCanvas;
    private Pane taskOverlay;
    private AnimationTimer currentTimeUpdater;
    
    // Grid Constants
    private static final int HOURS = 24;
    private static final double HOUR_HEIGHT = 60.0;
    private static final double MIN_COLUMN_WIDTH = 80.0;
    
    // Prevent initialize() from running more than once
    private boolean mainInitialized = false;
    
    // Track which panes are currently visible
    private final Set<AppStateStore.CurrentView> visiblePanes = new LinkedHashSet<>();
    
    // -------------------------
    // Dependency Injection (called by App.java)
    // -------------------------
    
    public void setBoardService(BoardService boardService) {
        this.boardService = boardService;
    }
    
    public void setColumnService(ColumnService columnService) {
        this.columnService = columnService;
    }
    
    public void setTaskService(TaskService taskService) {
        this.taskService = taskService;
    }
    
    public void setRepeatService(RepeatService repeatService) {
        this.repeatService = repeatService;
    }
    
    public void setUser(User user) {
        this.currentUser = user;
        userLabel.setText("Xin chào, " + user.getUsername());
    }
    
    // -------------------------
    // Initialization
    // -------------------------
    
    @FXML
    private void initialize() {
        // Prevent re-initialization (FXML loads sub-panes which would re-trigger this)
        if (mainInitialized) {
            return;
        }
        mainInitialized = true;
        
        // Load panes
        loadPanes();
        
        // Initialize UI state (default: all 3 panes visible)
        visiblePanes.clear();
        visiblePanes.add(AppStateStore.CurrentView.INBOX);
        visiblePanes.add(AppStateStore.CurrentView.PLANNER);
        visiblePanes.add(AppStateStore.CurrentView.BOARD);
        appState.setCurrentView(AppStateStore.CurrentView.BOARD);
        
        // Apply initial layout (3-pane mode)
        applyLayoutBasedOnVisiblePanes();
        
        // Bind panes to AppStateStore (after panes are loaded)
        Platform.runLater(this::setupPaneBindings);
    }
    
    /**
     * Load individual pane FXMLs and store references
     */
    private void loadPanes() {
        // Load inbox pane
        try {
            java.net.URL inboxUrl = getClass().getResource("/fxml/pane-inbox.fxml");
            System.out.println("Loading inbox from: " + inboxUrl);
            javafx.fxml.FXMLLoader inboxLoader = new javafx.fxml.FXMLLoader(inboxUrl);
            // Let FXML create controller via fx:controller attribute
            inboxPane = inboxLoader.load();
            inboxController = inboxLoader.getController();
            
            // Inject dependencies
            inboxController.setAppState(appState);
            inboxController.setTaskService(taskService);
            inboxController.setMainController(this);
            
            // Get UI components
            inboxTitleField = inboxController.getInboxTitleField();
            inboxListView = inboxController.getInboxListView();
            
            System.out.println("✓ Inbox pane loaded successfully");
        } catch (Exception e) {
            System.err.println("✗ FAILED loading pane-inbox.fxml");
            System.err.println("Exception: " + e.getClass().getName() + ": " + e.getMessage());
            e.printStackTrace();
            Throwable cause = e.getCause();
            while (cause != null) {
                System.err.println("  Caused by: " + cause.getClass().getName() + ": " + cause.getMessage());
                cause = cause.getCause();
            }
            showError("Error loading inbox pane: " + e.getMessage());
            return;
        }
        
        // Load planner pane
        try {
            java.net.URL plannerUrl = getClass().getResource("/fxml/pane-planner.fxml");
            System.out.println("Loading planner from: " + plannerUrl);
            javafx.fxml.FXMLLoader plannerLoader = new javafx.fxml.FXMLLoader(plannerUrl);
            // Let FXML create controller via fx:controller attribute
            plannerPane = plannerLoader.load();
            plannerController = plannerLoader.getController();
            
            // Inject dependencies
            plannerController.setAppState(appState);
            plannerController.setMainController(this);
            
            // Get UI components
            plannerDatePicker = plannerController.getPlannerDatePicker();
            plannerGridContainer = plannerController.getPlannerGridContainer();
            
            System.out.println("✓ Planner pane loaded successfully");
        } catch (Exception e) {
            System.err.println("✗ FAILED loading pane-planner.fxml");
            System.err.println("Exception: " + e.getClass().getName() + ": " + e.getMessage());
            e.printStackTrace();
            Throwable cause = e.getCause();
            while (cause != null) {
                System.err.println("  Caused by: " + cause.getClass().getName() + ": " + cause.getMessage());
                cause = cause.getCause();
            }
            showError("Error loading planner pane: " + e.getMessage());
            return;
        }
        
        // Load board pane
        try {
            java.net.URL boardUrl = getClass().getResource("/fxml/pane-board.fxml");
            System.out.println("Loading board from: " + boardUrl);
            javafx.fxml.FXMLLoader boardLoader = new javafx.fxml.FXMLLoader(boardUrl);
            // Let FXML create controller via fx:controller attribute
            boardPane = boardLoader.load();
            boardController = boardLoader.getController();
            
            // Inject dependencies
            boardController.setAppState(appState);
            boardController.setBoardService(boardService);
            boardController.setColumnService(columnService);
            boardController.setMainController(this);
            
            // Get UI components
            boardNameLabel = boardController.getBoardNameLabel();
            taskSearchField = boardController.getTaskSearchField();
            columnsContainer = boardController.getColumnsContainer();
            
            System.out.println("✓ Board pane loaded successfully");
        } catch (Exception e) {
            System.err.println("✗ FAILED loading pane-board.fxml");
            System.err.println("Exception: " + e.getClass().getName() + ": " + e.getMessage());
            e.printStackTrace();
            Throwable cause = e.getCause();
            while (cause != null) {
                System.err.println("  Caused by: " + cause.getClass().getName() + ": " + cause.getMessage());
                cause = cause.getCause();
            }
            showError("Error loading board pane: " + e.getMessage());
            return;
        }
    }
    
    /**
     * Setup bindings between panes and AppStateStore
     */
    private void setupPaneBindings() {
        if (inboxListView != null) {
            inboxListView.setItems(appState.getInboxTasks());
            inboxListView.setCellFactory(lv -> new TaskListCell());
            setupInboxDragSource();
        }
        
        if (plannerDatePicker != null) {
            // Bind DatePicker to AppStateStore
            plannerDatePicker.valueProperty().bindBidirectional(appState.selectedDateProperty());
            
            // Listen to date changes and refresh planner
            appState.selectedDateProperty().addListener((obs, oldVal, newVal) -> {
                System.out.println("=== DATE CHANGED: " + oldVal + " -> " + newVal + " ===");
                if (newVal != null) {
                    try {
                        System.out.println("Refreshing planner for new date...");
                        appState.refreshPlanner();
                        System.out.println("Building planner grid...");
                        buildPlannerGrid();
                        System.out.println("Planner refresh complete.");
                    } catch (Exception e) {
                        System.err.println("Error refreshing planner for date: " + newVal);
                        e.printStackTrace();
                    }
                }
            });
            
            // Listen to planner task changes and re-render
            appState.getScheduledTasks().addListener((javafx.collections.ListChangeListener<Task>) c -> {
                try {
                    int daysToShow = appState.computePlannerDaysVisible();
                    renderPlannerTasks(daysToShow);
                } catch (Exception e) {
                    System.err.println("Error rendering planner tasks");
                    e.printStackTrace();
                }
            });
        }
        
        // Build planner grid after layout
        if (plannerGridContainer != null) {
            Platform.runLater(() -> buildPlannerGrid());
        }
    }
    
    // -------------------------
    // Bottom Navigation Handlers
    // -------------------------
    
    @FXML
    private void onNavInbox() {
        togglePane(AppStateStore.CurrentView.INBOX);
        appState.refreshInbox();
    }
    
    @FXML
    private void onNavPlanner() {
        togglePane(AppStateStore.CurrentView.PLANNER);
        appState.refreshPlanner();
    }
    
    @FXML
    private void onNavBoard() {
        togglePane(AppStateStore.CurrentView.BOARD);
        appState.refreshBoard();
        loadBoardColumns();
    }
    
    @FXML
    private void onNavSwitchBoards() {
        showBoardSwitcher();
    }
    
    // -------------------------
    // Pane Toggle Logic
    // -------------------------
    
    /**
     * Toggle a pane on/off. Multiple panes can be visible at once.
     */
    private void togglePane(AppStateStore.CurrentView pane) {
        if (visiblePanes.contains(pane)) {
            // Only allow closing if there are other panes open
            if (visiblePanes.size() > 1) {
                visiblePanes.remove(pane);
            }
            // If only one pane is open, don't close it
        } else {
            // Add this pane to visible panes
            visiblePanes.add(pane);
        }
        
        // Set the last clicked pane as current view
        appState.setCurrentView(pane);
        
        // Apply layout based on visible panes
        applyLayoutBasedOnVisiblePanes();
    }
    
    /**
     * Apply layout based on which panes are currently visible
     */
    private void applyLayoutBasedOnVisiblePanes() {
        int paneCount = visiblePanes.size();
        
        // Update app state layout mode
        if (paneCount == 1) {
            appState.setLayoutMode(AppStateStore.LayoutMode.SINGLE);
        } else if (paneCount == 2) {
            appState.setLayoutMode(AppStateStore.LayoutMode.TWO_PANE);
        } else {
            appState.setLayoutMode(AppStateStore.LayoutMode.THREE_PANE);
        }
        
        // Apply the layout
        if (paneCount == 1) {
            // Single pane mode
            singleViewContainer.setVisible(true);
            singleViewContainer.setManaged(true);
            splitWorkspaceContainer.setVisible(false);
            splitWorkspaceContainer.setManaged(false);
            
            singleViewContainer.getChildren().clear();
            AppStateStore.CurrentView singleView = visiblePanes.iterator().next();
            
            switch (singleView) {
                case INBOX:
                    singleViewContainer.getChildren().add(inboxPane);
                    break;
                case PLANNER:
                    singleViewContainer.getChildren().add(plannerPane);
                    Platform.runLater(() -> {
                        appState.refreshPlanner();
                        buildPlannerGrid();
                    });
                    break;
                case BOARD:
                    singleViewContainer.getChildren().add(boardPane);
                    break;
            }
        } else {
            // Multi-pane mode
            singleViewContainer.setVisible(false);
            singleViewContainer.setManaged(false);
            splitWorkspaceContainer.setVisible(true);
            splitWorkspaceContainer.setManaged(true);
            
            splitWorkspaceContainer.getItems().clear();
            
            // Add panes in order: Inbox, Planner, Board (if visible)
            List<VBox> panesToAdd = new ArrayList<>();
            if (visiblePanes.contains(AppStateStore.CurrentView.INBOX)) {
                panesToAdd.add(inboxPane);
            }
            if (visiblePanes.contains(AppStateStore.CurrentView.PLANNER)) {
                panesToAdd.add(plannerPane);
            }
            if (visiblePanes.contains(AppStateStore.CurrentView.BOARD)) {
                panesToAdd.add(boardPane);
            }
            
            splitWorkspaceContainer.getItems().addAll(panesToAdd);
            
            // Set divider positions
            Platform.runLater(() -> {
                if (paneCount == 2) {
                    splitWorkspaceContainer.setDividerPositions(0.5);
                } else if (paneCount == 3) {
                    splitWorkspaceContainer.setDividerPositions(0.25, 0.6);
                }
                
                // Rebuild planner if visible
                if (visiblePanes.contains(AppStateStore.CurrentView.PLANNER)) {
                    appState.refreshPlanner();
                    buildPlannerGrid();
                }
            });
        }
        
        // Update nav button active states
        updateNavButtonStates();
    }
    
    /**
     * Update nav button active states based on visible panes
     */
    private void updateNavButtonStates() {
        // Remove active class from all buttons
        navInbox.getStyleClass().remove("active");
        navPlanner.getStyleClass().remove("active");
        navBoard.getStyleClass().remove("active");
        
        // Add active class to buttons for visible panes
        if (visiblePanes.contains(AppStateStore.CurrentView.INBOX)) {
            navInbox.getStyleClass().add("active");
        }
        if (visiblePanes.contains(AppStateStore.CurrentView.PLANNER)) {
            navPlanner.getStyleClass().add("active");
        }
        if (visiblePanes.contains(AppStateStore.CurrentView.BOARD)) {
            navBoard.getStyleClass().add("active");
        }
    }
    
    /**
     * Show the board switcher overlay (Trello-like)
     */
    private void showBoardSwitcher() {
        try {
            // Create modal stage
            Stage switcherStage = new Stage();
            switcherStage.initModality(Modality.APPLICATION_MODAL);
            switcherStage.initStyle(StageStyle.UTILITY);
            switcherStage.setTitle("Switch Board");
            
            // Load FXML
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/board-switcher.fxml"));
            
            // Create controller instance for the switcher
            BoardSwitcherController controller = new BoardSwitcherController(
                boardService, 
                appState, 
                switcherStage
            );
            loader.setController(controller);
            
            VBox root = loader.load();
            Scene scene = new Scene(root);
            
            switcherStage.setScene(scene);
            switcherStage.showAndWait();
            
            // After switcher closes, refresh board if selection changed
            if (controller.isBoardChanged()) {
                // Update current board
                Integer selectedBoardId = appState.getSelectedBoardId();
                if (selectedBoardId != null) {
                    try {
                        currentBoard = boardService.getBoard(selectedBoardId);
                        updateBoardNameLabel();
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
                loadBoardColumns();
            }
            
        } catch (Exception e) {
            e.printStackTrace();
            showError("Error opening board switcher: " + e.getMessage());
        }
    }
    
    // -------------------------
    // Existing Methods Continue Below
    // -------------------------
    // Board Configuration
    // -------------------------
    /**
     * Called by App.java after FXML injection is complete.
     */
    public void loadBoards() {
        try {
            List<Board> boards = boardService.getBoards();
            
            // If no boards exist, create a default board
            if (boards.isEmpty()) {
                Board defaultBoard = boardService.createBoard("Dự án của tôi");
                boards = boardService.getBoards(); // Reload
            }
            
            if (!boards.isEmpty()) {
                Board firstBoard = boards.get(0);
                currentBoard = firstBoard;
                updateBoardNameLabel();
                appState.initialize(firstBoard.getId());
            }
        } catch (Exception e) {
            System.err.println("Error loading boards: " + e.getMessage());
            e.printStackTrace();
            showError("Lỗi tải boards: " + e.getMessage());
        }
    }
    
    private void updateBoardNameLabel() {
        if (boardNameLabel != null && currentBoard != null) {
            boardNameLabel.setText(currentBoard.getName());
            System.out.println("Updated board name label to: " + currentBoard.getName());
        } else {
            System.out.println("Cannot update board name label - boardNameLabel: " + boardNameLabel + ", currentBoard: " + currentBoard);
        }
    }
    
    // -------------------------
    // Planner Grid Implementation
    // -------------------------
    
    private void buildPlannerGrid() {
        if (plannerGridContainer == null) return;
        
        plannerGridContainer.getChildren().clear();
        
        // Get dynamic day count based on layout mode
        int daysToShow = appState.computePlannerDaysVisible();
        
        double containerWidth = plannerGridContainer.getWidth();
        double containerHeight = plannerGridContainer.getHeight();
        
        final double HEADER_HEIGHT = 30;
        
        // Use default size if not laid out yet
        if (containerWidth == 0) containerWidth = 700;
        if (containerHeight == 0) containerHeight = HEADER_HEIGHT + (HOURS * HOUR_HEIGHT);
        
        double columnWidth = Math.max(MIN_COLUMN_WIDTH, containerWidth / daysToShow);
        double gridHeight = HEADER_HEIGHT + (HOURS * HOUR_HEIGHT);
        
        // Create canvas for grid background
        gridCanvas = new Canvas(columnWidth * daysToShow, gridHeight);
        drawGrid(columnWidth, gridHeight, daysToShow);
        
        // Create overlay pane for task blocks
        taskOverlay = new Pane();
        taskOverlay.setPrefSize(columnWidth * daysToShow, gridHeight);
        taskOverlay.setMaxSize(columnWidth * daysToShow, gridHeight);
        
        // Setup drop target
        setupPlannerDropTarget(taskOverlay, columnWidth, daysToShow);
        
        // Add to container
        plannerGridContainer.getChildren().addAll(gridCanvas, taskOverlay);
        
        // Set minimum height to enable scrolling
        plannerGridContainer.setMinHeight(gridHeight);
        
        // Render tasks
        renderPlannerTasks(daysToShow);
        
        // Start current time indicator updater
        startCurrentTimeIndicator(columnWidth, gridHeight, daysToShow);
    }
    
    private void drawGrid(double columnWidth, double gridHeight, int daysToShow) {
        GraphicsContext gc = gridCanvas.getGraphicsContext2D();
        gc.clearRect(0, 0, gridCanvas.getWidth(), gridCanvas.getHeight());
        
        LocalDate startDate = appState.getSelectedDate();
        if (startDate == null) startDate = LocalDate.now();
        
        // Background
        gc.setFill(Color.WHITE);
        gc.fillRect(0, 0, gridCanvas.getWidth(), gridCanvas.getHeight());
        
        // Draw day column headers and vertical lines
        gc.setStroke(Color.LIGHTGRAY);
        gc.setLineWidth(1.0);
        gc.setFont(Font.font(11));
        gc.setFill(Color.DARKGRAY);
        
        final double HEADER_HEIGHT = 30;
        
        for (int day = 0; day < daysToShow; day++) {
            double x = day * columnWidth;
            LocalDate date = startDate.plusDays(day);
            
            // Header background
            boolean isToday = date.equals(LocalDate.now());
            if (isToday) {
                gc.setFill(Color.rgb(255, 248, 220)); // Light yellow for today
                gc.fillRect(x, 0, columnWidth, HEADER_HEIGHT);
            }
            
            // Date label
            gc.setFill(isToday ? Color.rgb(200, 100, 0) : Color.DARKGRAY);
            String label = date.getDayOfWeek().toString().substring(0, 3) + " " + 
                          date.getMonthValue() + "/" + date.getDayOfMonth();
            gc.fillText(label, x + 5, 20);
            
            // Vertical line (from header to bottom)
            gc.setStroke(Color.LIGHTGRAY);
            gc.strokeLine(x, HEADER_HEIGHT, x, gridCanvas.getHeight());
        }
        
        // Draw horizontal hour lines (starting AFTER header)
        gc.setStroke(Color.LIGHTGRAY);
        for (int hour = 0; hour <= HOURS; hour++) {
            double y = HEADER_HEIGHT + (hour * HOUR_HEIGHT);
            
            // Horizontal line first
            gc.strokeLine(0, y, columnWidth * daysToShow, y);
            
            // Hour label (at the line position, left aligned)
            if (hour < HOURS) {
                gc.setFill(Color.rgb(120, 120, 120));
                gc.setFont(Font.font(10));
                String hourLabel = String.format("%d %s", 
                    hour == 0 ? 12 : (hour > 12 ? hour - 12 : hour),
                    hour < 12 ? "am" : "pm");
                gc.fillText(hourLabel, 5, y + 12);
            }
        }
    }
    
    private void renderPlannerTasks(int daysToShow) {
        if (taskOverlay == null || gridCanvas == null) {
            System.out.println("Cannot render planner tasks - overlay or canvas is null");
            return;
        }
        
        taskOverlay.getChildren().clear();
        
        LocalDate startDate = appState.getSelectedDate();
        if (startDate == null) {
            System.out.println("Cannot render planner tasks - selected date is null");
            return;
        }
        
        double columnWidth = gridCanvas.getWidth() / daysToShow;
        
        // Load tasks for the date range
        List<Task> tasksToDisplay = new ArrayList<>();
        
        try {
            LocalDate endDate = startDate.plusDays(daysToShow - 1);
            
            // 1. Load all scheduled tasks in the current week
            for (int i = 0; i < daysToShow; i++) {
                LocalDate date = startDate.plusDays(i);
                List<Task> dayTasks = taskService.getScheduledTasks(date);
                tasksToDisplay.addAll(dayTasks);
            }
            
            // 2. Load ALL repeating tasks from database (regardless of date)
            //    and generate occurrences for the current week
            if (repeatService != null) {
                List<Task> repeatingTasks = taskService.getAllRepeatingTasks();
                
                for (Task repeatingTask : repeatingTasks) {
                    // Generate occurrences for this repeating task in the current date range
                    List<Task> occurrences = repeatService.generateTaskOccurrences(repeatingTask, startDate, endDate);
                    tasksToDisplay.addAll(occurrences);
                }
            }
            
            // Remove duplicates (in case a repeating task also appears in scheduled tasks)
            Set<String> seen = new HashSet<>();
            tasksToDisplay = tasksToDisplay.stream()
                .filter(task -> {
                    String key = task.getId() + "_" + task.getDueDate() + "_" + task.getDueTime();
                    return seen.add(key);
                })
                .collect(java.util.stream.Collectors.toList());
                
        } catch (Exception e) {
            System.err.println("Error loading tasks for planner: " + e.getMessage());
            e.printStackTrace();
        }
        
        for (Task task : tasksToDisplay) {
            try {
                LocalDate taskDate = task.getDueDate();
                LocalTime taskTime = task.getDueTime();
                
                if (taskDate == null || taskTime == null) continue;
                
                // Calculate day index
                long dayOffset = java.time.temporal.ChronoUnit.DAYS.between(startDate, taskDate);
                if (dayOffset < 0 || dayOffset >= daysToShow) continue; // Out of view
                
                // Calculate position
                double x = dayOffset * columnWidth;
                double y = 30 + (taskTime.getHour() * HOUR_HEIGHT) + (taskTime.getMinute() * HOUR_HEIGHT / 60.0);
                
                // Calculate height from duration
                Integer durationMinutes = task.getDurationMinutes();
                if (durationMinutes == null) durationMinutes = 60; // Default 1 hour
                double height = (durationMinutes / 60.0) * HOUR_HEIGHT;
                
                // Reserve space for hour labels (30px) and add padding
                final double HOUR_LABEL_WIDTH = 30;
                double taskWidth = columnWidth - HOUR_LABEL_WIDTH - 8;
                
                // Create task block
                VBox taskBlock = createTaskBlock(task, taskWidth, height);
                taskBlock.setLayoutX(x + HOUR_LABEL_WIDTH + 4);
                taskBlock.setLayoutY(y);
                
                taskOverlay.getChildren().add(taskBlock);
            } catch (Exception e) {
                System.err.println("Error rendering task: " + task.getTitle() + " - " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
    
    private VBox createTaskBlock(Task task, double width, double height) {
        VBox block = new VBox(2);
        block.setPrefSize(width, height);
        block.setMaxSize(width, height);
        
        // Different color for repeating tasks
        String backgroundColor = "#4A90E2";
        String borderColor = "#2E5C8A";
        if (task.getRepeatType() != null && task.getRepeatType() != RepeatType.NONE) {
            backgroundColor = "#9B59B6"; // Purple for repeating tasks
            borderColor = "#6C3483";
        }
        
        block.setStyle("-fx-background-color: " + backgroundColor + "; -fx-background-radius: 4; -fx-padding: 4; " +
                      "-fx-border-color: " + borderColor + "; -fx-border-width: 1; -fx-border-radius: 4;");
        
        // Task title with repeat indicator
        String titleText = task.getTitle();
        if (task.getRepeatType() != null && task.getRepeatType() != RepeatType.NONE) {
            String repeatIcon = "🔄 ";
            titleText = repeatIcon + titleText;
        }
        
        Label titleLabel = new Label(titleText);
        titleLabel.setTextFill(Color.WHITE);
        titleLabel.setFont(Font.font(11));
        titleLabel.setWrapText(true);
        titleLabel.setMaxWidth(width - 8);
        
        // Time label
        LocalTime time = task.getDueTime();
        String timeStr = time != null ? String.format("%02d:%02d", time.getHour(), time.getMinute()) : "";
        Label timeLabel = new Label(timeStr);
        timeLabel.setTextFill(Color.rgb(200, 220, 255));
        timeLabel.setFont(Font.font(9));
        
        block.getChildren().addAll(titleLabel, timeLabel);
        
        // Double-click to edit
        block.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                System.out.println("Double-clicked task: " + task.getTitle());
                // TODO: Show task edit dialog
            }
        });
        
        // Add spacer to push everything to top
        Region spacer = new Region();
        VBox.setVgrow(spacer, javafx.scene.layout.Priority.ALWAYS);
        block.getChildren().add(spacer);
        
        // Add resize handle at bottom using Region for better positioning
        Region resizeHandle = new Region();
        resizeHandle.setPrefHeight(8);
        resizeHandle.setMinHeight(8);
        resizeHandle.setMaxHeight(8);
        resizeHandle.setStyle("-fx-background-color: rgba(255,255,255,0.3); -fx-cursor: s-resize;");
        
        // Resize drag logic
        final double[] initialY = new double[1];
        final double[] initialHeight = new double[1];
        
        resizeHandle.setOnMousePressed(e -> {
            initialY[0] = e.getSceneY();
            initialHeight[0] = block.getPrefHeight();
            e.consume();
        });
        
        resizeHandle.setOnMouseDragged(e -> {
            double deltaY = e.getSceneY() - initialY[0];
            double newHeight = Math.max(30, initialHeight[0] + deltaY); // Minimum 30px
            block.setPrefHeight(newHeight);
            block.setMaxHeight(newHeight);
            e.consume();
        });
        
        resizeHandle.setOnMouseReleased(e -> {
            // Update task duration in database
            double newHeight = block.getPrefHeight();
            int newDuration = (int) Math.round((newHeight / HOUR_HEIGHT) * 60);
            
            try {
                taskService.updateDuration(task.getId(), newDuration);
                task.setDurationMinutes(newDuration);
                System.out.println("Updated task duration to " + newDuration + " minutes");
            } catch (Exception ex) {
                System.err.println("Error updating task duration: " + ex.getMessage());
            }
            e.consume();
        });
        
        // Add resize handle to block
        block.getChildren().add(resizeHandle);
        
        return block;
    }
    
    private void setupInboxDragSource() {
        inboxListView.setCellFactory(lv -> {
            TaskListCell cell = new TaskListCell();
            
            cell.setOnDragDetected(event -> {
                Task task = cell.getItem();
                if (task == null) return;
                
                Dragboard db = cell.startDragAndDrop(TransferMode.MOVE);
                ClipboardContent content = new ClipboardContent();
                content.putString(String.valueOf(task.getId()));
                db.setContent(content);
                
                event.consume();
            });
            
            return cell;
        });
    }
    
    private void setupPlannerDropTarget(Pane overlay, double columnWidth, int daysToShow) {
        overlay.setOnDragOver(event -> {
            if (event.getGestureSource() != overlay && event.getDragboard().hasString()) {
                event.acceptTransferModes(TransferMode.MOVE);
            }
            event.consume();
        });
        
        overlay.setOnDragDropped(event -> {
            Dragboard db = event.getDragboard();
            boolean success = false;
            
            if (db.hasString()) {
                try {
                    Integer taskId = Integer.valueOf(db.getString());
                    
                    // Calculate drop position
                    double x = event.getX();
                    double y = event.getY() - 30; // Subtract header height
                    
                    // Calculate day index
                    int dayIndex = (int) (x / columnWidth);
                    if (dayIndex < 0) dayIndex = 0;
                    if (dayIndex >= daysToShow) dayIndex = daysToShow - 1;
                    
                    LocalDate startDate = appState.getSelectedDate();
                    if (startDate == null) startDate = LocalDate.now();
                    LocalDate targetDate = startDate.plusDays(dayIndex);
                    
                    // Calculate hour
                    int hour = (int) (y / HOUR_HEIGHT);
                    if (hour < 0) hour = 0;
                    if (hour >= HOURS) hour = HOURS - 1;
                    
                    LocalTime targetTime = LocalTime.of(hour, 0);
                    
                    // Schedule task
                    taskService.scheduleTask(taskId, targetDate, targetTime);
                    
                    // Refresh
                    appState.refreshInbox();
                    appState.refreshPlanner();
                    
                    success = true;
                } catch (Exception e) {
                    System.err.println("Error scheduling task: " + e.getMessage());
                    e.printStackTrace();
                }
            }
            
            event.setDropCompleted(success);
            event.consume();
        });
    }
    
    private void startCurrentTimeIndicator(double columnWidth, double gridHeight, int daysToShow) {
        // Stop existing updater
        if (currentTimeUpdater != null) {
            currentTimeUpdater.stop();
        }
        
        currentTimeUpdater = new AnimationTimer() {
            private long lastUpdate = 0;
            
            @Override
            public void handle(long now) {
                // Update every 60 seconds
                if (now - lastUpdate < 60_000_000_000L) return;
                lastUpdate = now;
                
                drawCurrentTimeIndicator(columnWidth, gridHeight, daysToShow);
            }
        };
        
        // Draw immediately
        drawCurrentTimeIndicator(columnWidth, gridHeight, daysToShow);
        
        // Start updater
        currentTimeUpdater.start();
    }
    
    private void drawCurrentTimeIndicator(double columnWidth, double gridHeight, int daysToShow) {
        if (gridCanvas == null) return;
        
        LocalDate startDate = appState.getSelectedDate();
        if (startDate == null) startDate = LocalDate.now();
        
        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now();
        
        // Find today's column
        long dayOffset = java.time.temporal.ChronoUnit.DAYS.between(startDate, today);
        if (dayOffset < 0 || dayOffset >= daysToShow) return; // Today not in view
        
        double x = dayOffset * columnWidth;
        double y = 30 + (now.getHour() * HOUR_HEIGHT) + (now.getMinute() * HOUR_HEIGHT / 60.0);
        
        GraphicsContext gc = gridCanvas.getGraphicsContext2D();
        
        // Redraw grid first (to clear old indicator)
        drawGrid(columnWidth, gridHeight, daysToShow);
        
        // Draw red line
        gc.setStroke(Color.RED);
        gc.setLineWidth(2.0);
        gc.strokeLine(x, y, x + columnWidth, y);
        
        // Draw time label
        gc.setFill(Color.RED);
        gc.setFont(Font.font(10));
        String timeStr = String.format("%02d:%02d", now.getHour(), now.getMinute());
        gc.fillText(timeStr, x + 5, y - 3);
    }
    
    private void loadBoardColumns() {
        try {
            columnsContainer.getChildren().clear();
            List<Column> columns = appState.getBoardColumns();
            
            for (Column column : columns) {
                VBox columnBox = createColumnUI(column);
                columnsContainer.getChildren().add(columnBox);
            }
            
            // Add "+ Column" button at the end
            VBox addColumnBox = new VBox();
            addColumnBox.setPrefWidth(280);
            addColumnBox.setMinWidth(280);
            addColumnBox.setMaxWidth(280);
            addColumnBox.setAlignment(javafx.geometry.Pos.TOP_CENTER);
            addColumnBox.setPadding(new javafx.geometry.Insets(10));
            
            Button addColumnBtn = new Button("+ Column");
            addColumnBtn.getStyleClass().add("board-action-btn");
            addColumnBtn.setOnAction(e -> handleNewColumn());
            addColumnBtn.setMaxWidth(Double.MAX_VALUE);
            
            addColumnBox.getChildren().add(addColumnBtn);
            columnsContainer.getChildren().add(addColumnBox);
            
        } catch (Exception e) {
            System.err.println("Error loading columns: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private VBox createColumnUI(Column column) {
        VBox columnBox = new VBox(10);
        columnBox.setPrefWidth(280);
        columnBox.setMinWidth(280);
        columnBox.setMaxWidth(280);
        columnBox.getStyleClass().add("column-container");
        
        // Header with title and menu
        HBox header = new HBox(10);
        header.setStyle("-fx-alignment: center-left;");
        
        Label titleLabel = new Label(column.getName());
        titleLabel.getStyleClass().add("column-header");
        titleLabel.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(titleLabel, javafx.scene.layout.Priority.ALWAYS);
        
        // Menu button
        MenuButton menuBtn = new MenuButton("⋮");
        menuBtn.setStyle("-fx-font-size: 16;");
        menuBtn.getStyleClass().add("menu-button");
        
        MenuItem renameItem = new MenuItem("Đổi tên");
        renameItem.setOnAction(e -> handleRenameColumn(column));
        
        MenuItem deleteItem = new MenuItem("Xóa");
        deleteItem.setOnAction(e -> handleDeleteColumn(column));
        
        menuBtn.getItems().addAll(renameItem, deleteItem);
        
        header.getChildren().addAll(titleLabel, menuBtn);
        
        // Tasks list
        ListView<Task> tasksList = new ListView<>();
        tasksList.setPrefHeight(400);
        tasksList.setPlaceholder(new Label("Không có task"));
        tasksList.getStyleClass().add("column-task-list");
        VBox.setVgrow(tasksList, javafx.scene.layout.Priority.ALWAYS);
        
        // Set cell factory to display task with edit button
        tasksList.setCellFactory(lv -> new ListCell<Task>() {
            private final HBox container = new HBox(8);
            private final Label titleLabel = new Label();
            private final Button editButton = new Button("⋮");
            
            {
                container.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                titleLabel.setMaxWidth(Double.MAX_VALUE);
                javafx.scene.layout.HBox.setHgrow(titleLabel, javafx.scene.layout.Priority.ALWAYS);
                editButton.setStyle("-fx-background-color: transparent; -fx-text-fill: #999; " +
                                  "-fx-font-size: 26px; -fx-font-weight: bold; -fx-padding: 0 6px; -fx-cursor: hand;");
                editButton.setOnAction(e -> {
                    Task t = getItem();
                    if (t != null) showTaskEditDialog(t);
                });
                container.getChildren().addAll(titleLabel, editButton);
            }
            
            @Override
            protected void updateItem(Task task, boolean empty) {
                super.updateItem(task, empty);
                if (empty || task == null) {
                    setGraphic(null);
                } else {
                    titleLabel.setText(task.getTitle());
                    titleLabel.setStyle("-fx-text-fill: #B6C2CF;");
                    setStyle("-fx-background-color: #22272E; -fx-background-radius: 8px; -fx-padding: 8px;");
                    setGraphic(container);
                }
            }
        });
        
        // Load tasks for this column
        try {
            List<Task> columnTasks = taskService.getColumnTasks(column.getId());
            tasksList.getItems().setAll(columnTasks);
        } catch (Exception e) {
            System.err.println("Error loading tasks for column: " + e.getMessage());
        }
        
        // Setup drag-drop target
        tasksList.setOnDragOver(event -> {
            if (event.getGestureSource() != tasksList && event.getDragboard().hasString()) {
                event.acceptTransferModes(TransferMode.MOVE);
            }
            event.consume();
        });
        
        tasksList.setOnDragDropped(event -> {
            Dragboard db = event.getDragboard();
            boolean success = false;
            
            if (db.hasString()) {
                try {
                    Integer taskId = Integer.valueOf(db.getString());
                    Task task = taskService.getTask(taskId);
                    
                    if (task != null) {
                        // Move task to this column
                        task.setColumnId(column.getId());
                        taskService.updateTask(task);
                        
                        // Refresh views
                        appState.refreshInbox();
                        appState.refreshBoard();
                        loadBoardColumns();
                        
                        success = true;
                    }
                } catch (Exception e) {
                    System.err.println("Error moving task to column: " + e.getMessage());
                    e.printStackTrace();
                }
            }
            
            event.setDropCompleted(success);
            event.consume();
        });
        
        // Add task button
        Button addTaskBtn = new Button("+ Thêm task");
        addTaskBtn.setMaxWidth(Double.MAX_VALUE);
        addTaskBtn.setStyle("-fx-background-color: transparent; -fx-border-color: #ddd; -fx-border-radius: 4;");
        addTaskBtn.setOnAction(e -> handleAddTaskToColumn(column, tasksList));
        
        columnBox.getChildren().addAll(header, tasksList, addTaskBtn);
        
        return columnBox;
    }
    
    private void handleAddTaskToColumn(Column column, ListView<Task> tasksList) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Thêm Task");
        dialog.setHeaderText("Thêm task mới vào: " + column.getName());
        dialog.setContentText("Tiêu đề:");
        
        dialog.showAndWait().ifPresent(title -> {
            if (title == null || title.trim().isEmpty()) {
                return;
            }
            
            try {
                Task newTask = new Task();
                newTask.setTitle(title.trim());
                newTask.setColumnId(column.getId());
                newTask.setCompleted(false);
                newTask.setRepeatType(com.taskflow.model.RepeatType.NONE);
                
                Task createdTask = taskService.createTask(newTask);
                
                // Refresh and reload
                appState.refreshBoard();
                loadBoardColumns();
                
                showInfo("Task '" + title.trim() + "' đã được tạo!");
            } catch (Exception ex) {
                showError("Lỗi tạo task: " + ex.getMessage());
                ex.printStackTrace();
            }
        });
    }
    
    private void handleRenameColumn(Column column) {
        TextInputDialog dialog = new TextInputDialog(column.getName());
        dialog.setTitle("Đổi tên Column");
        dialog.setHeaderText("Nhập tên mới cho column:");
        dialog.setContentText("Tên:");
        
        dialog.showAndWait().ifPresent(newName -> {
            if (newName == null || newName.trim().isEmpty()) {
                showError("Tên column không được để trống!");
                return;
            }
            
            try {
                column.setName(newName.trim());
                columnService.updateColumn(column);
                appState.refreshBoard();
                loadBoardColumns();
                showInfo("Column đã được đổi tên!");
            } catch (Exception e) {
                showError("Lỗi đổi tên column: " + e.getMessage());
                e.printStackTrace();
            }
        });
    }
    
    private void handleDeleteColumn(Column column) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xác nhận xóa Column");
        confirm.setHeaderText("Bạn có chắc muốn xóa column: " + column.getName() + "?");
        confirm.setContentText("Tất cả tasks trong column này sẽ bị xóa vĩnh viễn!");
        
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    columnService.deleteColumn(column.getId());
                    appState.refreshBoard();
                    loadBoardColumns();
                    showInfo("Column đã được xóa!");
                } catch (Exception e) {
                    showError("Lỗi xóa column: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        });
    }
    
    // -------------------------
    // TOP BAR Actions
    // -------------------------
    
    @FXML
    private void handleSearch() {
        String query = searchField.getText();
        System.out.println("Search: " + query);
        // TODO: Implement global search
    }
    
    @FXML
    private void handleExit() {
        if (currentTimeUpdater != null) {
            currentTimeUpdater.stop();
        }
        Platform.exit();
    }
    
    @FXML
    public void handleNewBoard() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Tạo Board mới");
        dialog.setHeaderText("Nhập tên Board:");
        dialog.setContentText("Tên:");
        
        dialog.showAndWait().ifPresent(name -> {
            if (name == null || name.trim().isEmpty()) {
                showError("Tên board không được để trống!");
                return;
            }
            
            try {
                Board newBoard = boardService.createBoard(name.trim());
                
                // Set as current board
                currentBoard = newBoard;
                updateBoardNameLabel();
                appState.setSelectedBoardId(currentBoard.getId());
                appState.refreshBoard();
                loadBoardColumns();
                
                showInfo("Board '" + newBoard.getName() + "' đã được tạo!");
            } catch (Exception e) {
                showError("Lỗi tạo board: " + e.getMessage());
                e.printStackTrace();
            }
        });
    }
    
    @FXML
    public void handleNewColumn() {
        Integer boardId = appState.getSelectedBoardId();
        if (boardId == null) {
            showError("Vui lòng chọn board trước khi tạo column!");
            return;
        }
        
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Tạo Column mới");
        dialog.setHeaderText("Nhập tên Column:");
        dialog.setContentText("Tên:");
        
        dialog.showAndWait().ifPresent(name -> {
            if (name == null || name.trim().isEmpty()) {
                showError("Tên column không được để trống!");
                return;
            }
            
            try {
                columnService.createColumn(boardId, name.trim());
                appState.refreshBoard();
                loadBoardColumns();
                showInfo("Column '" + name.trim() + "' đã được tạo!");
            } catch (Exception e) {
                showError("Lỗi tạo column: " + e.getMessage());
                e.printStackTrace();
            }
        });
    }
    
    @FXML
    private void handleNewTaskQuick() {
        // TODO: Show quick task creation dialog
        System.out.println("Quick task creation");
    }
    
    @FXML
    public void handleRenameBoard() {
        if (currentBoard == null) {
            showError("Không có board để đổi tên!");
            return;
        }
        
        TextInputDialog dialog = new TextInputDialog(currentBoard.getName());
        dialog.setTitle("Đổi tên Board");
        dialog.setHeaderText("Nhập tên mới cho board:");
        dialog.setContentText("Tên:");
        
        dialog.showAndWait().ifPresent(newName -> {
            if (newName == null || newName.trim().isEmpty()) {
                showError("Tên board không được để trống!");
                return;
            }
            
            try {
                currentBoard.setName(newName.trim());
                boardService.updateBoard(currentBoard);
                updateBoardNameLabel();
                showInfo("Board đã được đổi tên thành '" + newName.trim() + "'!");
            } catch (Exception e) {
                showError("Lỗi đổi tên board: " + e.getMessage());
                e.printStackTrace();
            }
        });
    }
    
    @FXML
    public void handleDeleteBoard() {
        if (currentBoard == null) {
            showError("Không có board để xóa!");
            return;
        }
        
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xác nhận xóa Board");
        confirm.setHeaderText("Bạn có chắc muốn xóa board: " + currentBoard.getName() + "?");
        confirm.setContentText("Tất cả columns và tasks trong board này sẽ bị xóa vĩnh viễn!");
        
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    boardService.deleteBoard(currentBoard.getId());
                    
                    // Reload boards
                    List<Board> boards = boardService.getBoards();
                    
                    // If no boards remain, create default
                    if (boards.isEmpty()) {
                        Board defaultBoard = boardService.createBoard("Dự án của tôi");
                        boards = boardService.getBoards();
                    }
                    
                    // Set first board as current
                    if (!boards.isEmpty()) {
                        currentBoard = boards.get(0);
                        updateBoardNameLabel();
                        appState.setSelectedBoardId(currentBoard.getId());
                        appState.refreshBoard();
                        loadBoardColumns();
                    }
                    
                    showInfo("Board đã được xóa!");
                } catch (Exception e) {
                    showError("Lỗi xóa board: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        });
    }
    
    @FXML
    private void handleClearSearch() {
        taskSearchField.clear();
        // TODO: Reload all board tasks
    }
    
    // -------------------------
    // Helper Methods
    // -------------------------
    
    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Lỗi");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
    
    private void showInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Thông báo");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.show(); // Non-blocking
    }
    
    /**
     * Show dialog to edit task time and repeat settings
     */
    private void showTaskEditDialog(Task task) {
        // Create dialog for time editing
        Dialog<Boolean> dialog = new Dialog<>();
        dialog.setTitle("Chỉnh sửa task");
        dialog.setHeaderText("Task: " + task.getTitle());
        
        // Create form
        javafx.scene.layout.GridPane grid = new javafx.scene.layout.GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));
        
        DatePicker datePicker = new DatePicker(task.getDueDate());
        TextField timeField = new TextField();
        if (task.getDueTime() != null) {
            timeField.setText(task.getDueTime().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")));
        }
        TextField durationField = new TextField();
        if (task.getDurationMinutes() != null) {
            durationField.setText(String.valueOf(task.getDurationMinutes()));
        } else {
            durationField.setText("60");
        }
        
        // Repeat settings
        ComboBox<RepeatType> repeatTypeCombo = new ComboBox<>();
        repeatTypeCombo.getItems().addAll(RepeatType.values());
        repeatTypeCombo.setValue(task.getRepeatType() != null ? task.getRepeatType() : RepeatType.NONE);
        
        // Repeat end date
        DatePicker repeatEndDatePicker = new DatePicker(task.getRepeatEndDate());
        repeatEndDatePicker.setPromptText("Không giới hạn");
        
        // Days of week selection (for WEEKLY/CUSTOM)
        CheckBox monCheckBox = new CheckBox("T2");
        CheckBox tueCheckBox = new CheckBox("T3");
        CheckBox wedCheckBox = new CheckBox("T4");
        CheckBox thuCheckBox = new CheckBox("T5");
        CheckBox friCheckBox = new CheckBox("T6");
        CheckBox satCheckBox = new CheckBox("T7");
        CheckBox sunCheckBox = new CheckBox("CN");
        
        if (task.getRepeatDaysOfWeek() != null) {
            if (task.getRepeatDaysOfWeek().contains(java.time.DayOfWeek.MONDAY)) monCheckBox.setSelected(true);
            if (task.getRepeatDaysOfWeek().contains(java.time.DayOfWeek.TUESDAY)) tueCheckBox.setSelected(true);
            if (task.getRepeatDaysOfWeek().contains(java.time.DayOfWeek.WEDNESDAY)) wedCheckBox.setSelected(true);
            if (task.getRepeatDaysOfWeek().contains(java.time.DayOfWeek.THURSDAY)) thuCheckBox.setSelected(true);
            if (task.getRepeatDaysOfWeek().contains(java.time.DayOfWeek.FRIDAY)) friCheckBox.setSelected(true);
            if (task.getRepeatDaysOfWeek().contains(java.time.DayOfWeek.SATURDAY)) satCheckBox.setSelected(true);
            if (task.getRepeatDaysOfWeek().contains(java.time.DayOfWeek.SUNDAY)) sunCheckBox.setSelected(true);
        }
        
        HBox daysOfWeekBox = new HBox(5);
        daysOfWeekBox.getChildren().addAll(monCheckBox, tueCheckBox, wedCheckBox, thuCheckBox, 
                                           friCheckBox, satCheckBox, sunCheckBox);
        
        TextField repeatIntervalField = new TextField();
        if (task.getRepeatInterval() != null) {
            repeatIntervalField.setText(String.valueOf(task.getRepeatInterval()));
        }
        repeatIntervalField.setPromptText("2");
        repeatIntervalField.setPrefWidth(60);
        
        ComboBox<com.taskflow.model.RepeatUnit> repeatUnitCombo = new ComboBox<>();
        repeatUnitCombo.getItems().addAll(com.taskflow.model.RepeatUnit.values());
        if (task.getRepeatUnit() != null) {
            repeatUnitCombo.setValue(task.getRepeatUnit());
        } else {
            repeatUnitCombo.setValue(com.taskflow.model.RepeatUnit.DAY);
        }
        
        // Custom repeat box
        HBox customRepeatBox = new HBox(5);
        customRepeatBox.getChildren().addAll(
            new Label("Mỗi"), repeatIntervalField, repeatUnitCombo
        );
        customRepeatBox.setVisible(repeatTypeCombo.getValue() == RepeatType.CUSTOM);
        
        // Update visibility based on repeat type
        boolean showWeeklyOptions = repeatTypeCombo.getValue() == RepeatType.WEEKLY || 
                                   repeatTypeCombo.getValue() == RepeatType.CUSTOM;
        daysOfWeekBox.setVisible(showWeeklyOptions);
        repeatEndDatePicker.setVisible(repeatTypeCombo.getValue() != RepeatType.NONE);
        
        repeatTypeCombo.valueProperty().addListener((obs, old, newVal) -> {
            customRepeatBox.setVisible(newVal == RepeatType.CUSTOM);
            boolean showDays = newVal == RepeatType.WEEKLY || newVal == RepeatType.CUSTOM;
            daysOfWeekBox.setVisible(showDays);
            repeatEndDatePicker.setVisible(newVal != RepeatType.NONE);
        });
        
        int row = 0;
        grid.add(new Label("Ngày:"), 0, row);
        grid.add(datePicker, 1, row++);
        grid.add(new Label("Giờ (HH:mm):"), 0, row);
        grid.add(timeField, 1, row++);
        grid.add(new Label("Thời lượng (phút):"), 0, row);
        grid.add(durationField, 1, row++);
        grid.add(new Label("Lặp lại:"), 0, row);
        grid.add(repeatTypeCombo, 1, row++);
        grid.add(customRepeatBox, 1, row++);
        grid.add(new Label("Các ngày:"), 0, row);
        grid.add(daysOfWeekBox, 1, row++);
        grid.add(new Label("Kết thúc lặp:"), 0, row);
        grid.add(repeatEndDatePicker, 1, row++);
        
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        
        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == ButtonType.OK) {
                try {
                    LocalDate date = datePicker.getValue();
                    LocalTime time = null;
                    if (!timeField.getText().trim().isEmpty()) {
                        time = LocalTime.parse(timeField.getText().trim(), 
                            java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
                    }
                    Integer duration = null;
                    if (!durationField.getText().trim().isEmpty()) {
                        duration = Integer.parseInt(durationField.getText().trim());
                    }
                    
                    // Update repeat settings
                    RepeatType repeatType = repeatTypeCombo.getValue();
                    task.setRepeatType(repeatType);
                    
                    if (repeatType == RepeatType.CUSTOM) {
                        Integer interval = null;
                        if (!repeatIntervalField.getText().trim().isEmpty()) {
                            interval = Integer.parseInt(repeatIntervalField.getText().trim());
                        }
                        task.setRepeatInterval(interval);
                        task.setRepeatUnit(repeatUnitCombo.getValue());
                    } else {
                        task.setRepeatInterval(null);
                        task.setRepeatUnit(null);
                    }
                    
                    // Update repeat end date
                    task.setRepeatEndDate(repeatEndDatePicker.getValue());
                    
                    // Update days of week
                    if (repeatType == RepeatType.WEEKLY || repeatType == RepeatType.CUSTOM) {
                        java.util.Set<java.time.DayOfWeek> selectedDays = new java.util.HashSet<>();
                        if (monCheckBox.isSelected()) selectedDays.add(java.time.DayOfWeek.MONDAY);
                        if (tueCheckBox.isSelected()) selectedDays.add(java.time.DayOfWeek.TUESDAY);
                        if (wedCheckBox.isSelected()) selectedDays.add(java.time.DayOfWeek.WEDNESDAY);
                        if (thuCheckBox.isSelected()) selectedDays.add(java.time.DayOfWeek.THURSDAY);
                        if (friCheckBox.isSelected()) selectedDays.add(java.time.DayOfWeek.FRIDAY);
                        if (satCheckBox.isSelected()) selectedDays.add(java.time.DayOfWeek.SATURDAY);
                        if (sunCheckBox.isSelected()) selectedDays.add(java.time.DayOfWeek.SUNDAY);
                        task.setRepeatDaysOfWeek(selectedDays.isEmpty() ? null : selectedDays);
                    } else {
                        task.setRepeatDaysOfWeek(null);
                    }
                    
                    // Update task
                    task.setDueDate(date);
                    task.setDueTime(time);
                    task.setDurationMinutes(duration);
                    taskService.updateTask(task);
                    
                    // Refresh views
                    appState.refreshInbox();
                    appState.refreshPlanner();
                    appState.refreshBoard();
                    loadBoardColumns();
                    
                    return true;
                } catch (Exception ex) {
                    showError("Lỗi cập nhật task: " + ex.getMessage());
                    ex.printStackTrace();
                    return false;
                }
            }
            return false;
        });
        
        dialog.showAndWait();
    }
    
    /**
     * Custom ListCell for displaying Task objects with time edit menu.
     */
    private class TaskListCell extends ListCell<Task> {
        private final HBox container = new HBox(8);
        private final Label titleLabel = new Label();
        private final Label timeLabel = new Label();
        private final Button menuButton = new Button("⋮");
        
        public TaskListCell() {
            container.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            titleLabel.setMaxWidth(Double.MAX_VALUE);
            javafx.scene.layout.HBox.setHgrow(titleLabel, javafx.scene.layout.Priority.ALWAYS);
            
            // Style for time label
            timeLabel.setStyle("-fx-text-fill: #888; -fx-font-size: 10px;");
            
            // Style for menu button
            menuButton.setStyle("-fx-background-color: transparent; -fx-text-fill: #999; " +
                              "-fx-font-size: 26px; -fx-font-weight: bold; -fx-padding: 0 6px; -fx-cursor: hand;");
            menuButton.setOnAction(e -> showTimeEditMenu(getItem()));
            
            container.getChildren().addAll(titleLabel, timeLabel, menuButton);
        }
        
        @Override
        protected void updateItem(Task task, boolean empty) {
            super.updateItem(task, empty);
            if (empty || task == null) {
                setGraphic(null);
            } else {
                titleLabel.setText(task.getTitle());
                
                // Show time if scheduled
                if (task.getDueDate() != null) {
                    String dateStr = task.getDueDate().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM"));
                    String timeStr = task.getDueTime() != null ? 
                        task.getDueTime().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")) : "All-day";
                    timeLabel.setText(dateStr + " " + timeStr);
                } else {
                    timeLabel.setText("");
                }
                
                setGraphic(container);
            }
        }
        
        private void showTimeEditMenu(Task task) {
            if (task == null) return;
            
            // Create context menu
            ContextMenu menu = new ContextMenu();
            
            // Edit time option
            MenuItem editItem = new MenuItem("Chỉnh sửa thời gian");
            editItem.setOnAction(e -> showTimeEditDialog(task));
            
            // Delete option
            MenuItem deleteItem = new MenuItem("Xóa");
            deleteItem.setOnAction(e -> {
                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                confirm.setTitle("Xác nhận xóa");
                confirm.setHeaderText("Bạn có chắc muốn xóa task này?");
                confirm.setContentText(task.getTitle());
                
                confirm.showAndWait().ifPresent(response -> {
                    if (response == ButtonType.OK) {
                        try {
                            taskService.deleteTask(task.getId());
                            appState.refreshInbox();
                            appState.refreshPlanner();
                        } catch (Exception ex) {
                            showError("Lỗi xóa task: " + ex.getMessage());
                        }
                    }
                });
            });
            
            menu.getItems().addAll(editItem, deleteItem);
            menu.show(menuButton, javafx.geometry.Side.BOTTOM, 0, 0);
        }
        
        private void showTimeEditDialog(Task task) {
            // Create dialog for time editing
            Dialog<Boolean> dialog = new Dialog<>();
            dialog.setTitle("Chỉnh sửa thời gian");
            dialog.setHeaderText("Task: " + task.getTitle());
            
            // Create form
            javafx.scene.layout.GridPane grid = new javafx.scene.layout.GridPane();
            grid.setHgap(10);
            grid.setVgap(10);
            grid.setPadding(new Insets(20, 150, 10, 10));
            
            DatePicker datePicker = new DatePicker(task.getDueDate());
            TextField timeField = new TextField();
            if (task.getDueTime() != null) {
                timeField.setText(task.getDueTime().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")));
            }
            TextField durationField = new TextField();
            if (task.getDurationMinutes() != null) {
                durationField.setText(String.valueOf(task.getDurationMinutes()));
            } else {
                durationField.setText("60");
            }
            
            // Repeat settings
            ComboBox<RepeatType> repeatTypeCombo = new ComboBox<>();
            repeatTypeCombo.getItems().addAll(RepeatType.values());
            repeatTypeCombo.setValue(task.getRepeatType() != null ? task.getRepeatType() : RepeatType.NONE);
            
            // Repeat end date
            DatePicker repeatEndDatePicker = new DatePicker(task.getRepeatEndDate());
            repeatEndDatePicker.setPromptText("Không giới hạn");
            
            // Days of week selection (for WEEKLY/CUSTOM)
            CheckBox monCheckBox = new CheckBox("T2");
            CheckBox tueCheckBox = new CheckBox("T3");
            CheckBox wedCheckBox = new CheckBox("T4");
            CheckBox thuCheckBox = new CheckBox("T5");
            CheckBox friCheckBox = new CheckBox("T6");
            CheckBox satCheckBox = new CheckBox("T7");
            CheckBox sunCheckBox = new CheckBox("CN");
            
            if (task.getRepeatDaysOfWeek() != null) {
                if (task.getRepeatDaysOfWeek().contains(java.time.DayOfWeek.MONDAY)) monCheckBox.setSelected(true);
                if (task.getRepeatDaysOfWeek().contains(java.time.DayOfWeek.TUESDAY)) tueCheckBox.setSelected(true);
                if (task.getRepeatDaysOfWeek().contains(java.time.DayOfWeek.WEDNESDAY)) wedCheckBox.setSelected(true);
                if (task.getRepeatDaysOfWeek().contains(java.time.DayOfWeek.THURSDAY)) thuCheckBox.setSelected(true);
                if (task.getRepeatDaysOfWeek().contains(java.time.DayOfWeek.FRIDAY)) friCheckBox.setSelected(true);
                if (task.getRepeatDaysOfWeek().contains(java.time.DayOfWeek.SATURDAY)) satCheckBox.setSelected(true);
                if (task.getRepeatDaysOfWeek().contains(java.time.DayOfWeek.SUNDAY)) sunCheckBox.setSelected(true);
            }
            
            HBox daysOfWeekBox = new HBox(5);
            daysOfWeekBox.getChildren().addAll(monCheckBox, tueCheckBox, wedCheckBox, thuCheckBox, 
                                               friCheckBox, satCheckBox, sunCheckBox);
            
            TextField repeatIntervalField = new TextField();
            if (task.getRepeatInterval() != null) {
                repeatIntervalField.setText(String.valueOf(task.getRepeatInterval()));
            }
            repeatIntervalField.setPromptText("2");
            repeatIntervalField.setPrefWidth(60);
            
            ComboBox<com.taskflow.model.RepeatUnit> repeatUnitCombo = new ComboBox<>();
            repeatUnitCombo.getItems().addAll(com.taskflow.model.RepeatUnit.values());
            if (task.getRepeatUnit() != null) {
                repeatUnitCombo.setValue(task.getRepeatUnit());
            } else {
                repeatUnitCombo.setValue(com.taskflow.model.RepeatUnit.DAY);
            }
            
            // Custom repeat box
            HBox customRepeatBox = new HBox(5);
            customRepeatBox.getChildren().addAll(
                new Label("Mỗi"), repeatIntervalField, repeatUnitCombo
            );
            customRepeatBox.setVisible(repeatTypeCombo.getValue() == RepeatType.CUSTOM);
            
            // Update visibility based on repeat type
            boolean showWeeklyOptions = repeatTypeCombo.getValue() == RepeatType.WEEKLY || 
                                       repeatTypeCombo.getValue() == RepeatType.CUSTOM;
            daysOfWeekBox.setVisible(showWeeklyOptions);
            repeatEndDatePicker.setVisible(repeatTypeCombo.getValue() != RepeatType.NONE);
            
            repeatTypeCombo.valueProperty().addListener((obs, old, newVal) -> {
                customRepeatBox.setVisible(newVal == RepeatType.CUSTOM);
                boolean showDays = newVal == RepeatType.WEEKLY || newVal == RepeatType.CUSTOM;
                daysOfWeekBox.setVisible(showDays);
                repeatEndDatePicker.setVisible(newVal != RepeatType.NONE);
            });
            
            int row = 0;
            grid.add(new Label("Ngày:"), 0, row);
            grid.add(datePicker, 1, row++);
            grid.add(new Label("Giờ (HH:mm):"), 0, row);
            grid.add(timeField, 1, row++);
            grid.add(new Label("Thời lượng (phút):"), 0, row);
            grid.add(durationField, 1, row++);
            grid.add(new Label("Lặp lại:"), 0, row);
            grid.add(repeatTypeCombo, 1, row++);
            grid.add(customRepeatBox, 1, row++);
            grid.add(new Label("Các ngày:"), 0, row);
            grid.add(daysOfWeekBox, 1, row++);
            grid.add(new Label("Kết thúc lặp:"), 0, row);
            grid.add(repeatEndDatePicker, 1, row++);
            
            dialog.getDialogPane().setContent(grid);
            dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
            
            dialog.setResultConverter(dialogButton -> {
                if (dialogButton == ButtonType.OK) {
                    try {
                        LocalDate date = datePicker.getValue();
                        LocalTime time = null;
                        if (!timeField.getText().trim().isEmpty()) {
                            time = LocalTime.parse(timeField.getText().trim(), 
                                java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
                        }
                        Integer duration = null;
                        if (!durationField.getText().trim().isEmpty()) {
                            duration = Integer.parseInt(durationField.getText().trim());
                        }
                        
                        // Update repeat settings
                        RepeatType repeatType = repeatTypeCombo.getValue();
                        task.setRepeatType(repeatType);
                        
                        if (repeatType == RepeatType.CUSTOM) {
                            Integer interval = null;
                            if (!repeatIntervalField.getText().trim().isEmpty()) {
                                interval = Integer.parseInt(repeatIntervalField.getText().trim());
                            }
                            task.setRepeatInterval(interval);
                            task.setRepeatUnit(repeatUnitCombo.getValue());
                        } else {
                            task.setRepeatInterval(null);
                            task.setRepeatUnit(null);
                        }
                        
                        // Update repeat end date
                        task.setRepeatEndDate(repeatEndDatePicker.getValue());
                        
                        // Update days of week
                        if (repeatType == RepeatType.WEEKLY || repeatType == RepeatType.CUSTOM) {
                            java.util.Set<java.time.DayOfWeek> selectedDays = new java.util.HashSet<>();
                            if (monCheckBox.isSelected()) selectedDays.add(java.time.DayOfWeek.MONDAY);
                            if (tueCheckBox.isSelected()) selectedDays.add(java.time.DayOfWeek.TUESDAY);
                            if (wedCheckBox.isSelected()) selectedDays.add(java.time.DayOfWeek.WEDNESDAY);
                            if (thuCheckBox.isSelected()) selectedDays.add(java.time.DayOfWeek.THURSDAY);
                            if (friCheckBox.isSelected()) selectedDays.add(java.time.DayOfWeek.FRIDAY);
                            if (satCheckBox.isSelected()) selectedDays.add(java.time.DayOfWeek.SATURDAY);
                            if (sunCheckBox.isSelected()) selectedDays.add(java.time.DayOfWeek.SUNDAY);
                            task.setRepeatDaysOfWeek(selectedDays.isEmpty() ? null : selectedDays);
                        } else {
                            task.setRepeatDaysOfWeek(null);
                        }
                        
                        // Update task
                        task.setDueDate(date);
                        task.setDueTime(time);
                        task.setDurationMinutes(duration);
                        taskService.updateTask(task);
                        
                        // Refresh views
                        appState.refreshInbox();
                        appState.refreshPlanner();
                        
                        return true;
                    } catch (Exception ex) {
                        showError("Lỗi cập nhật thời gian: " + ex.getMessage());
                        ex.printStackTrace();
                        return false;
                    }
                }
                return false;
            });
            
            dialog.showAndWait();
        }
    }
}
