package com.taskflow.ui;

import com.taskflow.model.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.input.*;
import javafx.scene.layout.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

public class TaskCard extends VBox {
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DATE_ONLY_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final Task task;

    public TaskCard(Task task, Consumer<Task> onEdit, Consumer<Task> onDelete) {
        this.task = task;
        
        getStyleClass().add("task-card");
        setPadding(new Insets(10));
        setSpacing(5);

        // Title
        Label titleLabel = new Label(task.getTitle());
        titleLabel.getStyleClass().add("task-title");
        titleLabel.setWrapText(true);
        titleLabel.setMaxWidth(Double.MAX_VALUE);

        // Description
        if (task.getDescription() != null && !task.getDescription().isEmpty()) {
            Label descLabel = new Label(task.getDescription());
            descLabel.getStyleClass().add("task-description");
            descLabel.setWrapText(true);
            descLabel.setMaxWidth(Double.MAX_VALUE);
            getChildren().add(descLabel);
        }

        // Due date
        if (task.getDueDate() != null) {
            String dateText;
            if (task.getDueTime() != null) {
                // Has both date and time - format as LocalDateTime
                LocalDateTime dateTime = LocalDateTime.of(task.getDueDate(), task.getDueTime());
                dateText = "📅 " + dateTime.format(DATE_TIME_FORMATTER);
            } else {
                // Date only - format as LocalDate
                dateText = "📅 " + task.getDueDate().format(DATE_ONLY_FORMATTER);
            }
            Label dueDateLabel = new Label(dateText);
            dueDateLabel.getStyleClass().add("task-due-date");
            getChildren().add(dueDateLabel);
        }

        // Repeat info
        if (task.getRepeatType() != null && task.getRepeatType() != com.taskflow.model.RepeatType.NONE) {
            String repeatText = "🔁 " + getRepeatText(task);
            Label repeatLabel = new Label(repeatText);
            repeatLabel.getStyleClass().add("task-repeat");
            getChildren().add(repeatLabel);
        }

        // Buttons
        HBox buttonBox = new HBox(5);
        buttonBox.setAlignment(Pos.CENTER_RIGHT);
        
        Label editBtn = new Label("✏️");
        editBtn.getStyleClass().add("task-action-btn");
        editBtn.setOnMouseClicked(e -> onEdit.accept(task));
        
        Label deleteBtn = new Label("🗑️");
        deleteBtn.getStyleClass().add("task-action-btn");
        deleteBtn.setOnMouseClicked(e -> onDelete.accept(task));
        
        buttonBox.getChildren().addAll(editBtn, deleteBtn);

        getChildren().addAll(titleLabel, buttonBox);

        // Enable drag
        setOnDragDetected(event -> {
            Dragboard db = startDragAndDrop(TransferMode.MOVE);
            ClipboardContent content = new ClipboardContent();
            content.putString(task.getId().toString());
            db.setContent(content);
            event.consume();
        });
    }

    private String getRepeatText(Task task) {
        return switch (task.getRepeatType()) {
            case DAILY -> "Hàng ngày";
            case WEEKLY -> "Hàng tuần";
            case MONTHLY -> "Hàng tháng";
            case CUSTOM -> "Mỗi " + task.getRepeatInterval() + " " + 
                          (task.getRepeatUnit() == com.taskflow.model.RepeatUnit.DAY ? "ngày" : "tuần");
            default -> "";
        };
    }
}
