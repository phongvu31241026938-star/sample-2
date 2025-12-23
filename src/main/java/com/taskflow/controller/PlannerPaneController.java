package com.taskflow.controller;

import com.taskflow.state.AppStateStore;
import javafx.fxml.FXML;
import javafx.scene.control.DatePicker;
import javafx.scene.layout.StackPane;

import java.time.LocalDate;

/**
 * Controller for pane-planner.fxml
 */
public class PlannerPaneController {
    
    @FXML private DatePicker plannerDatePicker;
    @FXML private StackPane plannerGridContainer;
    
    private AppStateStore appState;
    private MainController mainController;
    
    public void setAppState(AppStateStore appState) {
        this.appState = appState;
    }
    
    public void setMainController(MainController mainController) {
        this.mainController = mainController;
    }
    
    public DatePicker getPlannerDatePicker() {
        return plannerDatePicker;
    }
    
    public StackPane getPlannerGridContainer() {
        return plannerGridContainer;
    }
    
    @FXML
    private void onPlannerToday() {
        plannerDatePicker.setValue(LocalDate.now());
    }
    
    @FXML
    private void onPlannerPrevious() {
        LocalDate current = plannerDatePicker.getValue();
        if (current == null) current = LocalDate.now();
        
        int daysToShow = appState.computePlannerDaysVisible();
        
        if (daysToShow == 7) {
            plannerDatePicker.setValue(current.minusWeeks(1));
        } else {
            plannerDatePicker.setValue(current.minusDays(1));
        }
    }
    
    @FXML
    private void onPlannerNext() {
        LocalDate current = plannerDatePicker.getValue();
        if (current == null) current = LocalDate.now();
        
        int daysToShow = appState.computePlannerDaysVisible();
        
        if (daysToShow == 7) {
            plannerDatePicker.setValue(current.plusWeeks(1));
        } else {
            plannerDatePicker.setValue(current.plusDays(1));
        }
    }
}
