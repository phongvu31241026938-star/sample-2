package com.taskflow;

import com.taskflow.controller.LoginController;
import com.taskflow.controller.MainController;
import com.taskflow.dao.DatabaseConnection;
import com.taskflow.db.DatabaseInitializer;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.util.Callback;

public class App extends Application {
    private static Stage primaryStage;

    @Override
    public void start(Stage primaryStage) throws Exception {
        App.primaryStage = primaryStage;
        
        // Log database path for DEV convenience
        System.out.println("[INFO] SQLite DB path: " + DatabaseConnection.getDatabasePath());
        
        // Check for --reset-db flag (DEV ONLY)
        Parameters params = getParameters();
        if (params.getRaw().contains("--reset-db")) {
            System.out.println("[DEV] --reset-db flag detected. Resetting database...");
            DatabaseConnection.resetDatabase();
        }
        
        // Initialize database schema on first run
        DatabaseInitializer.init();
        
        // Show login view with dependency injection
        showLoginView();
    }

    public static void showLoginView() throws Exception {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("/fxml/login.fxml"));
        
        // Controller factory for dependency injection
        loader.setControllerFactory(new Callback<Class<?>, Object>() {
            @Override
            public Object call(Class<?> controllerClass) {
                if (controllerClass == LoginController.class) {
                    LoginController controller = new LoginController();
                    controller.setAuthService(AppContext.getInstance().getAuthService());
                    return controller;
                }
                try {
                    return controllerClass.getDeclaredConstructor().newInstance();
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        });
        
        Parent root = loader.load();
        
        Scene scene = new Scene(root, 400, 350);
        
        // Load Trello-style dark theme CSS
        try {
            scene.getStylesheets().add(App.class.getResource("/css/dark-theme.css").toExternalForm());
        } catch (Exception e) {
            // CSS not critical, continue without it
        }
        
        primaryStage.setTitle("TaskFlow - Login");
        primaryStage.setScene(scene);
        primaryStage.setResizable(false);
        primaryStage.show();
    }

    public static void showMainView(com.taskflow.model.User user) throws Exception {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("/fxml/main.fxml"));
        
        // Controller factory for dependency injection
        loader.setControllerFactory(new Callback<Class<?>, Object>() {
            @Override
            public Object call(Class<?> controllerClass) {
                if (controllerClass == MainController.class) {
                    MainController controller = new MainController();
                    AppContext ctx = AppContext.getInstance();
                    controller.setBoardService(ctx.getBoardService());
                    controller.setColumnService(ctx.getColumnService());
                    controller.setTaskService(ctx.getTaskService());
                    controller.setRepeatService(ctx.getRepeatService());
                    controller.setChecklistService(ctx.getChecklistService());
                    // DO NOT call setUser here - @FXML fields not injected yet
                    return controller;
                }
                try {
                    return controllerClass.getDeclaredConstructor().newInstance();
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        });
        
        Parent root = loader.load();
        
        // Initialize main controller AFTER loading (when @FXML fields are injected)
        MainController controller = loader.getController();
        controller.setUser(user);  // Safe to call now
        controller.loadBoards();
        
        Scene scene = new Scene(root, 1200, 700);
        
        // Load Trello-style dark theme CSS
        try {
            scene.getStylesheets().add(App.class.getResource("/css/dark-theme.css").toExternalForm());
        } catch (Exception e) {
            // CSS not critical, continue without it
        }
        
        primaryStage.setTitle("TaskFlow - Quản lý công việc");
        primaryStage.setScene(scene);
        primaryStage.setResizable(true);
        primaryStage.setMaximized(true);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
