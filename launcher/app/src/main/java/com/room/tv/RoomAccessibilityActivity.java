package com.room.tv;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** A real, optional disclosure flow, shown before any Room accessibility helper runs. */
public class RoomAccessibilityActivity extends Activity {
    private TextView status;

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout body = RoomUi.page(this);
        body.addView(RoomUi.text(this, "room.", 20, true));
        body.addView(RoomUi.text(this, "Optional remote button helpers", 28, true));
        body.addView(RoomUi.text(this,
                "Room uses Android accessibility services to make your remote’s Home, Inputs, Settings and configured app buttons work with Room.",
                17, false));
        body.addView(RoomUi.text(this,
                "When enabled, Room receives remote key events. Optional app-aware actions also use the foreground app and window identifiers. This information is processed on your TV; it is not sent to Room’s website or shared with other companies. Room does not read screen text.",
                17, false));
        body.addView(RoomUi.text(this,
                "These helpers are optional. You can use Room without them and turn them off at any time in Android’s Accessibility settings. Choosing Allow below records your consent, then opens Android settings where you choose which Room helpers to enable.",
                17, false));
        status = RoomUi.text(this, "", 14, false);
        body.addView(status);
        Button allow = RoomUi.button(this, "Allow and open Android settings", true);
        allow.setOnClickListener(v -> allow());
        body.addView(allow);
        Button decline = RoomUi.button(this, "Continue without helpers", false);
        decline.setOnClickListener(v -> decline());
        body.addView(decline);
        Button home = RoomUi.button(this, "Back to Room", false);
        home.setOnClickListener(v -> {
            if (!RoomAccessibilityConsent.allowed(this)) {
                decline();
            } else {
                finish();
            }
        });
        body.addView(home);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(body);
        setContentView(scroll);
        allow.requestFocus();
    }

    private void allow() {
        if (!RoomAccessibilityConsent.record(this, true)) {
            status.setText("Couldn’t save your choice. Please try again.");
            return;
        }
        try {
            startActivity(SystemSettings.intent(this, Settings.ACTION_ACCESSIBILITY_SETTINGS));
        } catch (ActivityNotFoundException | SecurityException unavailable) {
            status.setText("Accessibility settings are not available on this device. You can continue using Room without helpers.");
        }
    }

    private void decline() {
        if (RoomAccessibilityConsent.record(this, false)) finish();
        else status.setText("Couldn’t save your choice. Helpers have been stopped. Please try again.");
    }

    @Override protected void onResume() {
        super.onResume();
        if (status == null) return;
        if (!RoomAccessibilityConsent.allowed(this)) {
            status.setText("Helpers are off until you allow them here and enable them in Android settings.");
            return;
        }
        boolean home = false, input = false;
        AccessibilityManager manager = getSystemService(AccessibilityManager.class);
        if (manager != null) {
            for (AccessibilityServiceInfo service : manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)) {
                String id = service.getId();
                if (id == null) continue;
                home |= id.equals(getPackageName() + "/.HomeKeyService")
                        || id.equals(getPackageName() + "/" + HomeKeyService.class.getName());
                input |= id.equals(getPackageName() + "/.InputKeyService")
                        || id.equals(getPackageName() + "/" + InputKeyService.class.getName());
            }
        }
        status.setText("Home button helper: " + (home ? "On" : "Off")
                + "   ·   Input button helper: " + (input ? "On" : "Off"));
    }

    @Override public void onBackPressed() {
        // Leaving the initial disclosure is a refusal, not implicit consent.
        if (RoomAccessibilityConsent.allowed(this)) finish();
        else decline();
    }
}
