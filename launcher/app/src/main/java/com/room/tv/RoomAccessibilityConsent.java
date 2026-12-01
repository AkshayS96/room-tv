package com.room.tv;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.UserManager;

/** App consent is separate from Android's accessibility-service permission. */
final class RoomAccessibilityConsent {
    private static final String PREFS = "remote_helper_consent";
    private static final int VERSION = 1;

    private RoomAccessibilityConsent() {}

    static boolean allowed(Context context) {
        UserManager users = context.getSystemService(UserManager.class);
        if (users != null && !users.isUserUnlocked()) return false;
        android.content.SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return prefs.getInt("version", 0) == VERSION && prefs.getBoolean("allowed", false);
    }

    static boolean record(Context context, boolean allow) {
        boolean saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putInt("version", VERSION).putBoolean("allowed", allow).commit();
        if (!allow) {
            // Revoke both active bindings and the optional repair records.
            ServiceRepair.disconnected(context, HomeKeyService.class);
            ServiceRepair.disconnected(context, InputKeyService.class);
            if (HomeKeyService.running != null) HomeKeyService.running.disableSelf();
            if (InputKeyService.running != null) InputKeyService.running.disableSelf();
        }
        return saved;
    }

    static void showIfNeeded(Activity activity) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        int seen = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("version", 0);
        if (seen != VERSION) open(activity);
    }

    static void open(Activity activity) {
        activity.startActivity(new Intent(activity, RoomAccessibilityActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP));
    }
}
