package com.example.taskmanagerapp.data.session;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {

    private static final String PREF_NAME = "task_manager_session";
    private static final String KEY_LOGIN = "login";
    private static final String KEY_PASSWORD = "password";

    private final SharedPreferences preferences;

    public SessionManager(Context context) {
        preferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void saveCredentials(String login, String password) {
        preferences.edit()
                .putString(KEY_LOGIN, login)
                .putString(KEY_PASSWORD, password)
                .apply();
    }

    public String getLogin() {
        return preferences.getString(KEY_LOGIN, "");
    }

    public String getPassword() {
        return preferences.getString(KEY_PASSWORD, "");
    }

    public boolean hasCredentials() {
        String login = getLogin();
        String password = getPassword();
        return login != null && !login.trim().isEmpty()
                && password != null && !password.trim().isEmpty();
    }

    public void clearSession() {
        preferences.edit()
                .remove(KEY_LOGIN)
                .remove(KEY_PASSWORD)
                .apply();
    }

    public void clear() {
        clearSession();
    }
}