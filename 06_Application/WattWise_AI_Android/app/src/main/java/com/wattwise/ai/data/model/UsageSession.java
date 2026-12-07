package com.wattwise.ai.data.model;

/**
 * A manually started appliance usage session.
 * startedAt and endedAt are epoch millis (endedAt = 0 while active).
 */
public class UsageSession {
    private long id;
    private long applianceId;
    private long startedAt;
    private long endedAt;            // 0 while the session is still active
    private int expectedMinutes;     // 0 = no reminder

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getApplianceId() {
        return applianceId;
    }

    public void setApplianceId(long applianceId) {
        this.applianceId = applianceId;
    }

    public long getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(long startedAt) {
        this.startedAt = startedAt;
    }

    public long getEndedAt() {
        return endedAt;
    }

    public void setEndedAt(long endedAt) {
        this.endedAt = endedAt;
    }

    public int getExpectedMinutes() {
        return expectedMinutes;
    }

    public void setExpectedMinutes(int expectedMinutes) {
        this.expectedMinutes = expectedMinutes;
    }
}
