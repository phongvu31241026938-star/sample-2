package com.taskflow;

import com.taskflow.service.AuthService;
import com.taskflow.service.BoardService;
import com.taskflow.service.ChecklistService;
import com.taskflow.service.ColumnService;
import com.taskflow.service.RepeatService;
import com.taskflow.service.TaskService;

/**
 * Application context for dependency injection without frameworks.
 * Singleton pattern - all services are created once and reused.
 */
public class AppContext {
    private static AppContext instance;

    private final AuthService authService;
    private final BoardService boardService;
    private final ColumnService columnService;
    private final TaskService taskService;
    private final RepeatService repeatService;
    private final ChecklistService checklistService;

    private AppContext() {
        // Create all services once
        this.authService = new AuthService();
        this.boardService = new BoardService();
        this.columnService = new ColumnService();
        this.taskService = new TaskService();
        this.repeatService = new RepeatService();
        this.checklistService = new ChecklistService();
    }

    public static synchronized AppContext getInstance() {
        if (instance == null) {
            instance = new AppContext();
        }
        return instance;
    }

    public AuthService getAuthService() {
        return authService;
    }

    public BoardService getBoardService() {
        return boardService;
    }

    public ColumnService getColumnService() {
        return columnService;
    }

    public TaskService getTaskService() {
        return taskService;
    }
    
    public RepeatService getRepeatService() {
        return repeatService;
    }
    
    public ChecklistService getChecklistService() {
        return checklistService;
    }
}
