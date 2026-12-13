package com.skillbridge.android.network;

import android.content.Context;
import android.content.SharedPreferences;

import com.skillbridge.android.BuildConfig;
import com.skillbridge.android.model.StudentUser;

/**
 * Persists authentication token, logged-in student summary, and backend URL in SharedPreferences.
 */
public class SessionManager {
    private static final String PREF_NAME = "skillbridge_prefs";
    private static final String KEY_TOKEN = "auth_token";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_FULL_NAME = "full_name";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_USN = "usn";
    private static final String KEY_DEPT = "department";
    private static final String KEY_SEM = "semester";
    private static final String KEY_BIO = "bio";
    private static final String KEY_WALLET_BALANCE = "wallet_balance";
    private static final String KEY_BASE_URL = "api_base_url";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void saveSession(String token, StudentUser user, int walletBalance) {
        SharedPreferences.Editor ed = prefs.edit();
        ed.putString(KEY_TOKEN, token);
        if (user != null) {
            ed.putInt(KEY_USER_ID, user.id);
            ed.putString(KEY_FULL_NAME, user.fullName);
            ed.putString(KEY_EMAIL, user.email);
            ed.putString(KEY_USN, user.usn != null ? user.usn : "");
            ed.putString(KEY_DEPT, user.department != null ? user.department : "");
            ed.putInt(KEY_SEM, user.semester);
            ed.putString(KEY_BIO, user.bio != null ? user.bio : "");
        }
        ed.putInt(KEY_WALLET_BALANCE, walletBalance);
        ed.apply();
    }

    public void updateUser(StudentUser user) {
        if (user == null) {
            return;
        }
        prefs.edit()
                .putInt(KEY_USER_ID, user.id)
                .putString(KEY_FULL_NAME, user.fullName)
                .putString(KEY_EMAIL, user.email)
                .putString(KEY_USN, user.usn != null ? user.usn : "")
                .putString(KEY_DEPT, user.department != null ? user.department : "")
                .putInt(KEY_SEM, user.semester)
                .putString(KEY_BIO, user.bio != null ? user.bio : "")
                .apply();
    }

    public void updateWalletBalance(int balance) {
        prefs.edit().putInt(KEY_WALLET_BALANCE, balance).apply();
    }

    public boolean isLoggedIn() {
        String token = getToken();
        return token != null && !token.trim().isEmpty() && getUserId() > 0;
    }

    public String getToken() {
        return prefs.getString(KEY_TOKEN, "");
    }

    public int getUserId() {
        return prefs.getInt(KEY_USER_ID, -1);
    }

    public String getFullName() {
        return prefs.getString(KEY_FULL_NAME, "Student");
    }

    public String getEmail() {
        return prefs.getString(KEY_EMAIL, "");
    }

    public String getUsn() {
        return prefs.getString(KEY_USN, "");
    }

    public String getDepartment() {
        return prefs.getString(KEY_DEPT, "");
    }

    public int getSemester() {
        return prefs.getInt(KEY_SEM, 1);
    }

    public String getBio() {
        return prefs.getString(KEY_BIO, "");
    }

    public int getWalletBalance() {
        return prefs.getInt(KEY_WALLET_BALANCE, 60);
    }

    public String getBaseUrl() {
        String saved = prefs.getString(KEY_BASE_URL, BuildConfig.DEFAULT_API_BASE_URL);
        if (saved == null || saved.trim().isEmpty()) {
            return BuildConfig.DEFAULT_API_BASE_URL;
        }
        String clean = saved.trim();
        return clean.endsWith("/") ? clean.substring(0, clean.length() - 1) : clean;
    }

    public void setBaseUrl(String baseUrl) {
        if (baseUrl == null || baseUrl.trim().isEmpty()) {
            prefs.edit().remove(KEY_BASE_URL).apply();
            return;
        }
        String clean = baseUrl.trim();
        if (clean.endsWith("/")) {
            clean = clean.substring(0, clean.length() - 1);
        }
        prefs.edit().putString(KEY_BASE_URL, clean).apply();
    }

    public void clearSession() {
        String baseUrl = getBaseUrl();
        prefs.edit().clear().putString(KEY_BASE_URL, baseUrl).apply();
    }
}
