# TASKFLOW

**Multi-Pane Workspace for Personal Task Management**

Ứng dụng quản lý công việc cá nhân (Task Management) offline với JavaFX. Thiết kế 3-pane workspace với resizable splitters cho quy trình làm việc hiệu quả: **Ghi việc → Lên lịch → Theo dõi**.

## Tính năng

### Multi-Pane Workspace
- **3 Horizontal Panes** với SplitPane có thể resize:
  - **LEFT - Inbox (Quick Capture)**: Nhập nhanh task, min 250px max 450px
  - **CENTER - Planner (Temporal Grid)**: Lịch dạng lưới (days × hours), min 400px
  - **RIGHT - Board (Kanban)**: Bảng kanban với horizontal scroll, min 300px
- **Responsive Layout**: Thu nhỏ pane → hiện label dọc, mở rộng → hiện nội dung
- **Cross-Pane Drag & Drop**: Kéo task giữa Inbox → Planner → Board

### Inbox - Quick Capture
- **Enter-to-add**: Gõ task và nhấn Enter (không cần modal)
- **Task List**: Hiển thị title + timestamp (nếu scheduled)
- **Drag Support**: Ghost image + source opacity 0.5
- **Enhanced Context Menu** (Right-Click):
  - ✏️ **Chỉnh sửa chi tiết**: Mở dialog chỉnh sửa đầy đủ (title, description, repeat, checklist...)
  - ⏰ **Chỉnh sửa thời gian**: Quick edit cho due date/time
  - 📋 **Sao chép task**: Tạo bản sao nhanh chóng
  - ✅ **Đánh dấu hoàn thành/chưa hoàn thành**: Toggle completion status
  - 🗑️ **Xóa task**: Xóa với xác nhận

### Planner - Temporal Grid View
- **Grid Layout**: 
  - Trục ngang = days (responsive: 7 days desktop, 3 days tablet, 1 day mobile)
  - Trục dọc = hours (60-minute rows) với 30-minute grid lines (dashed)
- **Current Time Indicator**: Red line hiển thị thời gian hiện tại
- **Drop-to-Schedule**: Thả task vào grid → tự động tính (day, hour, minute)
- **Drag Within Planner**: Kéo task blocks để thay đổi thời gian/ngày
- **Duration Resize**: Kéo handle dưới task card → điều chỉnh duration_minutes
- **Click to Edit**: Single-click vào task block để mở dialog chỉnh sửa
- **Hover Effect**: Border highlight khi hover vào task blocks
- **Detailed Time Support**: Hỗ trợ minute-level precision (ví dụ: 6:25, không chỉ 6:00)
- **Overlap Handling**: Side-by-side hoặc z-index (MVP simple algorithm)

### Board - Kanban
- **Columns**: Horizontal scroll cho nhiều cột
- **Rich Card UI**: Colored labels, checklist progress (MVP structure)
- **Board Switcher**: Overlay modal với search, thumbnails, keyboard navigation (Esc/Up/Down/Enter)
- **Search/Filter**: Tìm kiếm tasks theo tiêu đề trong board hiện tại
- **Context Menu** (Right-Click trên task card):
  - ✏️ **Chỉnh sửa**: Mở dialog chỉnh sửa task
  - 🗑️ **Xóa**: Xóa task với confirmation

### Core Features
- **Đăng nhập local**: Hỗ trợ 1 user (tài khoản mặc định: `admin/admin`)
- **Quản lý Board/Column/Task**: Tạo, sửa, xóa với xác nhận khi xóa
- **Duration Support**: Task duration (duration_minutes) cho time blocking
- **Due Date & Time**: Thiết lập ngày giờ hết hạn (schedule start time)
- **Repeat Tasks**: 
  - NONE (không lặp)
  - DAILY (hàng ngày)
  - WEEKLY (hàng tuần)
  - MONTHLY (hàng tháng)
  - CUSTOM (tùy chỉnh N ngày/tuần)
- **Checklist Items**: Task checklist với completion tracking
  - **Table-Style UI**: Giao diện dạng bảng sạch sẽ, chuyên nghiệp với borders và hover effects
  - **Interactive Checkboxes**: Click để đánh dấu hoàn thành (completed items hiển thị mờ)
  - **Add/Delete Items**: Thêm mục mới với Enter hoặc nút "+ Thêm", xóa với nút × (hover red)
  - **ScrollPane Support**: Tự động scroll khi có nhiều items
  - **Real-time Progress**: Tự động cập nhật completion percentage
