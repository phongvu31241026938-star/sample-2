package com.taskflow.service;

import com.taskflow.model.RepeatType;
import com.taskflow.model.RepeatUnit;
import com.taskflow.model.Task;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Service for managing repeating tasks.
 * Handles creation of recurring task instances based on repeat rules.
 */
public class RepeatService {

    public RepeatService() {
    }

    /**
     * Generate all occurrences of a repeating task within a date range.
     * This creates virtual task instances for display in the planner.
     * 
     * @param originalTask The original task with repeat settings
     * @param startDate Start of the date range
     * @param endDate End of the date range
     * @return List of task instances for each occurrence
     */
    public List<Task> generateTaskOccurrences(Task originalTask, LocalDate startDate, LocalDate endDate) {
        List<Task> occurrences = new ArrayList<>();
        
        try {
            System.out.println("[RepeatService] Generating occurrences for task: " + originalTask.getTitle() + 
                             " (type=" + originalTask.getRepeatType() + 
                             ", interval=" + originalTask.getRepeatInterval() +
                             ", unit=" + originalTask.getRepeatUnit() +
                             ", daysOfWeek=" + originalTask.getRepeatDaysOfWeek() +
                             ", start=" + startDate + ", end=" + endDate + ")");
            
            if (originalTask.getRepeatType() == null || originalTask.getRepeatType() == RepeatType.NONE) {
                // No repeat - just add the original task if it's in range
                if (originalTask.getDueDate() != null && 
                    !originalTask.getDueDate().isBefore(startDate) && 
                    !originalTask.getDueDate().isAfter(endDate)) {
                    occurrences.add(originalTask);
                }
                return occurrences;
            }
            
            LocalDate taskDate = originalTask.getDueDate();
            if (taskDate == null) {
                System.out.println("[RepeatService] Task has no due date, skipping");
                return occurrences; // Can't repeat without a start date
            }
            
            // Respect repeat end date
            LocalDate effectiveEndDate = endDate;
            if (originalTask.getRepeatEndDate() != null && originalTask.getRepeatEndDate().isBefore(endDate)) {
                effectiveEndDate = originalTask.getRepeatEndDate();
                System.out.println("[RepeatService] Using repeat end date: " + effectiveEndDate);
            }
            
            // Start from the task's due date or the range start, whichever is later
            LocalDate currentDate = taskDate.isBefore(startDate) ? startDate : taskDate;
            
            // Adjust currentDate to the first valid occurrence
            if (taskDate.isBefore(currentDate)) {
                currentDate = getNextOccurrence(taskDate, currentDate, originalTask.getRepeatType(), 
                                               originalTask.getRepeatInterval(), originalTask.getRepeatUnit(),
                                               originalTask.getRepeatDaysOfWeek());
                System.out.println("[RepeatService] Adjusted start date to: " + currentDate);
            }
            
            int iterations = 0;
            // Generate occurrences
            while (!currentDate.isAfter(effectiveEndDate)) {
                iterations++;
                if (iterations > 100) {
                    System.err.println("[RepeatService] WARNING: Exceeded 100 iterations, breaking to prevent infinite loop");
                    System.err.println("  Task: " + originalTask.getTitle());
                    System.err.println("  RepeatType: " + originalTask.getRepeatType());
                    System.err.println("  Interval: " + originalTask.getRepeatInterval());
                    System.err.println("  Unit: " + originalTask.getRepeatUnit());
                    System.err.println("  DaysOfWeek: " + originalTask.getRepeatDaysOfWeek());
                    System.err.println("  CurrentDate: " + currentDate);
                    System.err.println("  EffectiveEndDate: " + effectiveEndDate);
                    break;
                }
                
                LocalDate previousDate = currentDate;
                
                // Check if this date matches the repeat days of week filter (if specified)
                if (shouldIncludeDate(currentDate, originalTask.getRepeatDaysOfWeek())) {
                    Task occurrence = cloneTaskForDate(originalTask, currentDate);
                    occurrences.add(occurrence);
                }
                
                currentDate = getNextOccurrence(currentDate, originalTask.getRepeatType(), 
                                               originalTask.getRepeatInterval(), originalTask.getRepeatUnit(),
                                               originalTask.getRepeatDaysOfWeek());
                
                // Safety check: ensure date is advancing
                if (!currentDate.isAfter(previousDate)) {
                    System.err.println("[RepeatService] ERROR: Date not advancing! Breaking to prevent infinite loop");
                    System.err.println("  Previous: " + previousDate + ", Current: " + currentDate);
                    break;
                }
            }
            
            System.out.println("[RepeatService] Generated " + occurrences.size() + " occurrences in " + iterations + " iterations");
            
        } catch (Exception e) {
            System.err.println("[RepeatService] ERROR generating occurrences: " + e.getMessage());
            e.printStackTrace();
        }
        
        return occurrences;
    }
    
