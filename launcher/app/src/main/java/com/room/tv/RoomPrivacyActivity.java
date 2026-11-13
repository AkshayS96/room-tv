package com.room.tv;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import org.json.JSONObject;

/** A truthful setup screen: no shell commands and no silent changes to Android's DNS settings. */
public class RoomPrivacyActivity extends Activity {
    private TextView connection;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if(RoomParentUi.guard(this))return;
        LinearLayout content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(55), dp(25), dp(55), dp(25));
        content.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{Color.rgb(24,48,41), Color.rgb(12,24,29)}));
        TextView brand = text("room.  /  Ads & privacy", 26); brand.setTypeface(null, Typeface.BOLD); content.addView(brand);
        content.addView(text("An ad free home, with room for more protection.", 18));
        content.addView(text("Room’s home screen has no ads or sponsored tiles. Optional DNS filtering can reduce ad and tracking domains in other apps. It cannot reliably remove YouTube or Prime Video ads.", 13));
        String hostname = RoomPrivacy.hostname(this);
        if (hostname.isEmpty()) {
            content.addView(text("No DNS preference selected in Room. Choose Ads & trackers, Family filtering or your own provider in the browser editor first. This does not mean existing TV or router filtering is turned off.", 14));
        } else {
            content.addView(text("PROVIDER HOSTNAME TO ENTER IN PRIVATE DNS", 11));
            TextView provider = text(hostname, 23); provider.setTextIsSelectable(true); content.addView(provider);
            content.addView(text("Your TV will send DNS queries to this provider after you finish setup. Standard and family presets use AdGuard, a third party DNS service. This is a one time change in Android’s network settings; Room cannot silently apply it.", 13));
            Button copy = button("Copy provider hostname");
            copy.setOnClickListener(v -> {
                ClipboardManager clipboard = getSystemService(ClipboardManager.class);
                if (clipboard != null) { clipboard.setPrimaryClip(ClipData.newPlainText("DNS provider hostname", hostname)); copy.setText("Copied provider hostname"); }
            }); content.addView(copy);
        }
        boolean available=false;try{available=RoomPrivacy.status(this).getBoolean("settingsAvailable");}catch(Exception ignored){}
        Button open = button("Open Private DNS settings");
        open.setOnClickListener(v -> {
            try { startActivity(new Intent(RoomPrivacy.DNS_SETTINGS)); }
            catch (Exception unavailable) { new android.app.AlertDialog.Builder(this).setMessage("This TV does not expose Private DNS settings. Use Setup instructions in the browser editor for router setup.").setPositiveButton("OK",null).show(); }
        }); if(available)content.addView(open);else content.addView(text("This TV has no Private DNS menu. Open Setup instructions in the browser editor to configure filtering on your router.",16));
        if(available)content.addView(text("Select Private DNS provider hostname, enter the hostname, and save. To undo the change, select Automatic in the same settings.", 13));
        Button network = button("Open network settings");
        network.setOnClickListener(v -> {
            try { startActivity(SystemSettings.intent(this,Settings.ACTION_WIFI_SETTINGS)); }
            catch (Exception unavailable) { try { startActivity(new Intent(Settings.ACTION_SETTINGS)); } catch (Exception ignored) { connection.setText("Open your TV’s network settings using the remote."); } }
        }); content.addView(network);
        connection = text("Checking Android’s DNS connection…", 13); content.addView(connection);
        content.addView(text("Family DNS filters domains; it does not block app launches or replace a supervised kids profile. Room cannot verify filtering configured on your router, and some apps use their own DNS.", 12));
        Button home = button("Back to Room"); home.setOnClickListener(v -> finish()); content.addView(home);
        ScrollView scroll = new ScrollView(this); scroll.addView(content); setContentView(scroll);
    }
    @Override public void onResume() {
        super.onResume();
        if(connection==null)return;
        try {
            JSONObject status = RoomPrivacy.status(this);
            if (!status.getBoolean("supported")) connection.setText("This TV’s Android version cannot report Private DNS. Router-level filtering may still be available.");
            else if (status.getBoolean("active")) connection.setText("Android reports an active encrypted DNS connection" + (status.getString("hostname").isEmpty() ? " in automatic mode." : " to " + status.getString("hostname") + ".") + " This reports the connection, not a count of blocked ads.");
            else connection.setText("Android reports no active Private DNS connection. Complete setup above, or check your network if the provider cannot connect. Router filtering is not checked here.");
        } catch (Exception unavailable) { connection.setText("Could not read the DNS connection. Room has not changed your network settings."); }
    }
    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private TextView text(String value, int size) { TextView view = new TextView(this); view.setText(value); view.setTextSize(size); view.setTextColor(Color.rgb(219,232,220)); view.setPadding(0, dp(7), 0, dp(7)); return view; }
    private Button button(String value) { Button view = new Button(this); view.setText(value); view.setTextSize(13); view.setAllCaps(false); return view; }
}
