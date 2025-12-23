package com.taskflow.state;

import com.taskflow.model.Column;
import com.taskflow.model.Task;
import com.taskflow.service.ColumnService;
import com.taskflow.service.TaskService;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Centralized application state store for cross-pane communication.
 * Uses JavaFX properties and observable lists for reactive UI updates.
 *
 * IMPORTANT: Follows layering:
 * Controller/UI -> AppStateStore -> Service -> DAO -> SQLite
 */
public class AppStateStore {
    
    /**
     * View modes for UI navigation
     */
    public enum CurrentView {
        INBOX,
        PLANNER,
        BOARD
    }
    
    /**
     * Layout modes for workspace organization
     */
    public enum LayoutMode {
        SINGLE,      // Only one pane visible
        TWO_PANE,    // Two panes side-by-side
        THREE_PANE   // All three panes visible
    }
    
    private static AppStateStore instance;

    // Properties
    private final ObjectProperty<Integer> selectedBoardId;
    private final ObjectProperty<LocalDate> selectedDate;
    private final IntegerProperty daysVisible;
    
    // UI State Properties
    private final ObjectProperty<CurrentView> currentView;
    private final ObjectProperty<LayoutMode> layoutMode;

    // Observable Lists
    private final ObservableList<Task> inboxTasks;
    private final ObservableList<Task> allDayTasks;
    private final ObservableList<Task> scheduledTasks;
    private final ObservableList<Task> plannerTasks; // Combined list for backward compatibility
    private final ObservableList<Column> boardColumns;

    // Services (NOT DAOs)
    private final TaskService taskService;
    private final ColumnService columnService;

    private AppStateStore() {
        this.taskService = new TaskService();
        this.columnService = new ColumnService();

        this.selectedBoardId = new SimpleObjectProperty<>(null);
        this.selectedDate = new SimpleObjectProperty<>(LocalDate.now());
        this.daysVisible = new SimpleIntegerProperty(7);
        
        // UI State - Default to SINGLE view showing BOARD
        this.currentView = new SimpleObjectProperty<>(CurrentView.BOARD);
        this.layoutMode = new SimpleObjectProperty<>(LayoutMode.SINGLE);

        this.inboxTasks = FXCollections.observableArrayList();
        this.allDayTasks = FXCollections.observableArrayList();
        this.scheduledTasks = FXCollections.observableArrayList();
        this.plannerTasks = FXCollections.observableArrayList();
        this.boardColumns = FXCollections.observableArrayList();
    }

    public static synchronized AppStateStore getInstance() {
        if (instance == null) {
            instance = new AppStateStore();
        }
        return instance;
    }

    // -------------------------
    // Properties
    // -------------------------
    public ObjectProperty<Integer> selectedBoardIdProperty() {
        return selectedBoardId;
    }

    public Integer getSelectedBoardId() {
        return selectedBoardId.get();
    }

    public void setSelectedBoardId(Integer boardId) {
        // Guard: Don't update if value is unchanged
        if (java.util.Objects.equals(this.selectedBoardId.get(), boardId)) {
            return;
        }
        this.selectedBoardId.set(boardId);
    }

    public ObjectProperty<LocalDate> selectedDateProperty() {
        return selectedDate;
    }

    public LocalDate getSelectedDate() {
        return selectedDate.get();
    }

    public void setSelectedDate(LocalDate date) {
        // Guard: Don't update if value is unchanged
        if (java.util.Objects.equals(this.selectedDate.get(), date)) {
            return;
        }
        this.selectedDate.set(date);
    }

    public IntegerProperty daysVisibleProperty() {
        return daysVisible;
    }

    public int getDaysVisible() {
        return daysVisible.get();
    }

    public void setDaysVisible(int days) {
        // Guard: Don't update if value is unchanged
        if (this.daysVisible.get() == days) {
            return;
        }
        this.daysVisible.set(days);
    }
    
    // -------------------------
    // UI State Properties
    // -------------------------
    public ObjectProperty<CurrentView> currentViewProperty() {
        return currentView;
    }
    
    public CurrentView getCurrentView() {
        return currentView.get();
    }
    
    public void setCurrentView(CurrentView view) {
        // Guard: Don't update if value is unchanged
        if (this.currentView.get() == view) {
            return;
        }
        this.currentView.set(view);
    }
    
    public ObjectProperty<LayoutMode> layoutModeProperty() {
        return layoutMode;
    }
    
