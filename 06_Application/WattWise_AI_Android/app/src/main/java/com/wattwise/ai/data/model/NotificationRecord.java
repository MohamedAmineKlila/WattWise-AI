package com.wattwise.ai.data.model;

/**
 * One row in the notification centre: a notification that was shown
 * to the user, with its category, title, message, timestamp and
 * read/unread state. Related ids let us open the right screen on tap.
 */
public class NotificationRecord {
    public long id;
    public String category;     // "usage", "safety", "maintenance", "tips", "bill"
    public String title;
    public String message;
    public long createdAt;
    public boolean read;
    public String relatedType;  // "appliance", "circuit", "bill", ""
    public long relatedId;
}