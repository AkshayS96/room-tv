package com.room.tv;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.LinkedHashMap;
import java.util.Map;

/** Shared local preferences and the launchable app list. No remote backend transport. */
final class RoomNetwork {
    static final String PREFS = "room_connection";
    private RoomNetwork() {}
    private static JSONArray cached;
    private static long cachedAt;
    static synchronized void invalidate() { cached = null; }
    static synchronized JSONArray apps(Context context) throws Exception {
        if (cached != null && android.os.SystemClock.elapsedRealtime() - cachedAt < 30000) return cached;
        Map<String, String> unique = new LinkedHashMap<>();
        java.util.Set<String> onHome = new java.util.HashSet<>(LibraryApps.load(context));
        for (String category : new String[]{Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER}) {
            Intent intent = new Intent(Intent.ACTION_MAIN).addCategory(category);
            for (ResolveInfo info : context.getPackageManager().queryIntentActivities(intent, 0)) {
                String pkg = info.activityInfo.packageName;
                if (pkg.equals(context.getPackageName()) && !info.activityInfo.name.equals(RoomConnectActivity.class.getName())) continue;
                if (category.equals(Intent.CATEGORY_LEANBACK_LAUNCHER)) onHome.add(pkg);
                String label = info.loadLabel(context.getPackageManager()).toString();
                unique.put(pkg, label.length() > 100 ? label.substring(0, 100) : label);
            }
        }
        JSONArray result = new JSONArray();
        java.util.List<Map.Entry<String,String>> sorted = new java.util.ArrayList<>(unique.entrySet());
        sorted.sort((a,b) -> a.getValue().compareToIgnoreCase(b.getValue()));
        for (Map.Entry<String, String> entry : sorted) {
            if (result.length() >= 250) break;
            result.put(new JSONObject().put("package", entry.getKey()).put("label", entry.getValue()).put("artwork", "/artwork/"+entry.getKey()+".png?v="+BuildConfig.VERSION_CODE).put("onHome",onHome.contains(entry.getKey())));
        }
        cached = result; cachedAt = android.os.SystemClock.elapsedRealtime();
        return result;
    }

}
