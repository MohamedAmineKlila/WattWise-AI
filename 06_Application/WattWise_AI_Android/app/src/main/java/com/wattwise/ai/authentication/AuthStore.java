package com.wattwise.ai.authentication;

import android.content.Context;
import android.content.SharedPreferences;

import com.wattwise.ai.R;

import org.json.JSONException;
import org.json.JSONObject;

import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * OFFLINE DEMO ACCOUNT STORAGE  ("Demo mode")
 *
 * WHY THIS EXISTS
 *  Real authentication needs a backend (Firebase) which is not part of the
 *  course labs (LAB5 uses a local SQLite database). So the app can be
 *  DEMONSTRATED with zero setup: this tiny local store keeps
 *  Register / Login / Logout / Verification working on the device.
 *
 *  HONESTY: the UI always says "Demo mode" - nothing pretends to be a
 *  cloud service. Passwords are NEVER saved in plain text: only a salted
 *  SHA-256 hash. Everything stays on THIS device.
 *
 * ROLES (point of view: admin vs simple user)
 *  Every account has a "role": "user" (default) or "admin".
 *  Only the admin sees the extra "Admin" screen with the account list.
 *  A demo administrator (admin@wattwise.ai / admin1234) and a simple user
 *  (demo@wattwise.ai / demo1234) are seeded once so both points of view
 *  can be demonstrated without any setup.
 */
public class AuthStore {

    /** One account of the local demo store (public data only). */
    public static class AccountInfo {
        public final String email;
        public final String fullName;
        public final boolean verified;
        public final String role;

        public AccountInfo(String email, String fullName, boolean verified, String role) {
            this.email = email;
            this.fullName = fullName;
            this.verified = verified;
            this.role = role;
        }
    }

    private static final String PREFS = "wattwise_demo_auth";
    private static final String KEY_ACCOUNTS = "accounts";  // JSON object: email -> account
    private static final String KEY_SESSION = "session_email"; // email of the signed-in user
    private static final String KEY_SEEDED = "admin_account_seeded";

    /** Roles (stored inside each account entry). */
    public static final String ROLE_ADMIN = "admin";
    public static final String ROLE_USER = "user";

    /** Pre-installed demo administrator (credentials in the README). */
    private static final String ADMIN_EMAIL = "admin@wattwise.ai";
    private static final String ADMIN_PASSWORD = "admin1234";
    private static final String ADMIN_FULL_NAME = "Demo Admin";

    /** Pre-installed simple user (credentials in the README). */
    private static final String USER_EMAIL = "demo@wattwise.ai";
    private static final String USER_PASSWORD = "demo1234";
    private static final String USER_FULL_NAME = "demo@wattwise.ai";

    private static AuthStore instance;
    private final SharedPreferences prefs;
    private final Context appContext;

    private AuthStore(Context context) {
        appContext = context.getApplicationContext();
        prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        seedAccounts();
    }

    /** Called once from WattWiseApplication.onCreate(). */
    public static synchronized AuthStore getInstance(Context context) {
        if (instance == null) {
            instance = new AuthStore(context);
        }
        return instance;
    }

    /**
     * Creates the demo accounts exactly ONCE (flag in the preferences):
     *  - a simple user (demo@wattwise.ai)
     *  - the administrator (admin@wattwise.ai)
     * Salting + hashing work exactly like a normal registration.
     */
    private void seedAccounts() {
        if (prefs.getBoolean(KEY_SEEDED, false)) return;
        JSONObject all = accounts();
        createIfMissing(all, ADMIN_EMAIL, ADMIN_FULL_NAME, ADMIN_PASSWORD, ROLE_ADMIN);
        createIfMissing(all, USER_EMAIL, USER_FULL_NAME, USER_PASSWORD, ROLE_USER);
        prefs.edit()
            .putString(KEY_ACCOUNTS, all.toString())
            .putBoolean(KEY_SEEDED, true)
            .apply();
    }

    /** Puts one pre-installed account into [all] if it does not exist yet. */
    private void createIfMissing(JSONObject all, String email, String fullName,
                                 String password, String role) {
        String key = normalize(email);
        if (all.has(key)) return;
        String salt = UUID.randomUUID().toString();
        try {
            JSONObject entry = new JSONObject();
            entry.put("fullName", fullName);
            entry.put("salt", salt);
            entry.put("hash", hash(password, salt));
            entry.put("verified", true);
            entry.put("role", role);
            all.put(key, entry);
        } catch (JSONException ignored) {
            // never happens with these keys
        }
    }

    /**
     * User-facing error message from res/values/strings.xml (FR: values-fr/).
     * The fallback only happens if getInstance() was never called (app bug).
     */
    private String str(int id) {
        return appContext.getString(id);
    }

    // ------------------------------------------------------------------
    // Session
    // ------------------------------------------------------------------

    public boolean isLoggedIn() {
        return prefs.getString(KEY_SESSION, null) != null;
    }

    public String getCurrentEmail() {
        return prefs.getString(KEY_SESSION, null);
    }

    public boolean isEmailVerified() {
        String email = getCurrentEmail();
        if (email == null) return false;
        JSONObject entry = account(email);
        return entry != null && entry.optBoolean("verified", false);
    }

