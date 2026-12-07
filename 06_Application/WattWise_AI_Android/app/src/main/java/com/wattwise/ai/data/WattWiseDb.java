package com.wattwise.ai.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.wattwise.ai.data.model.Appliance;
import com.wattwise.ai.data.model.HomeRoom;
import com.wattwise.ai.data.model.MaintenanceReminder;
import com.wattwise.ai.data.model.NotificationRecord;
import com.wattwise.ai.data.model.UsageSession;

import java.util.ArrayList;
import java.util.List;

/**
 * THE DATABASE (LAB5 practice: SQLiteOpenHelper instead of Room)
 *
 * Tables:
 *   rooms       - id, name
 *   appliances  - id, roomId, name, powerWatts, hoursPerDay, daysPerMonth,
 *                 useLabelConsumption, labelKwhPerDay
 *   circuits    - id, name, voltage, breakerRatingA, applianceIds (CSV)
 *   chat        - id, role, message, createdAt (assistant history)
 *   bills       - id, billedKwh, note, createdAt (bill analyses)
 *
 * Deleting a room also deletes its appliances (done in Java, because the
 * app keeps the schema simple and explicit like the labs).
 */
public class WattWiseDb extends SQLiteOpenHelper {

    private static final String DB_NAME = "wattwise.db";
    private static final int DB_VERSION = 2;

    // ---- rooms ----
    public static final String T_ROOMS = "rooms";
    public static final String C_ID = "id";
    public static final String C_NAME = "name";
    public static final String C_ROOM_ID = "roomId";

    // ---- appliances ----
    public static final String T_APPLIANCES = "appliances";
    public static final String C_POWER_W = "powerWatts";
    public static final String C_HOURS = "hoursPerDay";
    public static final String C_DAYS = "daysPerMonth";
    public static final String C_USE_LABEL = "useLabelConsumption";
    public static final String C_LABEL_KWH = "labelKwhPerDay";
    public static final String C_BRAND = "brand";
    public static final String C_MODEL = "model";
    public static final String C_CATEGORY = "category";
    public static final String C_VOLTAGE_A = "voltage";
    public static final String C_CURRENT_A = "current";
    public static final String C_FREQUENCY = "frequency";
    public static final String C_PURCHASE_DATE = "purchaseDate";
    public static final String C_CONDITION = "condition";

    // ---- circuits ----
    public static final String T_CIRCUITS = "circuits";
    public static final String C_VOLTAGE = "voltage";
    public static final String C_BREAKER = "breakerRatingA";
    public static final String C_APPLIANCE_IDS = "applianceIds";
    public static final String C_OVERLOAD_NOTIFIED = "overloadNotified"; // 0/1

    // ---- notifications ----
    public static final String T_NOTIFICATIONS = "notifications";
    // C_CATEGORY already defined above ("category")
    public static final String C_TITLE = "title";
    public static final String C_MSG = "message";
    public static final String C_READ = "isRead";
    public static final String C_RELATED_TYPE = "relatedType";
    public static final String C_RELATED_ID = "relatedId";

    // ---- usage sessions ----
    public static final String T_SESSIONS = "usage_sessions";
    public static final String C_APPLIANCE_ID = "applianceId";
    public static final String C_STARTED_AT = "startedAt";
    public static final String C_ENDED_AT = "endedAt";
    public static final String C_EXPECTED_MIN = "expectedMinutes";

    // ---- maintenance reminders ----
    public static final String T_MAINTENANCE = "maintenance_reminders";
    public static final String C_TASK = "task";
    public static final String C_DESCRIPTION = "description";
    public static final String C_DUE_DATE = "dueDate";
    public static final String C_REPEAT_DAYS = "repeatDays";
    public static final String C_COMPLETED = "completed";
    public static final String C_COMPLETED_AT = "completedAt";

