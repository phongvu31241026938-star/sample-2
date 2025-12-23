# TASKFLOW Architecture

## 1. Scope & Goals

### 1.1 MVP Scope (Single-user, Offline)
- Desktop app (Windows 11)
- Java 25 + JavaFX 21 (FXML + CSS)
- Single-user, local-only (no cloud, no groups)
- Local persistence: SQLite
- No OS notifications / background services

### 1.2 Product Goal
A modern personal task management app with **Flexible Multi-Pane Workspace**:
**Quick capture → Schedule → Track progress**

**Dynamic 3-Pane Layout System:**
- **SINGLE Mode**: Shows one pane (default: Board)
- **TWO_PANE Mode**: Shows two panes side-by-side
- **THREE_PANE Mode**: Shows all three panes (Inbox | Planner | Board)

**Pane Types:**
- **Inbox**: Quick task capture (no categorization yet)
- **Planner**: Temporal grid view with time-blocking (1-day or 7-day modes)
- **Board**: Kanban board with columns and drag-and-drop

This layout enables a seamless flow:
**Ghi việc → Lên lịch → Theo dõi tiến độ**

### 1.3 Key Technical Features
- **Flexible Layout Modes**: SINGLE / TWO_PANE / THREE_PANE with SplitPane
- **Bottom Navigation Bar**: Pill-style buttons for Inbox, Planner, Board, and Switch Board
- **Planner Adaptive Grid**: 1-day mode (when shown with others) or 7-day mode (when solo)
- **Duration Support**: `duration_minutes` field for time blocking with visual resize
- **Repeat Tasks**: Days-of-week based recurring tasks with virtual occurrence generation
- **Cross-Pane Drag**: Inbox → Planner → Board with drag-and-drop
- **AppStateStore**: Centralized state with JavaFX properties + observable lists
- **Board Switcher Modal**: Overlay modal with board selection and filtering
- **Trello-like UI**: Dark cards with rounded corners, blue accent color

---

## 2. Multi-Pane Workspace System

### 2.1 Layout Modes (AppStateStore.LayoutMode)

**Enum Values:**
```java
public enum LayoutMode {
    SINGLE,      // One pane visible
    TWO_PANE,    // Two panes side-by-side
    THREE_PANE   // All three panes visible
}
```

**Default State:**
- On app start: `LayoutMode.SINGLE` with `CurrentView.BOARD`
- User can toggle between modes via UI controls

**Implementation:**
- Uses JavaFX SplitPane with dynamic visibility
- MainController.applyLayoutBasedOnVisiblePanes() configures SplitPane divider positions
- Pane visibility controlled by AppStateStore observable properties

### 2.2 Current View (AppStateStore.CurrentView)

**Enum Values:**
```java
public enum CurrentView {
    INBOX,
    PLANNER,
    BOARD
}
```

**Purpose:**
- Tracks which pane has "focus" in SINGLE mode
- Used by navigation bar to highlight active button

### 2.3 Bottom Navigation Bar

