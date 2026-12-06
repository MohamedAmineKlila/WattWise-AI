package com.wattwise.ai.data.model;

/**
 * A manually started appliance usage session.
 * startedAt and endedAt are epoch millis (endedAt = 0 while active).
 */
public class UsageSession {
    public long id;
    public long applianceId;
    public long startedAt;
    public long endedAt;            // 0 while the session is still active
    public int expectedMinutes;     // 0 = no reminder
}