    // ---- chat ----
    public static final String T_CHAT = "chat";
    public static final String C_ROLE = "role";
    public static final String C_MESSAGE = "message";
    public static final String C_CREATED_AT = "createdAt";

    // ---- bills ----
    public static final String T_BILLS = "bills";
    public static final String C_BILLED_KWH = "billedKwh";
    public static final String C_NOTE = "note";

    public WattWiseDb(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + T_ROOMS + " ("
            + C_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
            + C_NAME + " TEXT NOT NULL"
            + ");");

        db.execSQL("CREATE TABLE " + T_APPLIANCES + " ("
            + C_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
            + C_ROOM_ID + " INTEGER NOT NULL, "
            + C_NAME + " TEXT NOT NULL, "
            + C_BRAND + " TEXT, "
            + C_MODEL + " TEXT, "
            + C_CATEGORY + " TEXT, "
            + C_POWER_W + " REAL NOT NULL, "
            + C_VOLTAGE_A + " REAL, "
            + C_CURRENT_A + " REAL, "
            + C_FREQUENCY + " REAL, "
            + C_PURCHASE_DATE + " TEXT, "
            + C_CONDITION + " TEXT, "
            + C_HOURS + " REAL NOT NULL, "
            + C_DAYS + " REAL NOT NULL, "
            + C_USE_LABEL + " INTEGER NOT NULL, "
            + C_LABEL_KWH + " REAL NOT NULL"
            + ");");

        db.execSQL("CREATE TABLE " + T_CIRCUITS + " ("
            + C_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
            + C_NAME + " TEXT NOT NULL, "
            + C_VOLTAGE + " REAL NOT NULL, "
            + C_BREAKER + " REAL NOT NULL, "
            + C_APPLIANCE_IDS + " TEXT, "
            + C_OVERLOAD_NOTIFIED + " INTEGER NOT NULL DEFAULT 0"
            + ");");

        db.execSQL("CREATE TABLE " + T_NOTIFICATIONS + " ("
            + C_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
            + C_CATEGORY + " TEXT NOT NULL, "
            + C_TITLE + " TEXT NOT NULL, "
            + C_MSG + " TEXT NOT NULL, "
            + C_CREATED_AT + " INTEGER NOT NULL, "
            + C_READ + " INTEGER NOT NULL DEFAULT 0, "
            + C_RELATED_TYPE + " TEXT, "
            + C_RELATED_ID + " INTEGER NOT NULL DEFAULT 0"
            + ");");

        db.execSQL("CREATE TABLE " + T_SESSIONS + " ("
            + C_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
            + C_APPLIANCE_ID + " INTEGER NOT NULL, "
            + C_STARTED_AT + " INTEGER NOT NULL, "
            + C_ENDED_AT + " INTEGER NOT NULL DEFAULT 0, "
            + C_EXPECTED_MIN + " INTEGER NOT NULL DEFAULT 0"
            + ");");

        db.execSQL("CREATE TABLE " + T_MAINTENANCE + " ("
            + C_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
            + C_APPLIANCE_ID + " INTEGER NOT NULL, "
            + C_TASK + " TEXT NOT NULL, "
            + C_DESCRIPTION + " TEXT, "
            + C_DUE_DATE + " INTEGER NOT NULL, "
            + C_REPEAT_DAYS + " INTEGER NOT NULL DEFAULT 0, "
            + C_COMPLETED + " INTEGER NOT NULL DEFAULT 0, "
            + C_COMPLETED_AT + " INTEGER NOT NULL DEFAULT 0, "
            + C_CREATED_AT + " INTEGER NOT NULL"
            + ");");

        db.execSQL("CREATE TABLE " + T_CHAT + " ("
            + C_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
            + C_ROLE + " TEXT NOT NULL, "
            + C_MESSAGE + " TEXT NOT NULL, "
            + C_CREATED_AT + " INTEGER NOT NULL"
            + ");");