**Components:**
- 4 pill-style buttons: **Inbox**, **Planner**, **Board**, **Switch**
- Active button highlighted with blue background (#0969DA)
- Fixed at bottom of main window

**Behavior:**
- Click Inbox/Planner/Board: Toggle that pane on/off
- Click Switch: Open board switcher modal
- Navigation state tracked in AppStateStore.currentView

**CSS Classes:**
- `.bottom-nav`: Container with dark background and border
- `.nav-button`: Transparent pill button
- `.nav-button.active`: Blue background with shadow
- `.nav-button:hover`: Light background overlay

---

## 3. LEFT PANE - Inbox (Quick Capture)

### 3.1 UI Components
**FXML**: `pane-inbox.fxml`
**Controller**: None (handled by MainController)

**Components:**
- **Header Label**: "📥 Inbox" with `.pane-header` style
- **Quick Add HBox**: TextField + "+" Button
  - TextField (fx:id="inboxTitleField"): Prompt "Ghi nhanh task..."
  - Button (styleClass="inbox-add-btn"): Calls onAddInboxTask()
- **Task ListView** (fx:id="inboxListView"): Shows inbox tasks (column_id IS NULL)

### 3.2 Core Purpose
- Quick task capture without categorization
- Not assigned to board/column yet
- Not scheduled yet (just inbox/draft)
- Drag-and-drop source for Planner and Board

### 3.3 Data Binding
```java
// MainController.setupPaneBindings()
inboxListView.setItems(appState.getInboxTasks());
```

### 3.4 Interactions
- **Create**: Type in TextField, press Enter → TaskService.createInboxTask()
- **Edit**: Right-click context menu → Edit task modal
- **Delete**: Right-click context menu → Confirm deletion
- **Drag**: Click + drag task → Planner or Board

---

## 4. CENTER PANE - Planner (Temporal Grid View)

### 4.1 UI Components
**FXML**: `pane-planner.fxml`
**Controller**: `PlannerPaneController`

**Components:**
- **Header Label**: "📅 Planner" with `.pane-header` style
- **Date Navigation HBox**:
  - DatePicker (fx:id="plannerDatePicker")
  - Button "<" (onPlannerPrevious)
  - Button "Today" (onPlannerToday)
  - Button ">" (onPlannerNext)
- **ScrollPane** (styleClass="planner-scroll"):
  - StackPane (fx:id="plannerGridContainer", styleClass="planner-card planner-grid-container")
  - Grid built programmatically in MainController

### 4.2 Adaptive Grid Modes

**Algorithm** (AppStateStore.computePlannerDaysVisible()):
```java
if (THREE_PANE mode || TWO_PANE mode with Planner + others) {
    return 1;  // 1-day mode: single date column
} else if (SINGLE mode with Planner only) {
    return 7;  // 7-day mode: week view
} else {
    return 1;  // Default
}
```

**Grid Structure:**
- **Horizontal (X)**: 1 or 7 days based on mode
- **Vertical (Y)**: 24 hours (00:00 to 23:00)
- **Cell Height**: Configurable (e.g., 60px per hour)

### 4.3 Visual Elements
- **White Canvas Card**: `.planner-card` with white background (#FFFFFF), rounded 16px
- **Current Time Indicator**: Red horizontal line at current hour (#F85149)
- **Grid Lines**: Subtle borders for day/hour cells
- **Task Blocks**: Blue cards (#0969DA) with title, positioned at (day, hour) with height = duration_minutes

### 4.4 Interactions

#### a) Drop-to-Schedule (Inbox → Planner)
**Flow:**
1. User drags task from Inbox ListView
2. Drops onto planner grid cell
3. MainController.onPlannerDragDropped(event)
4. Extract drop coordinates → compute (day column index, hour row index)
5. Map to (LocalDate, LocalTime based on hour)
6. TaskService.scheduleTask(taskId, date, time, defaultDuration=60)
7. Task.dueDate, Task.dueTime, Task.durationMinutes saved
8. AppStateStore.refreshInbox() + refreshPlanner()

#### b) Duration Resize
**Flow:**
1. Task block shows resize handle at bottom edge
2. User drags handle vertically
3. Calculate new duration_minutes from delta Y
4. TaskDAO.update() with new duration_minutes
5. Task block height updates reactively

**Constraints:**
- Minimum duration: 15 minutes
- Maximum duration: 480 minutes (8 hours)

#### c) Task Rendering
- Each scheduled task rendered as a `.planner-task-block` VBox
- Position: column = day offset, row = hour * cellHeight
- Height: (duration_minutes / 60) * cellHeight
- Text: Task title (truncated if needed)

### 4.5 Data Flow
**Read:**
- TaskDAO.findScheduledTasksByDateRange(startDate, endDate)
- Filters by due_date in range AND due_time NOT NULL
- For repeat tasks: RepeatService.generateTaskOccurrences()

**Write:**
- TaskDAO.update() with due_date, due_time, duration_minutes

---

## 5. RIGHT PANE - Board (Kanban)

### 5.1 UI Components
**FXML**: `pane-board.fxml`
**Controller**: `BoardPaneController`

**Components:**
- **Board Header HBox**:
  - Label "📋 Board:"
  - Label (fx:id="boardNameLabel"): Current board name with blue badge
- **Board Actions HBox**:
  - Button "+ Board" (handleNewBoard)
  - Button "Xóa" (handleDeleteBoard, danger style)
  - Button "+ Column" (handleNewColumn)
- **Search TextField** (fx:id="taskSearchField"): Filter tasks
- **ScrollPane** (styleClass="board-scroll"):
  - HBox (fx:id="columnsContainer"): Horizontal scroll for columns

### 5.2 Column Structure
Each column (VBox with `.column-container`):
- **Column Header Label**: Title with `.column-header` style
- **Column Task List**: Vertical VBox with task cards
- **Column Menu**: Context menu for rename/delete

**Column Model:**
```java
public class Column {
    private Integer id;
    private Integer boardId;
    private String title;
    private Integer position;
    private LocalDateTime createdAt;
}
```

### 5.3 Task Card UI
**Component**: Custom TaskCard class or VBox with `.task-card` style

**Collapsed View:**
- Task title
- Due date badge (if scheduled)
- Duration badge (if set)
- Hover effect: lift shadow

**Detail Modal:**
- Full task details
- Edit fields
- Delete button

### 5.4 Drag & Drop

**Within Board:**
- Drag task between columns → TaskService.moveTaskToColumn()
- Drag task within column → TaskService.reorderTasksInColumn()

**Cross-Pane:**
- Drag from Inbox to Board → TaskService.assignTaskToColumn()
- Drag from Planner to Board → Keeps schedule, assigns to column

**Implementation:**
- Uses JavaFX Dragboard with ClipboardContent
- Transfer mode: TransferMode.MOVE
- Ghost image with opacity 0.5

### 5.5 Board Management

**Board Switcher Modal:**
- **Trigger**: Click "Switch" button in bottom nav or board selector
- **FXML**: `board-switcher.fxml`
- **Controller**: `BoardSwitcherController`
- **Components**:
  - Search TextField (autofocus)
  - ListView<Board> with board thumbnails
  - Keyboard navigation (Up/Down/Enter/Esc)
- **Flow**:
  1. Modal opens as Stage with Modality.APPLICATION_MODAL
  2. User filters boards or navigates with keys
  3. On selection: AppStateStore.setSelectedBoardId()
  4. Modal closes
  5. BoardPaneController refreshes via listener

---

## 6. State Management - AppStateStore

### 6.1 Architecture Pattern
**Singleton**: `AppStateStore.getInstance()`

**Purpose:**
- Single source of truth for application state
- Reactive updates via JavaFX properties and ObservableLists
- Decouples controllers from each other

### 6.2 Key Properties

```java
public class AppStateStore {
    // Board & Date Selection
    private ObjectProperty<Integer> selectedBoardId;
    private ObjectProperty<LocalDate> selectedDate;
    private IntegerProperty daysVisible;
    
    // UI State
    private ObjectProperty<CurrentView> currentView;
    private ObjectProperty<LayoutMode> layoutMode;
    
    // Observable Collections
    private ObservableList<Task> inboxTasks;
    private ObservableList<Task> allDayTasks;
    private ObservableList<Task> scheduledTasks;
    private ObservableList<Task> plannerTasks;  // Combined
    private ObservableList<Column> boardColumns;
    
    // Services
    private TaskService taskService;
    private ColumnService columnService;
}
```

### 6.3 Refresh Methods

```java
// Load inbox tasks (column_id IS NULL)
public void refreshInbox() {
    inboxTasks.setAll(taskService.findInboxTasks());
}

// Load planner tasks for date range
public void refreshPlanner() {
    LocalDate start = selectedDate.get();
    LocalDate end = start.plusDays(daysVisible.get());
    List<Task> scheduled = taskService.findScheduledTasksByDateRange(start, end);
    scheduledTasks.setAll(scheduled);
}

// Load board columns and their tasks
public void refreshBoard() {
    if (selectedBoardId.get() != null) {
        boardColumns.setAll(columnService.findByBoardId(selectedBoardId.get()));
    }
}

// Refresh all panes
public void refreshAll() {
    refreshInbox();
    refreshPlanner();
    refreshBoard();
}
```

### 6.4 Property Listeners

Controllers bind to AppStateStore properties:

```java
// MainController
appState.selectedBoardIdProperty().addListener((obs, old, newId) -> {
    appState.refreshBoard();
    updateBoardUI();
});

appState.selectedDateProperty().addListener((obs, old, newDate) -> {
    appState.refreshPlanner();
    rebuildPlannerGrid();
});

appState.layoutModeProperty().addListener((obs, old, newMode) -> {
    applyLayoutBasedOnVisiblePanes();
});
```

### 6.5 Layout Mode Logic

```java
public int computePlannerDaysVisible() {
    if (layoutMode.get() == LayoutMode.THREE_PANE) {
        return 1;  // Compact mode
    } else if (layoutMode.get() == LayoutMode.TWO_PANE) {
        // Check if planner is shown with another pane
        return 1;
    } else {
        // SINGLE mode showing only planner
        return 7;  // Week view
    }
}
```

---

## 7. Controller Responsibilities

### 7.1 MainController
**Package**: `com.taskflow.controller.MainController`
**FXML**: `main.fxml`

**Responsibilities:**
- Load and initialize 3 pane FXMLs (inbox, planner, board)
- Manage SplitPane layout modes (SINGLE/TWO_PANE/THREE_PANE)
- Handle bottom navigation button clicks
- Build planner grid programmatically (Canvas or GridPane)
- Implement drag-and-drop between panes
- Bind UI fields to AppStateStore
- Initialize services and inject into AppStateStore

**Key Methods:**
```java
void initialize();
void loadPanes();
void setupPaneBindings();
void applyLayoutBasedOnVisiblePanes();
void togglePane(CurrentView view);
void updateNavButtonStates();
void buildPlannerGrid();
void onPlannerDragDropped(DragEvent event);
void onBoardColumnDragDropped(DragEvent event);
void createColumnUI(Column column);
void onAddInboxTask();
```

**Services Used:**
- TaskService
- BoardService
- ColumnService
- RepeatService

### 7.2 BoardPaneController
**Package**: `com.taskflow.controller.BoardPaneController`
**FXML**: `pane-board.fxml`

**Responsibilities:**
- Handle board-specific UI events (new board, delete board, new column)
- Update board name label when selected board changes
- Implement task search/filter
- Context menu for columns

**Key Methods:**
```java
void initialize();
void handleNewBoard();
void handleDeleteBoard();
void handleNewColumn();
void filterTasks(String searchText);
```

**Binds To:**
- AppStateStore.selectedBoardIdProperty()
- AppStateStore.boardColumns (via ListView binding)