    /**
     * Check if a date should be included based on repeat days of week filter.
     */
    private boolean shouldIncludeDate(LocalDate date, Set<DayOfWeek> repeatDaysOfWeek) {
        if (repeatDaysOfWeek == null || repeatDaysOfWeek.isEmpty()) {
            return true; // No filter, include all days
        }
        return repeatDaysOfWeek.contains(date.getDayOfWeek());
    }
    
    /**
     * Get the next occurrence date based on repeat settings.
     */
    private LocalDate getNextOccurrence(LocalDate currentDate, RepeatType repeatType, 
                                       Integer interval, RepeatUnit unit, Set<DayOfWeek> daysOfWeek) {
        LocalDate nextDate;
        
        switch (repeatType) {
            case DAILY:
                nextDate = currentDate.plusDays(1);
                break;
            case WEEKLY:
                // If days of week specified, find next matching day
                if (daysOfWeek != null && !daysOfWeek.isEmpty()) {
                    nextDate = findNextDayOfWeek(currentDate.plusDays(1), daysOfWeek);
                } else {
                    nextDate = currentDate.plusWeeks(1);
                }
                break;
            case MONTHLY:
                nextDate = currentDate.plusMonths(1);
                break;
            case CUSTOM:
                if (interval != null && interval > 0 && unit != null) {
                    if (unit == RepeatUnit.DAY) {
                        nextDate = currentDate.plusDays(interval);
                    } else if (unit == RepeatUnit.WEEK) {
                        // For CUSTOM with WEEK unit, always advance by interval weeks
                        // Then if daysOfWeek specified, find the first matching day from there
                        LocalDate weekAdvanced = currentDate.plusWeeks(interval);
                        if (daysOfWeek != null && !daysOfWeek.isEmpty()) {
                            // Find next matching day starting from weekAdvanced
                            nextDate = findNextDayOfWeek(weekAdvanced, daysOfWeek);
                        } else {
                            nextDate = weekAdvanced;
                        }
                    } else {
                        nextDate = currentDate.plusDays(1);
                    }
                } else {
                    // Invalid interval or unit, default to next day
                    System.err.println("[RepeatService] WARNING: Invalid CUSTOM interval=" + interval + " or unit=" + unit + ", defaulting to +1 day");
                    nextDate = currentDate.plusDays(1);
                }
                break;
            default:
                nextDate = currentDate.plusDays(1);
        }
        
        return nextDate;
    }
    
    /**
     * Find the next date that matches one of the specified days of week.
     */
    private LocalDate findNextDayOfWeek(LocalDate startDate, Set<DayOfWeek> daysOfWeek) {
        if (daysOfWeek == null || daysOfWeek.isEmpty()) {
            System.err.println("[RepeatService] findNextDayOfWeek called with empty daysOfWeek set!");
            return startDate.plusWeeks(1); // Safety fallback
        }
        
        LocalDate current = startDate;
        for (int i = 0; i < 7; i++) {
            if (daysOfWeek.contains(current.getDayOfWeek())) {
                return current;
            }
            current = current.plusDays(1);
        }
        
        // If no matching day found in the week (shouldn't happen), move to next week
        System.err.println("[RepeatService] WARNING: No matching day found in week for daysOfWeek=" + daysOfWeek);
        return startDate.plusWeeks(1);
    }
    
    /**
     * Find the next occurrence on or after targetDate.
     */
    private LocalDate getNextOccurrence(LocalDate startDate, LocalDate targetDate, 
                                       RepeatType repeatType, Integer interval, RepeatUnit unit,
                                       Set<DayOfWeek> daysOfWeek) {
        LocalDate current = startDate;
        while (current.isBefore(targetDate)) {
            current = getNextOccurrence(current, repeatType, interval, unit, daysOfWeek);
        }
        return current;
    }
    
    /**
     * Clone a task with a new due date for a specific occurrence.
     */
    private Task cloneTaskForDate(Task original, LocalDate newDate) {
        Task clone = new Task();
        clone.setId(original.getId());
        clone.setColumnId(original.getColumnId());
        clone.setTitle(original.getTitle());
        clone.setDescription(original.getDescription());
        clone.setPosition(original.getPosition());
        clone.setDueDate(newDate);
        clone.setDueTime(original.getDueTime());
        clone.setRepeatType(original.getRepeatType());
        clone.setRepeatInterval(original.getRepeatInterval());
        clone.setRepeatUnit(original.getRepeatUnit());
        clone.setRepeatEndDate(original.getRepeatEndDate());
        clone.setRepeatDaysOfWeek(original.getRepeatDaysOfWeek());
        clone.setDurationMinutes(original.getDurationMinutes());
        clone.setCompleted(original.isCompleted());
        clone.setCreatedAt(original.getCreatedAt());
        return clone;
    }

    /**
     * Update repeating tasks on application start.
     * Scans all tasks with repeat rules and generates new instances if needed.
     * 
     * Current implementation: STUB (MVP)
     * TODO: Implement repeat logic in future iteration
     */
    public void updateRepeatingTasksOnAppStart() {
        System.out.println("[RepeatService] updateRepeatingTasksOnAppStart() called - STUB implementation (no action taken)");
    }
}