        db.execSQL("CREATE TABLE " + T_BILLS + " ("
            + C_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
            + C_BILLED_KWH + " REAL NOT NULL, "
            + C_NOTE + " TEXT, "
            + C_CREATED_AT + " INTEGER NOT NULL"
            + ");");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + T_ROOMS);
        db.execSQL("DROP TABLE IF EXISTS " + T_APPLIANCES);
        db.execSQL("DROP TABLE IF EXISTS " + T_CIRCUITS);
        db.execSQL("DROP TABLE IF EXISTS " + T_CHAT);
        db.execSQL("DROP TABLE IF EXISTS " + T_BILLS);
        db.execSQL("DROP TABLE IF EXISTS " + T_NOTIFICATIONS);
        db.execSQL("DROP TABLE IF EXISTS " + T_SESSIONS);
        db.execSQL("DROP TABLE IF EXISTS " + T_MAINTENANCE);
        onCreate(db);
    }

    // ==================================================================
    // ROOMS
    // ==================================================================

    /** Inserts a room and returns its new id (-1 on error). */
    public long insertRoom(String name) {
        ContentValues cv = new ContentValues();
        cv.put(C_NAME, name);
        return getWritableDatabase().insert(T_ROOMS, null, cv);
    }

    public List<HomeRoom> getAllRooms() {
        List<HomeRoom> out = new ArrayList<>();
        Cursor c = getReadableDatabase().query(T_ROOMS, null, null, null, null, null, C_ID + " ASC");
        while (c.moveToNext()) {
            out.add(new HomeRoom(c.getLong(c.getColumnIndexOrThrow(C_ID)),
                c.getString(c.getColumnIndexOrThrow(C_NAME))));
        }
        c.close();
        return out;
    }

    public int updateRoom(long id, String name) {
        ContentValues cv = new ContentValues();
        cv.put(C_NAME, name);
        return getWritableDatabase().update(T_ROOMS, cv, C_ID + "=?", new String[]{String.valueOf(id)});
    }

    /** Deletes the room AND all its appliances (explicit, like the labs). */
    public int deleteRoom(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(T_APPLIANCES, C_ROOM_ID + "=?", new String[]{String.valueOf(id)});
            int rows = db.delete(T_ROOMS, C_ID + "=?", new String[]{String.valueOf(id)});
            db.setTransactionSuccessful();
            return rows;
        } finally {
            db.endTransaction();
        }
    }

    // ==================================================================
    // APPLIANCES
    // ==================================================================

    /** Inserts an appliance and returns its new id (-1 on error). */
    public long insertAppliance(Appliance a) {
        return getWritableDatabase().insert(T_APPLIANCES, null, toValues(a));
    }

    public int updateAppliance(Appliance a) {
        return getWritableDatabase().update(T_APPLIANCES, toValues(a),
            C_ID + "=?", new String[]{String.valueOf(a.getId())});
    }

    public int deleteAppliance(long id) {
        return getWritableDatabase().delete(T_APPLIANCES, C_ID + "=?",
            new String[]{String.valueOf(id)});
    }

    public List<Appliance> getAppliancesByRoom(long roomId) {
        List<Appliance> out = new ArrayList<>();
        Cursor c = getReadableDatabase().query(T_APPLIANCES, null,
            C_ROOM_ID + "=?", new String[]{String.valueOf(roomId)}, null, null, C_ID + " ASC");
        while (c.moveToNext()) {
            out.add(fromCursor(c));
        }
        c.close();
        return out;
    }

    public List<Appliance> getAllAppliances() {
        List<Appliance> out = new ArrayList<>();
        Cursor c = getReadableDatabase().query(T_APPLIANCES, null,
            null, null, null, null, C_ID + " ASC");
        while (c.moveToNext()) {
            out.add(fromCursor(c));
        }
        c.close();
        return out;
    }

    private ContentValues toValues(Appliance a) {
        ContentValues cv = new ContentValues();
        cv.put(C_ROOM_ID, a.getRoomId());
        cv.put(C_NAME, a.getName());
        cv.put(C_BRAND, a.getBrand());
        cv.put(C_MODEL, a.getModel());
        cv.put(C_CATEGORY, a.getCategory());
        cv.put(C_POWER_W, a.getPowerWatts());
        cv.put(C_VOLTAGE_A, a.getVoltage());
        cv.put(C_CURRENT_A, a.getCurrent());
        cv.put(C_FREQUENCY, a.getFrequency());
        cv.put(C_PURCHASE_DATE, a.getPurchaseDate());
        cv.put(C_CONDITION, a.getCondition());
        cv.put(C_HOURS, a.getHoursPerDay());
        cv.put(C_DAYS, a.getDaysPerMonth());
        cv.put(C_USE_LABEL, a.isUseLabelConsumption() ? 1 : 0);
        cv.put(C_LABEL_KWH, a.getLabelKwhPerDay());
        return cv;
    }

    private Appliance fromCursor(Cursor c) {
        Appliance a = new Appliance();
        a.setId(c.getLong(c.getColumnIndexOrThrow(C_ID)));
        a.setRoomId(c.getLong(c.getColumnIndexOrThrow(C_ROOM_ID)));
        a.setName(c.getString(c.getColumnIndexOrThrow(C_NAME)));
        a.setBrand(c.getString(c.getColumnIndexOrThrow(C_BRAND)));
        a.setModel(c.getString(c.getColumnIndexOrThrow(C_MODEL)));
        a.setCategory(c.getString(c.getColumnIndexOrThrow(C_CATEGORY)));
        a.setPowerWatts(c.getDouble(c.getColumnIndexOrThrow(C_POWER_W)));
        a.setVoltage(c.getDouble(c.getColumnIndexOrThrow(C_VOLTAGE_A)));
        a.setCurrent(c.getDouble(c.getColumnIndexOrThrow(C_CURRENT_A)));
        a.setFrequency(c.getDouble(c.getColumnIndexOrThrow(C_FREQUENCY)));
        a.setPurchaseDate(c.getString(c.getColumnIndexOrThrow(C_PURCHASE_DATE)));
        a.setCondition(c.getString(c.getColumnIndexOrThrow(C_CONDITION)));
        a.setHoursPerDay(c.getDouble(c.getColumnIndexOrThrow(C_HOURS)));
        a.setDaysPerMonth(c.getDouble(c.getColumnIndexOrThrow(C_DAYS)));
        a.setUseLabelConsumption(c.getInt(c.getColumnIndexOrThrow(C_USE_LABEL)) != 0);
        a.setLabelKwhPerDay(c.getDouble(c.getColumnIndexOrThrow(C_LABEL_KWH)));
        return a;
    }

    // ==================================================================
    // CIRCUITS
    // ==================================================================

    /** Simple circuit record (see CircuitCalculator for the risk check). */
    public static class Circuit {
        private long id;
        private String name;
        private double voltage;
        private double breakerRatingA;
        private String applianceIds; // "1,4,9" - appliances assigned to this circuit

        public long getId() {
            return id;
        }

        public void setId(long id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public double getVoltage() {
            return voltage;
        }

        public void setVoltage(double voltage) {
            this.voltage = voltage;
        }

        public double getBreakerRatingA() {
            return breakerRatingA;
        }

        public void setBreakerRatingA(double breakerRatingA) {
            this.breakerRatingA = breakerRatingA;
        }

        public String getApplianceIds() {
            return applianceIds;
        }

        public void setApplianceIds(String applianceIds) {
            this.applianceIds = applianceIds;
        }
    }

    public long insertCircuit(Circuit circuit) {
        ContentValues cv = new ContentValues();
        cv.put(C_NAME, circuit.getName());
        cv.put(C_VOLTAGE, circuit.getVoltage());
        cv.put(C_BREAKER, circuit.getBreakerRatingA());
        cv.put(C_APPLIANCE_IDS, circuit.getApplianceIds() == null ? "" : circuit.getApplianceIds());
        return getWritableDatabase().insert(T_CIRCUITS, null, cv);
    }

    public int updateCircuit(Circuit circuit) {
        ContentValues cv = new ContentValues();
        cv.put(C_NAME, circuit.getName());
        cv.put(C_VOLTAGE, circuit.getVoltage());
        cv.put(C_BREAKER, circuit.getBreakerRatingA());
        cv.put(C_APPLIANCE_IDS, circuit.getApplianceIds() == null ? "" : circuit.getApplianceIds());
        return getWritableDatabase().update(T_CIRCUITS, cv,
            C_ID + "=?", new String[]{String.valueOf(circuit.getId())});
    }

    public int deleteCircuit(long id) {
        return getWritableDatabase().delete(T_CIRCUITS, C_ID + "=?",
            new String[]{String.valueOf(id)});
    }

    public List<Circuit> getAllCircuits() {
        List<Circuit> out = new ArrayList<>();
        Cursor c = getReadableDatabase().query(T_CIRCUITS, null, null, null, null, null, C_ID + " ASC");
        while (c.moveToNext()) {
            Circuit circuit = new Circuit();
            circuit.setId(c.getLong(c.getColumnIndexOrThrow(C_ID)));
            circuit.setName(c.getString(c.getColumnIndexOrThrow(C_NAME)));
            circuit.setVoltage(c.getDouble(c.getColumnIndexOrThrow(C_VOLTAGE)));
            circuit.setBreakerRatingA(c.getDouble(c.getColumnIndexOrThrow(C_BREAKER)));
            circuit.setApplianceIds(c.getString(c.getColumnIndexOrThrow(C_APPLIANCE_IDS)));
            out.add(circuit);
        }
        c.close();
        return out;
    }

    /** Appliances assigned to a circuit (from the CSV of ids). */
    public List<Appliance> getAppliancesOfCircuit(Circuit circuit) {
        List<Appliance> all = getAllAppliances();
        List<Appliance> out = new ArrayList<>();
        if (circuit.getApplianceIds() == null || circuit.getApplianceIds().isEmpty()) {
            return out;
        }
        for (String idStr : circuit.getApplianceIds().split(",")) {
            try {
                long id = Long.parseLong(idStr.trim());
                for (Appliance a : all) {
                    if (a.getId() == id) {
                        out.add(a);
                    }
                }
            } catch (NumberFormatException ignored) {
                // skip bad ids
            }
        }
        return out;
    }

    // ==================================================================
    // CHAT (assistant history)
    // ==================================================================

    public void addChatMessage(String role, String message) {
        ContentValues cv = new ContentValues();
        cv.put(C_ROLE, role);
        cv.put(C_MESSAGE, message);
        cv.put(C_CREATED_AT, System.currentTimeMillis());
        getWritableDatabase().insert(T_CHAT, null, cv);
    }

    public List<String[]> getChatMessages() {
        List<String[]> out = new ArrayList<>();
        Cursor c = getReadableDatabase().query(T_CHAT, null, null, null, null, null, C_ID + " ASC");
        while (c.moveToNext()) {
            out.add(new String[]{
                c.getString(c.getColumnIndexOrThrow(C_ROLE)),
                c.getString(c.getColumnIndexOrThrow(C_MESSAGE))
            });
        }
        c.close();
        return out;
    }

    public void clearChat() {
        getWritableDatabase().delete(T_CHAT, null, null);
    }

    // ==================================================================
    // BILLS (saved analyses)
    // ==================================================================

    public long insertBill(double billedKwh, String note) {
        ContentValues cv = new ContentValues();
        cv.put(C_BILLED_KWH, billedKwh);
        cv.put(C_NOTE, note == null ? "" : note);
        cv.put(C_CREATED_AT, System.currentTimeMillis());
        return getWritableDatabase().insert(T_BILLS, null, cv);
    }

    /** Most recent bills first: each entry is {billedKwh, note, createdAt}. */
    public List<String[]> getBills() {
        List<String[]> out = new ArrayList<>();
        Cursor c = getReadableDatabase().query(T_BILLS, null, null, null, null, null,
            C_CREATED_AT + " DESC");
        while (c.moveToNext()) {
            out.add(new String[]{
                String.valueOf(c.getDouble(c.getColumnIndexOrThrow(C_BILLED_KWH))),
                c.getString(c.getColumnIndexOrThrow(C_NOTE)),
                String.valueOf(c.getLong(c.getColumnIndexOrThrow(C_CREATED_AT)))
            });
        }
        c.close();
        return out;
    }

    // ==================================================================
    // APPLIANCE LOOKUP
    // ==================================================================

    public Appliance getApplianceById(long id) {
        for (Appliance a : getAllAppliances()) {
            if (a.getId() == id) return a;
        }
        return null;
    }

    // ==================================================================
    // CIRCUIT OVERLOAD FLAG
    // ==================================================================

    public boolean getOverloadNotified(long circuitId) {
        Cursor c = getReadableDatabase().query(T_CIRCUITS,
            new String[]{C_OVERLOAD_NOTIFIED}, C_ID + "=?",
            new String[]{String.valueOf(circuitId)}, null, null, null);
        boolean v = false;
        if (c.moveToNext()) {
            v = c.getInt(0) != 0;
        }
        c.close();
        return v;
    }

    public void setOverloadNotified(long circuitId, boolean value) {
        ContentValues cv = new ContentValues();
        cv.put(C_OVERLOAD_NOTIFIED, value ? 1 : 0);
        getWritableDatabase().update(T_CIRCUITS, cv, C_ID + "=?",
            new String[]{String.valueOf(circuitId)});
    }

    // ==================================================================
    // NOTIFICATIONS
    // ==================================================================

    public long insertNotification(String category, String title, String message,
                                  String relatedType, long relatedId) {
        ContentValues cv = new ContentValues();
        cv.put(C_CATEGORY, category);
        cv.put(C_TITLE, title);
        cv.put(C_MSG, message);
        cv.put(C_CREATED_AT, System.currentTimeMillis());
        cv.put(C_READ, 0);
        cv.put(C_RELATED_TYPE, relatedType == null ? "" : relatedType);
        cv.put(C_RELATED_ID, relatedId);
        return getWritableDatabase().insert(T_NOTIFICATIONS, null, cv);
    }

    public List<NotificationRecord> getAllNotifications() {
        List<NotificationRecord> out = new ArrayList<>();
        Cursor c = getReadableDatabase().query(T_NOTIFICATIONS, null, null, null, null, null,
            C_CREATED_AT + " DESC");
        while (c.moveToNext()) {
            NotificationRecord r = new NotificationRecord();
            r.setId(c.getLong(c.getColumnIndexOrThrow(C_ID)));
            r.setCategory(c.getString(c.getColumnIndexOrThrow(C_CATEGORY)));
            r.setTitle(c.getString(c.getColumnIndexOrThrow(C_TITLE)));
            r.setMessage(c.getString(c.getColumnIndexOrThrow(C_MSG)));
            r.setCreatedAt(c.getLong(c.getColumnIndexOrThrow(C_CREATED_AT)));
            r.setRead(c.getInt(c.getColumnIndexOrThrow(C_READ)) != 0);
            r.setRelatedType(c.getString(c.getColumnIndexOrThrow(C_RELATED_TYPE)));
            r.setRelatedId(c.getLong(c.getColumnIndexOrThrow(C_RELATED_ID)));
            out.add(r);
        }
        c.close();
        return out;
    }

    public int unreadCount() {
        Cursor c = getReadableDatabase().rawQuery(
            "SELECT COUNT(*) FROM " + T_NOTIFICATIONS + " WHERE " + C_READ + "=0", null);
        int n = 0;
        if (c.moveToNext()) n = c.getInt(0);
        c.close();
        return n;
    }

    public void markRead(long id) {
        ContentValues cv = new ContentValues();
        cv.put(C_READ, 1);
        getWritableDatabase().update(T_NOTIFICATIONS, cv, C_ID + "=?",
            new String[]{String.valueOf(id)});
    }

    public void markAllRead() {
        ContentValues cv = new ContentValues();
        cv.put(C_READ, 1);
        getWritableDatabase().update(T_NOTIFICATIONS, cv, null, null);
    }

    public void deleteNotification(long id) {
        getWritableDatabase().delete(T_NOTIFICATIONS, C_ID + "=?",
            new String[]{String.valueOf(id)});
    }

    public void clearNotifications() {
        getWritableDatabase().delete(T_NOTIFICATIONS, null, null);
    }

    // ==================================================================
    // USAGE SESSIONS
    // ==================================================================

    public long startSession(long applianceId, int expectedMinutes) {
        // stop any still-active session for the same appliance first
        endActiveSessionsFor(applianceId);
        ContentValues cv = new ContentValues();
        cv.put(C_APPLIANCE_ID, applianceId);
        cv.put(C_STARTED_AT, System.currentTimeMillis());
        cv.put(C_ENDED_AT, 0);
        cv.put(C_EXPECTED_MIN, expectedMinutes);
        return getWritableDatabase().insert(T_SESSIONS, null, cv);
    }

    public void endSession(long sessionId) {
        ContentValues cv = new ContentValues();
        cv.put(C_ENDED_AT, System.currentTimeMillis());
        getWritableDatabase().update(T_SESSIONS, cv, C_ID + "=?",
            new String[]{String.valueOf(sessionId)});
    }

    public void endActiveSessionsFor(long applianceId) {
        ContentValues cv = new ContentValues();
        cv.put(C_ENDED_AT, System.currentTimeMillis());
        getWritableDatabase().update(T_SESSIONS, cv,
            C_APPLIANCE_ID + "=? AND " + C_ENDED_AT + "=0",
            new String[]{String.valueOf(applianceId)});
    }

    public UsageSession getActiveSession(long applianceId) {
        Cursor c = getReadableDatabase().query(T_SESSIONS, null,
            C_APPLIANCE_ID + "=? AND " + C_ENDED_AT + "=0",
            new String[]{String.valueOf(applianceId)}, null, null, C_ID + " DESC", "1");
        UsageSession s = null;
        if (c.moveToNext()) {
            s = new UsageSession();
            s.setId(c.getLong(c.getColumnIndexOrThrow(C_ID)));
            s.setApplianceId(c.getLong(c.getColumnIndexOrThrow(C_APPLIANCE_ID)));
            s.setStartedAt(c.getLong(c.getColumnIndexOrThrow(C_STARTED_AT)));
            s.setEndedAt(c.getLong(c.getColumnIndexOrThrow(C_ENDED_AT)));
            s.setExpectedMinutes(c.getInt(c.getColumnIndexOrThrow(C_EXPECTED_MIN)));
        }
        c.close();
        return s;
    }

    public List<UsageSession> getAllSessions() {
        List<UsageSession> out = new ArrayList<>();
        Cursor c = getReadableDatabase().query(T_SESSIONS, null, null, null, null, null,
            C_STARTED_AT + " DESC");
        while (c.moveToNext()) {
            UsageSession s = new UsageSession();
            s.setId(c.getLong(c.getColumnIndexOrThrow(C_ID)));
            s.setApplianceId(c.getLong(c.getColumnIndexOrThrow(C_APPLIANCE_ID)));
            s.setStartedAt(c.getLong(c.getColumnIndexOrThrow(C_STARTED_AT)));
            s.setEndedAt(c.getLong(c.getColumnIndexOrThrow(C_ENDED_AT)));
            s.setExpectedMinutes(c.getInt(c.getColumnIndexOrThrow(C_EXPECTED_MIN)));
            out.add(s);
        }
        c.close();
        return out;
    }

    // ==================================================================
    // MAINTENANCE REMINDERS
    // ==================================================================

    public long insertMaintenance(MaintenanceReminder r) {
        ContentValues cv = new ContentValues();
        cv.put(C_APPLIANCE_ID, r.getApplianceId());
        cv.put(C_TASK, r.getTask());
        cv.put(C_DESCRIPTION, r.getDescription() == null ? "" : r.getDescription());
        cv.put(C_DUE_DATE, r.getDueDate());
        cv.put(C_REPEAT_DAYS, r.getRepeatDays());
        cv.put(C_COMPLETED, r.isCompleted() ? 1 : 0);
        cv.put(C_COMPLETED_AT, r.getCompletedAt());
        cv.put(C_CREATED_AT, r.getCreatedAt() == 0 ? System.currentTimeMillis() : r.getCreatedAt());
        return getWritableDatabase().insert(T_MAINTENANCE, null, cv);
    }

    public int updateMaintenance(MaintenanceReminder r) {
        ContentValues cv = new ContentValues();
        cv.put(C_APPLIANCE_ID, r.getApplianceId());
        cv.put(C_TASK, r.getTask());
        cv.put(C_DESCRIPTION, r.getDescription() == null ? "" : r.getDescription());
        cv.put(C_DUE_DATE, r.getDueDate());
        cv.put(C_REPEAT_DAYS, r.getRepeatDays());
        cv.put(C_COMPLETED, r.isCompleted() ? 1 : 0);
        cv.put(C_COMPLETED_AT, r.getCompletedAt());
        return getWritableDatabase().update(T_MAINTENANCE, cv, C_ID + "=?",
            new String[]{String.valueOf(r.getId())});
    }

    public void deleteMaintenance(long id) {
        getWritableDatabase().delete(T_MAINTENANCE, C_ID + "=?",
            new String[]{String.valueOf(id)});
    }

    public List<MaintenanceReminder> getAllMaintenance() {
        List<MaintenanceReminder> out = new ArrayList<>();
        Cursor c = getReadableDatabase().query(T_MAINTENANCE, null, null, null, null, null,
            C_DUE_DATE + " ASC");
        while (c.moveToNext()) {
            MaintenanceReminder r = new MaintenanceReminder();
            r.setId(c.getLong(c.getColumnIndexOrThrow(C_ID)));
            r.setApplianceId(c.getLong(c.getColumnIndexOrThrow(C_APPLIANCE_ID)));
            r.setTask(c.getString(c.getColumnIndexOrThrow(C_TASK)));
            r.setDescription(c.getString(c.getColumnIndexOrThrow(C_DESCRIPTION)));
            r.setDueDate(c.getLong(c.getColumnIndexOrThrow(C_DUE_DATE)));
            r.setRepeatDays(c.getInt(c.getColumnIndexOrThrow(C_REPEAT_DAYS)));
            r.setCompleted(c.getInt(c.getColumnIndexOrThrow(C_COMPLETED)) != 0);
            r.setCompletedAt(c.getLong(c.getColumnIndexOrThrow(C_COMPLETED_AT)));
            r.setCreatedAt(c.getLong(c.getColumnIndexOrThrow(C_CREATED_AT)));
            out.add(r);
        }
        c.close();
        return out;
    }

    public List<MaintenanceReminder> getPendingMaintenance() {
        List<MaintenanceReminder> out = new ArrayList<>();
        for (MaintenanceReminder r : getAllMaintenance()) {
            if (!r.isCompleted()) out.add(r);
        }
        return out;
    }
}