    /** Role of the signed-in account (missing/unknown = simple user). */
    public String getCurrentRole() {
        JSONObject entry = account(getCurrentEmail() == null ? "" : getCurrentEmail());
        if (entry == null) return ROLE_USER;
        return entry.optString("role", ROLE_USER);
    }

    // ------------------------------------------------------------------
    // Accounts
    // ------------------------------------------------------------------

    private String normalize(String email) {
        return email.trim().toLowerCase(Locale.US);
    }

    private JSONObject accounts() {
        try {
            return new JSONObject(prefs.getString(KEY_ACCOUNTS, "{}"));
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    private JSONObject account(String email) {
        return accounts().optJSONObject(normalize(email));
    }

    /** Salted SHA-256 - we never keep the plain password. */
    private String hash(String password, String salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest((salt + password).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format(Locale.US, "%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * Creates a demo account and signs it in (like a real backend would).
     * New accounts always get the SIMPLE USER role.
     * Returns null on success, or an error message for the user.
     */
    public String register(String fullName, String email, String password) {
        String key = normalize(email);
        JSONObject all = accounts();
        if (all.has(key)) {
            return str(R.string.error_account_exists);
        }
        String salt = UUID.randomUUID().toString();
        try {
            JSONObject entry = new JSONObject();
            entry.put("fullName", fullName);
            entry.put("salt", salt);
            entry.put("hash", hash(password, salt));
            entry.put("verified", false);
            entry.put("role", ROLE_USER);
            all.put(key, entry);
        } catch (JSONException e) {
            return str(R.string.error_create_failed);
        }
        prefs.edit()
            .putString(KEY_ACCOUNTS, all.toString())
            .putString(KEY_SESSION, key)
            .apply();
        return null;
    }

    /** Returns null on success, or an error message for the user. */
    public String login(String email, String password) {
        JSONObject entry = account(email);
        if (entry == null) {
            return str(R.string.error_no_demo_account_login);
        }
        String storedHash = entry.optString("hash");
        String salt = entry.optString("salt");
        if (!storedHash.equals(hash(password, salt))) {
            return str(R.string.error_incorrect_password);
        }
        prefs.edit().putString(KEY_SESSION, normalize(email)).apply();
        return null;
    }

    public void logout() {
        prefs.edit().remove(KEY_SESSION).apply();
    }

    /**
     * FORGOT PASSWORD (demo mode): replaces the password of an existing
     * account with a NEW salted SHA-256 hash - the old password stops
     * working immediately. We still never keep any plain-text password.
     * Returns null on success, or an error message for the user.
     */
    public String resetPassword(String email, String newPassword) {
        JSONObject all = accounts();
        JSONObject entry = all.optJSONObject(normalize(email));
        if (entry == null) {
            return str(R.string.error_no_demo_account);
        }
        String newSalt = UUID.randomUUID().toString();
        try {
            entry.put("salt", newSalt);
            entry.put("hash", hash(newPassword, newSalt));
        } catch (JSONException ignored) {
            // keys exist
        }
        prefs.edit().putString(KEY_ACCOUNTS, all.toString()).apply();
        return null;
    }

    /** Called by "I have verified - check status" in demo mode. */
    public void markVerified() {
        String email = getCurrentEmail();
        if (email == null) return;
        JSONObject all = accounts();
        JSONObject entry = all.optJSONObject(normalize(email));
        if (entry != null) {
            try {
                entry.put("verified", true);
            } catch (JSONException ignored) {
                // key exists
            }
        }
        prefs.edit().putString(KEY_ACCOUNTS, all.toString()).apply();
    }

    public boolean accountExists(String email) {
        return account(email) != null;
    }

    // ------------------------------------------------------------------
    // ADMIN actions (list / delete accounts on this device)
    // ------------------------------------------------------------------

    /** All local accounts for the ADMIN screen (public data only). */
    public List<AccountInfo> listAccounts() {
        JSONObject all = accounts();
        List<AccountInfo> out = new ArrayList<>();
        Iterator<String> keys = all.keys();
        while (keys.hasNext()) {
            String key = keys.next();
            JSONObject entry = all.optJSONObject(key);
            if (entry == null) continue;
            out.add(new AccountInfo(
                key,
                entry.optString("fullName", key),
                entry.optBoolean("verified", false),
                entry.optString("role", ROLE_USER)
            ));
        }
        java.util.Collections.sort(out, (a, b) -> a.email.compareTo(b.email));
        return out;
    }

    /**
     * ADMIN: removes an account from this device. The signed-in account can
     * never be deleted. Returns null on success, or an error message.
     */
    public String deleteAccount(String email) {
        String key = normalize(email);
        String current = getCurrentEmail();
        if (current != null && key.equals(normalize(current))) {
            return str(R.string.error_delete_current);
        }
        JSONObject all = accounts();
        if (!all.has(key)) {
            return str(R.string.error_no_demo_account);
        }
        all.remove(key);
        prefs.edit().putString(KEY_ACCOUNTS, all.toString()).apply();
        return null;
    }
}
