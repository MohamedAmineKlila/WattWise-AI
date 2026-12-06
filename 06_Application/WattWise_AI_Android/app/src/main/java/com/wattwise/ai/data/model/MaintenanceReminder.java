package com.wattwise.ai.data.model;

/**
 * A maintenance reminder for one appliance.
 * repeatDays = 0 means one-time; >0 means recurring every N days.
 */
public class MaintenanceReminder {
    public long id;
    public long applianceId;
    public String task;
    public String description;
    public long dueDate;            // epoch millis (start of day)
    public int repeatDays;
    public boolean completed;
    public long completedAt;
    public long createdAt;
}