- **Tìm kiếm**: Tìm kiếm task theo tiêu đề
- **AppStateStore**: Centralized state management với JavaFX properties + observable lists
- **Auto-save**: Mọi thao tác đều lưu ngay vào database
- **Trello-Inspired Dark Theme**: Professional UI với:
  - Dark cards (#22272E) với rounded corners
  - Blue accent color (#0969DA)
  - Subtle shadows và hover effects
  - Responsive DatePicker với dark theme
  - Polished navigation buttons và input groups

## UI/UX Design

### Design System
- **Color Palette**:
  - Background: `#0D1117` (main), `#161B22` (elevated-1), `#1C2128` (elevated-2)
  - Text: `#E6EDF3` (primary), `#8D96A0` (muted)
  - Primary: `#0969DA` (blue accent), `#1F6FEB` (hover), `#0550AE` (pressed)
  - Borders: `rgba(255, 255, 255, 0.12)` (subtle)
  
- **Typography**:
  - Font Family: "Segoe UI", "Roboto", sans-serif
  - Font Sizes: 11px-18px with clear hierarchy
  - Font Weights: 500 (medium), 600 (semibold), 700 (bold)

- **Spacing & Layout**:
  - Border Radius: 8px-22px (rounded corners)
  - Padding: 6px-18px (consistent spacing)
  - Shadows: Gaussian dropshadow với opacity 0.15-0.5

### Pane-Specific Gradients
- **Inbox Pane**: Deep navy blue gradient (`#0A1929` → `#1A2B3D`)
- **Planner Pane**: Neutral charcoal gradient (`#161B22` → `#1F2933`)
- **Board Pane**: Blue gradient (`#0C1A2E` → `#1A3352`) - primary distinction

### Interactive Elements
- **Buttons**: Pill-style với hover lift effect
- **Cards**: Rounded corners (10px) với dropshadow
- **Inputs**: Focus state với blue glow
- **Navigation**: Active state với blue background
- **Hover States**: Smooth transitions với scale và opacity

## Tech Stack

- **Java 25**: Platform chính
- **JavaFX 21** (OpenJFX): UI framework với FXML + CSS
- **Maven 3.8+**: Build tool và dependency management
- **SQLite JDBC 3.45.0.0**: Embedded database
- **Trello-Inspired Dark Theme**: Professional UI với rounded corners và blue accent

## Kiến trúc

```
MVC + Service + DAO + State Management Pattern
├── Model: User, Board, Column, Task, RepeatType, RepeatUnit, ChecklistItem
├── DAO: DatabaseConnection, UserDAO, BoardDAO, ColumnDAO, TaskDAO, ChecklistItemDAO
├── Service: AuthService, BoardService, ColumnService, TaskService, RepeatService, ChecklistService
├── Controller: LoginController, MainController, BoardPaneController, PlannerPaneController, InboxPaneController, BoardSwitcherController
├── State: AppStateStore (Centralized state with JavaFX properties + observable lists)
└── View: FXML files (login, main, pane-inbox, pane-planner, pane-board, board-switcher) + CSS (dark-theme)
```

## Cấu trúc dự án

```
TASKFLOW/
├── src/
│   └── main/
│       ├── java/com/taskflow/
│       │   ├── App.java                          # Entry point
│       │   ├── AppContext.java                   # Dependency injection container
│       │   ├── controller/
│       │   │   ├── LoginController.java          # Login logic
│       │   │   ├── MainController.java           # Main window + 3-pane workspace
│       │   │   ├── BoardPaneController.java      # Board pane logic
│       │   │   ├── PlannerPaneController.java    # Planner pane logic
│       │   │   ├── InboxPaneController.java      # Inbox pane logic
│       │   │   └── BoardSwitcherController.java  # Board switcher modal
│       │   ├── dao/
│       │   │   ├── DatabaseConnection.java       # SQLite connection
│       │   │   ├── UserDAO.java
│       │   │   ├── BoardDAO.java
│       │   │   ├── ColumnDAO.java
│       │   │   ├── TaskDAO.java
│       │   │   └── ChecklistItemDAO.java
│       │   ├── db/
│       │   │   ├── DatabaseInitializer.java      # Schema initialization
│       │   │   └── DBConnection.java
│       │   ├── model/
│       │   │   ├── User.java
│       │   │   ├── Board.java
│       │   │   ├── Column.java
│       │   │   ├── Task.java
│       │   │   ├── ChecklistItem.java
│       │   │   ├── RepeatType.java               # Enum: NONE, DAILY, WEEKLY, MONTHLY, CUSTOM
│       │   │   └── RepeatUnit.java               # Enum: DAY, WEEK
│       │   ├── service/
│       │   │   ├── AuthService.java
│       │   │   ├── BoardService.java
│       │   │   ├── ColumnService.java
│       │   │   ├── TaskService.java
│       │   │   ├── RepeatService.java            # Repeat task logic
│       │   │   └── ChecklistService.java         # Checklist management
│       │   ├── state/
│       │   │   └── AppStateStore.java            # Centralized state management
│       │   ├── ui/
│       │   │   └── TaskCard.java                 # Custom task card with drag support
│       │   └── util/
│       │       └── PasswordHasher.java           # Password hashing utility
│       └── resources/
│           ├── schema.sql                        # Database schema (deprecated)
│           ├── db/
│           │   ├── schema.sql                    # Main database schema
│           │   ├── migration_add_repeat_fields.sql
│           │   └── migration_add_checklist.sql
│           ├── fxml/
│           │   ├── login.fxml                    # Login view
│           │   ├── main.fxml                     # Main workspace view
│           │   ├── pane-inbox.fxml               # Inbox pane
│           │   ├── pane-planner.fxml             # Planner pane
│           │   ├── pane-board.fxml               # Board pane
│           │   └── board-switcher.fxml           # Board switcher modal
│           └── css/
│               ├── dark-theme.css                # Trello-inspired dark theme
│               └── style.css                     # Legacy styles (deprecated)
├── pom.xml                                       # Maven configuration
├── README.md
└── Architecture.md                               # Detailed architecture documentation
```

## Database Schema

### Users
- `id`: INTEGER PRIMARY KEY
- `username`: TEXT UNIQUE
- `password`: TEXT
- `created_at`: TIMESTAMP

### Boards
- `id`: INTEGER PRIMARY KEY
- `user_id`: INTEGER (FK → users)
- `name`: TEXT
- `position`: INTEGER
- `created_at`: TIMESTAMP

### Columns
- `id`: INTEGER PRIMARY KEY
- `board_id`: INTEGER (FK → boards)
- `name`: TEXT
- `position`: INTEGER
- `created_at`: TIMESTAMP

### Tasks
- `id`: INTEGER PRIMARY KEY
- `column_id`: INTEGER (FK → columns, NULL for inbox tasks)
- `title`: TEXT
- `description`: TEXT
- `position`: INTEGER
- `due_date`: TEXT (ISO 8601: YYYY-MM-DD, scheduled date)
- `due_time`: TEXT (HH:MM:SS, scheduled start time)
- `duration_minutes`: INTEGER (task duration for time blocking, nullable)
- `completed`: INTEGER (0 or 1, completion status)
- `repeat_type`: TEXT (NONE, DAILY, WEEKLY, MONTHLY, CUSTOM)
- `repeat_interval`: INTEGER (for CUSTOM)
- `repeat_unit`: TEXT (DAY, WEEK - for CUSTOM)
- `repeat_days_of_week`: TEXT (comma-separated: 0-6 for Sun-Sat)
- `created_at`: TIMESTAMP
- `updated_at`: TIMESTAMP

### Checklist Items
- `id`: INTEGER PRIMARY KEY
- `task_id`: INTEGER (FK → tasks)
- `title`: TEXT
- `completed`: INTEGER (0 or 1)
- `position`: INTEGER
- `created_at`: TIMESTAMP

## Yêu cầu

- **JDK 25** (hoặc JDK 21+)
- **Maven 3.8+**
- **JavaFX 21** (tự động tải qua Maven dependencies)

## Cài đặt và chạy

### 1. Clone repository

```bash
git clone <repository-url>
cd TASKFLOW
```

### 2. Build project

```bash
mvn clean package
```

### 3. Chạy ứng dụng

**Cách 1: Dùng Maven (RECOMMENDED)**
```bash
mvn exec:java
```

**DEV: Reset database (xóa DB cũ và tạo lại với schema mới)**
```bash
mvn exec:java -Dexec.args="--reset-db"
```

**Cách 2: Build và chạy từ JAR**
```bash
mvn clean package
java -jar target/taskflow-1.0.0.jar
```

> **Lưu ý**: JavaFX dependencies đã được bundle trong shaded JAR, không cần thêm module-path.

**Cách 3: Dùng IDE (IntelliJ IDEA / Eclipse)**
- Import project as Maven project
- Chạy `com.taskflow.App` class
- **DEV**: Thêm program argument `--reset-db` để reset database

## Sử dụng

### Đăng nhập
- Tài khoản mặc định: `admin` / `admin`

### Quản lý Boards
- Click **+ Board** để tạo board mới
- Chọn board từ dropdown
- Click **- Board** để xóa board (có xác nhận)

### Quản lý Columns
- Click **+ Column** để tạo column mới trong board hiện tại
- Click **×** trên column để xóa (có xác nhận)

### Quản lý Tasks
- Click **+ Thêm Task** trong column
- Nhập:
  - **Tiêu đề** (bắt buộc)
  - **Mô tả** (optional)
  - **Ngày hết hạn** (optional)
  - **Giờ** (HH:mm format, optional)
  - **Lặp lại**: NONE, DAILY, WEEKLY, MONTHLY, hoặc CUSTOM
    - Nếu CUSTOM: nhập số và chọn DAY/WEEK
- Click ✏️ để sửa task
- Click 🗑️ để xóa task (có xác nhận)

### Drag & Drop
- Kéo task từ column này sang column khác
- Vị trí và column ID được cập nhật tự động vào database

### Tìm kiếm
- Nhập từ khóa vào ô tìm kiếm
- Click 🔍 để tìm kiếm theo tiêu đề task

## Database

File database: `taskflow.db` (tự động tạo tại thư mục gốc khi chạy lần đầu)

## Giới hạn

- **Single-user**: Chỉ hỗ trợ 1 user
- **Offline only**: Không có tính năng cloud/sync
- **No notifications**: Không có thông báo
- **No collaboration**: Không hỗ trợ làm việc nhóm

## Troubleshooting

### Lỗi "Error: JavaFX runtime components are missing"
- **Giải pháp**: Dùng `mvn exec:java` thay vì `java -jar` hoặc `mvn javafx:run`
- Maven exec plugin đã được cấu hình để tự động load JavaFX dependencies

### Lỗi "Could not find or load main class com.taskflow.App"
- **Giải pháp**: Build lại project
```bash
mvn clean compile
mvn exec:java
```

### Database không khởi tạo
- Kiểm tra file `schema.sql` trong `src/main/resources/db/`
- Xóa file `taskflow.db` và chạy lại với `--reset-db`:
```bash
mvn exec:java -Dexec.args="--reset-db"
```

### UI không hiển thị đúng / CSS không load
- Kiểm tra file CSS trong `src/main/resources/css/dark-theme.css`
- Xóa target/ và rebuild:
```bash
mvn clean package
mvn exec:java
```

### Warnings về "Restricted method" hoặc "Unsafe"
- Đây là warnings từ Maven/JavaFX, không ảnh hưởng đến chức năng
- Ứng dụng vẫn chạy bình thường

### Database bị corrupt
- Backup file `taskflow.db` (nếu cần)
- Reset database:
```bash
mvn exec:java -Dexec.args="--reset-db"
```

## License

MIT License - Free to use and modify

## Changelog

### Version 1.0.0 (December 2025)
- ✅ Multi-pane workspace với 3 layouts (SINGLE/TWO_PANE/THREE_PANE)
- ✅ Inbox quick capture với drag & drop
- ✅ Planner temporal grid với 1-day/7-day adaptive modes
- ✅ Board Kanban với columns và task management
- ✅ AppStateStore centralized state management
- ✅ Repeat tasks với days-of-week support
- ✅ Checklist items trong tasks
- ✅ Trello-inspired dark theme với UI polish
- ✅ Database migrations support
- ✅ Password hashing với BCrypt

## Author

TaskFlow Development Team

---

**Happy Task Managing! 🚀**
