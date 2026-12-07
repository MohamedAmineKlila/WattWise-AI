package com.wattwise.ai.data.model;

/**
 * One row in the notification centre: a notification that was shown
 * to the user, with its category, title, message, timestamp and
 * read/unread state. Related ids let us open the right screen on tap.
 */
public class NotificationRecord {
    private long id;
    private String category;     // "usage", "safety", "maintenance", "tips", "bill"
    private String title;
    private String message;
    private long createdAt;
    private boolean read;
    private String relatedType;  // "appliance", "circuit", "bill", ""
    private long relatedId;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public boolean isRead() {
        return read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }

    public String getRelatedType() {
        return relatedType;
    }

    public void setRelatedType(String relatedType) {
        this.relatedType = relatedType;
    }

    public long getRelatedId() {
        return relatedId;
    }

    public void setRelatedId(long relatedId) {
        this.relatedId = relatedId;
    }
}
