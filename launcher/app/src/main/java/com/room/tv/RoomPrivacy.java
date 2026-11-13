package com.room.tv;

import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.os.Build;
import org.json.JSONObject;

/** Reads Android's actual DNS connection; a saved preference is never treated as active filtering. */
final class RoomPrivacy {
    static final String DNS_SETTINGS = "android.settings.PRIVATE_DNS_SETTINGS";
    private RoomPrivacy() {}

    static String hostname(Context context) {
        try {
            JSONObject config = new JSONObject(context.getSharedPreferences(RoomNetwork.PREFS, Context.MODE_PRIVATE).getString("studio_config", "{}"));
            switch (config.optString("dnsMode", "off")) {
                case "standard": return "dns.adguard-dns.com";
                case "family": return "family.adguard-dns.com";
                case "custom": return config.optString("dnsHostname", "");
                default: return "";
            }
        } catch (Exception invalid) { return ""; }
    }

    static JSONObject status(Context context) throws Exception {
        boolean supported = Build.VERSION.SDK_INT >= 28, active = false;
        String hostname = "";
        if (supported) {
            ConnectivityManager manager = context.getSystemService(ConnectivityManager.class);
            LinkProperties properties = manager == null || manager.getActiveNetwork() == null ? null : manager.getLinkProperties(manager.getActiveNetwork());
            if (properties != null) {
                active = properties.isPrivateDnsActive();
                String value = properties.getPrivateDnsServerName();
                if (value != null) hostname = value.toLowerCase(java.util.Locale.ROOT).replaceAll("\\.$", "");
            }
        }
        android.content.ComponentName settings=new Intent(DNS_SETTINGS).resolveActivity(context.getPackageManager());
        boolean available=supported&&settings!=null&&!settings.getClassName().toLowerCase(java.util.Locale.ROOT).contains("stub");
        return new JSONObject().put("supported",supported).put("active",active).put("hostname",hostname).put("settingsAvailable",available);
    }
}
