-- TaskFlow SQLite Database Schema
-- Single-user offline task management application

-- Users table (single user support)
CREATE TABLE IF NOT EXISTS users (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    username TEXT NOT NULL UNIQUE,
    password TEXT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Boards table
CREATE TABLE IF NOT EXISTS boards (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL,
    name TEXT NOT NULL,
    position INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Columns table
CREATE TABLE IF NOT EXISTS columns (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    board_id INTEGER NOT NULL,
    name TEXT NOT NULL,
    position INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (board_id) REFERENCES boards(id) ON DELETE CASCADE
);

-- Tasks table
CREATE TABLE IF NOT EXISTS tasks (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    column_id INTEGER,
    title TEXT NOT NULL,
    description TEXT,
    position INTEGER NOT NULL DEFAULT 0,
    due_date TEXT,  -- ISO 8601 format: YYYY-MM-DD
    due_time TEXT,  -- HH:MM format
    duration_minutes INTEGER,  -- For time blocking in planner
    repeat_type TEXT NOT NULL DEFAULT 'NONE',  -- NONE, DAILY, WEEKLY, MONTHLY, CUSTOM
    repeat_interval INTEGER DEFAULT 1,  -- For CUSTOM: N days/weeks
    repeat_unit TEXT DEFAULT 'DAY',  -- DAY, WEEK (for CUSTOM repeat)
    is_completed INTEGER NOT NULL DEFAULT 0,  -- 0 = not completed, 1 = completed
    completed_at TEXT,  -- ISO 8601 timestamp when marked complete
    archived_at TEXT,  -- ISO 8601 timestamp when archived (NULL = active)
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (column_id) REFERENCES columns(id) ON DELETE CASCADE
);

-- Indexes for better performance
CREATE INDEX IF NOT EXISTS idx_boards_user_id ON boards(user_id);
CREATE INDEX IF NOT EXISTS idx_columns_board_id ON columns(board_id);
CREATE INDEX IF NOT EXISTS idx_tasks_column_id ON tasks(column_id);
CREATE INDEX IF NOT EXISTS idx_tasks_title ON tasks(title);

-- Insert default user (username: admin, password: admin)
INSERT INTO users (username, password) 
VALUES ('admin', 'admin')
ON CONFLICT(username) DO NOTHING;
