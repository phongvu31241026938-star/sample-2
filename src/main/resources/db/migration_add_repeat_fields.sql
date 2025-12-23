-- Migration to add repeat end date and days of week fields
-- Run this manually if you have existing database

-- Add repeat_end_date field
ALTER TABLE tasks ADD COLUMN repeat_end_date TEXT;

-- Add repeat_days_of_week field (comma-separated: MON,WED,FRI)
ALTER TABLE tasks ADD COLUMN repeat_days_of_week TEXT;
