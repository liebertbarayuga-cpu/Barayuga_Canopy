package com.example.barayuga;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Objects;

public class UserManager {

    private static final String PREF_NAME = "canopy_user_prefs_v2";
    private static final String KEY_IS_LOGGED_IN = "is_logged_in";
    private static final String KEY_CURRENT_USER_EMAIL = "current_user_email";

    private static final String DEFAULT_NAME = "Grace";
    public static final String DEFAULT_EMAIL = "admin@canopy.org";
    public static final String DEFAULT_PASSWORD = "canopy2026";

    private static SharedPreferences getPrefs(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        // Seed new clean demo account
        String passKey = "user_pass_" + DEFAULT_EMAIL;
        if (!prefs.contains(passKey)) {
            prefs.edit()
                    .clear()
                    .putString(passKey, DEFAULT_PASSWORD)
                    .putString("user_name_" + DEFAULT_EMAIL, DEFAULT_NAME)
                    .apply();
        }
        return prefs;
    }

    public static boolean registerUser(Context context, String name, String email, String password) {
        if (email == null || password == null || name == null) return false;
        String cleanEmail = email.trim().toLowerCase();
        SharedPreferences prefs = getPrefs(context);

        String existingPassKey = "user_pass_" + cleanEmail;
        if (prefs.contains(existingPassKey)) {
            return false; // User already registered
        }

        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(existingPassKey, password);
        editor.putString("user_name_" + cleanEmail, name.trim());
        editor.apply();
        return true;
    }

    public static boolean loginUser(Context context, String email, String password) {
        if (email == null || password == null) return false;
        String cleanEmail = email.trim().toLowerCase();
        SharedPreferences prefs = getPrefs(context);

        String storedPass = prefs.getString("user_pass_" + cleanEmail, null);
        if (Objects.equals(storedPass, password)) {
            SharedPreferences.Editor editor = prefs.edit();
            editor.putBoolean(KEY_IS_LOGGED_IN, true);
            editor.putString(KEY_CURRENT_USER_EMAIL, cleanEmail);
            editor.apply();
            return true;
        }
        return false;
    }

    public static boolean isLoggedIn(Context context) {
        return com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser() != null
                || getPrefs(context).getBoolean(KEY_IS_LOGGED_IN, false);
    }

    public static String getCurrentUserEmail(Context context) {
        com.google.firebase.auth.FirebaseUser fbUser = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser();
        if (fbUser != null && fbUser.getEmail() != null) {
            return fbUser.getEmail();
        }
        return getPrefs(context).getString(KEY_CURRENT_USER_EMAIL, "");
    }

    public static String getCurrentUserName(Context context) {
        com.google.firebase.auth.FirebaseUser fbUser = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser();
        if (fbUser != null && fbUser.getDisplayName() != null && !fbUser.getDisplayName().isEmpty()) {
            return fbUser.getDisplayName();
        }
        String email = getCurrentUserEmail(context);
        if (email.isEmpty()) return DEFAULT_NAME;
        return getPrefs(context).getString("user_name_" + email, DEFAULT_NAME);
    }

    public static void logout(Context context) {
        try {
            com.google.firebase.auth.FirebaseAuth.getInstance().signOut();
        } catch (Exception ignored) {}
        SharedPreferences.Editor editor = getPrefs(context).edit();
        editor.putBoolean(KEY_IS_LOGGED_IN, false);
        editor.remove(KEY_CURRENT_USER_EMAIL);
        editor.apply();
    }

    public static void clearAllAccounts(Context context) {
        SharedPreferences.Editor editor = getPrefs(context).edit();
        editor.clear();
        editor.putString("user_pass_" + DEFAULT_EMAIL, DEFAULT_PASSWORD);
        editor.putString("user_name_" + DEFAULT_EMAIL, DEFAULT_NAME);
        editor.apply();
    }
}