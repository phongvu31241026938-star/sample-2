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

### Planner - Temporal Grid View
- **Grid Layout**: 
  - Trục ngang = days (responsive: 7 days desktop, 3 days tablet, 1 day mobile)
  - Trục dọc = hours (60-minute rows)
- **Current Time Indicator**: Red line hiển thị thời gian hiện tại
- **Drop-to-Schedule**: Thả task vào grid → tự động tính (day, hour)
- **Duration Resize**: Kéo handle dưới task card → điều chỉnh duration_minutes
- **Overlap Handling**: Side-by-side hoặc z-index (MVP simple algorithm)

### Board - Kanban
- **Columns**: Horizontal scroll cho nhiều cột
- **Rich Card UI**: Colored labels, checklist progress (MVP structure)
- **Board Switcher**: Overlay modal với search, thumbnails, keyboard navigation (Esc/Up/Down/Enter)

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
- **Tìm kiếm**: Tìm kiếm task theo tiêu đề
- **AppStateStore**: State management với JavaFX properties + observable lists
- **Auto-save**: Mọi thao tác đều lưu ngay vào database

## Tech Stack

- **Java 21**: Platform chính
- **JavaFX 21** (OpenJFX): UI framework
- **Maven**: Build tool và dependency management
- **FXML + CSS**: UI design và styling
- **SQLite JDBC**: Embedded database

## Kiến trúc

```
MVC + Service + DAO Pattern
├── Model: User, Board, Column, Task, RepeatType, RepeatUnit
├── DAO: DatabaseConnection, UserDAO, BoardDAO, ColumnDAO, TaskDAO
├── Service: AuthService, BoardService, ColumnService, TaskService
├── Controller: LoginController, MainController
└── View: FXML files + CSS
```

## Cấu trúc dự án

```
TASKFLOW/
├── src/
│   └── main/
│       ├── java/com/taskflow/
│       │   ├── App.java                    # Entry point
│       │   ├── controller/
│       │   │   ├── LoginController.java    # Login logic
│       │   │   └── MainController.java     # Main window + board management
│       │   ├── dao/
│       │   │   ├── DatabaseConnection.java # SQLite connection
│       │   │   ├── UserDAO.java
│       │   │   ├── BoardDAO.java
│       │   │   ├── ColumnDAO.java
│       │   │   └── TaskDAO.java
│       │   ├── model/
│       │   │   ├── User.java
│       │   │   ├── Board.java
│       │   │   ├── Column.java
│       │   │   ├── Task.java
│       │   │   ├── RepeatType.java         # Enum: NONE, DAILY, WEEKLY, MONTHLY, CUSTOM
│       │   │   └── RepeatUnit.java         # Enum: DAY, WEEK
│       │   ├── service/
│       │   │   ├── AuthService.java
│       │   │   ├── BoardService.java
│       │   │   ├── ColumnService.java
│       │   │   └── TaskService.java
│       │   └── ui/
│       │       └── TaskCard.java           # Custom task card with drag support
│       └── resources/
│           ├── schema.sql                  # Database schema
│           ├── fxml/
│           │   ├── login.fxml              # Login view
│           │   └── main.fxml               # Main board view
│           └── css/
│               └── style.css               # Application styles
├── pom.xml                                 # Maven configuration
└── README.md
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
- `due_date`: TEXT (ISO 8601: YYYY-MM-DD HH:MM:SS, schedule start time)
- `duration_minutes`: INTEGER (task duration for time blocking, nullable)
- `repeat_type`: TEXT (NONE, DAILY, WEEKLY, MONTHLY, CUSTOM)
- `repeat_interval`: INTEGER (for CUSTOM)
- `repeat_unit`: TEXT (DAY, WEEK - for CUSTOM)
- `created_at`: TIMESTAMP
- `updated_at`: TIMESTAMP

## Yêu cầu

- **JDK 21** hoặc cao hơn
- **Maven 3.8+**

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

**Cách 1: Dùng Maven**
```bash
mvn javafx:run
```

**DEV: Reset database (xóa DB cũ và tạo lại với schema mới)**
```bash
mvn javafx:run "-Djavafx.args=--reset-db"
```

**Cách 2: Chạy từ JAR**
```bash
java --module-path %PATH_TO_FX% --add-modules javafx.controls,javafx.fxml -jar target/taskflow-1.0.0.jar
```

> **Lưu ý**: Thay `%PATH_TO_FX%` bằng đường dẫn tới thư mục JavaFX SDK lib nếu cần.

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

### Lỗi "Module javafx.controls not found"
- Đảm bảo JavaFX đã được cài đặt
- Dùng `mvn javafx:run` thay vì `java -jar`

### Database không khởi tạo
- Kiểm tra file `schema.sql` trong `src/main/resources/`
- Xóa file `taskflow.db` và chạy lại

### UI không hiển thị đúng
- Kiểm tra file CSS trong `src/main/resources/css/style.css`
- Xóa target/ và rebuild: `mvn clean package`

## License

MIT License - Free to use and modify

## Author

Senior Java Developer

---

**Happy Task Managing! 🚀**