    public LayoutMode getLayoutMode() {
        return layoutMode.get();
    }
    
    public void setLayoutMode(LayoutMode mode) {
        // Guard: Don't update if value is unchanged
        if (this.layoutMode.get() == mode) {
            return;
        }
        this.layoutMode.set(mode);
    }
    
    /**
     * Compute how many days should be visible in planner based on layout mode.
     * - When SINGLE VIEW mode: show 7-day grid (full weekly)
     * - When TWO_PANE or THREE_PANE mode: show 1-day grid (compact)
     * 
     * @return number of days to display in planner grid
     */
    public int computePlannerDaysVisible() {
        if (layoutMode.get() == LayoutMode.SINGLE) {
            return 7; // Full weekly view when only one pane is visible
        }
        return 1; // Compact single day when planner shares space with other panes
    }

    // -------------------------
    // Observable Lists
    // -------------------------
    public ObservableList<Task> getInboxTasks() {
        return inboxTasks;
    }

    public ObservableList<Task> getAllDayTasks() {
        return allDayTasks;
    }

    public ObservableList<Task> getScheduledTasks() {
        return scheduledTasks;
    }

    /**
     * Combined planner tasks (all-day + scheduled).
     * For backward compatibility with MainController.
     */
    public ObservableList<Task> getPlannerTasks() {
        return plannerTasks;
    }

    /**
     * Convenience list if you want a single list in UI.
     * Returns a new list (not observable) to avoid duplicated state.
     */
    public List<Task> getPlannerTasksCombined() {
        List<Task> combined = new ArrayList<>(allDayTasks.size() + scheduledTasks.size());
        combined.addAll(allDayTasks);
        combined.addAll(scheduledTasks);
        return combined;
    }

    public ObservableList<Column> getBoardColumns() {
        return boardColumns;
    }

    // -------------------------
    // Refresh Methods
    // -------------------------
    /**
     * Refresh inbox tasks (tasks with column_id IS NULL).
     * Safe method that never throws - catches all exceptions and returns empty list.
     */
    public void refreshInbox() {
        try {
            List<Task> tasks = taskService.getInboxTasks();
            inboxTasks.setAll(tasks);
        } catch (Exception e) {
            // Log once, don't spam
            System.err.println("Error refreshing inbox (returning empty): " + e.getMessage());
            inboxTasks.clear();
        }
    }

    /**
     * Refresh planner tasks for the selected date:
     * - all-day: due_date = date, due_time IS NULL
     * - scheduled: due_date = date, due_time IS NOT NULL
     * Safe method that never throws - catches all exceptions and returns empty lists.
     */
    public void refreshPlanner() {
        LocalDate date = selectedDate.get();
        if (date == null) {
            allDayTasks.clear();
            scheduledTasks.clear();
            plannerTasks.clear();
            return;
        }

        try {
            List<Task> allDay = taskService.getAllDayTasks(date);
            List<Task> scheduled = taskService.getScheduledTasks(date);

            allDayTasks.setAll(allDay);
            scheduledTasks.setAll(scheduled);
            
            // Update combined list for backward compatibility
            plannerTasks.clear();
            plannerTasks.addAll(allDay);
            plannerTasks.addAll(scheduled);
        } catch (Exception e) {
            // Log once, don't spam
            System.err.println("Error refreshing planner (returning empty): " + e.getMessage());
            allDayTasks.clear();
            scheduledTasks.clear();
            plannerTasks.clear();
        }
    }

    /**
     * Refresh board columns for the selected board.
     * Safe method that never throws - catches all exceptions and returns empty list.
     */
    public void refreshBoard() {
        Integer boardId = selectedBoardId.get();
        if (boardId == null) {
            boardColumns.clear();
            return;
        }

        try {
            List<Column> columns = columnService.getBoardColumns(boardId);
            boardColumns.setAll(columns);
        } catch (Exception e) {
            // Log once, don't spam
            System.err.println("Error refreshing board (returning empty): " + e.getMessage());
            boardColumns.clear();
        }
    }

    /**
     * Refresh all panes.
     */
    public void refreshAll() {
        refreshInbox();
        refreshPlanner();
        refreshBoard();
    }

    /**
     * Initialize state with default values and load initial data.
     */
    public void initialize(Integer defaultBoardId) {
        this.selectedBoardId.set(defaultBoardId);
        this.selectedDate.set(LocalDate.now());
        this.daysVisible.set(7);
        refreshAll();
    }
}
