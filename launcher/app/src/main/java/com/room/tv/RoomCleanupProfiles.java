package com.room.tv;

import org.json.*;

final class RoomCleanupProfiles {
    static JSONArray forDevice(String model, String product, int sdk, boolean fixture) throws Exception {
        JSONArray list = new JSONArray();
        if ("MiTV-AXSO0".equals(model) && "dangal".equals(product) && sdk == 28) {
            add(list, "com.miui.tv.analytics", "Xiaomi analytics", "Usage reporting", true);
            add(list, "com.xiaomi.statistic", "Xiaomi statistics", "Usage reporting", true);
            add(list, "com.google.android.feedback", "Feedback reports", "Optional reporting", true);
            add(list, "com.google.android.tv.bugreportsender", "TV bug reports", "Optional reporting", true);
            add(list, "com.xm.webcontent", "Xiaomi promotional content", "Promotions", true);
            add(list, "com.xiaomi.floatingframe", "Xiaomi floating promotions", "Promotions", true);
            add(list, "com.google.android.tvrecommendations", "Google TV recommendations", "Recommendation rows", false);
            add(list, "com.mitv.tvhome.atv", "PatchWall", "Optional Xiaomi home and content app", false);
        }
        if (fixture) add(list, "app.roomtv.fixture", "Temporary integration app", "Development fixture", false);
        return list;
    }
    private static void add(JSONArray list, String pkg, String name, String detail, boolean recommended) throws Exception {
        list.put(new JSONObject().put("package", pkg).put("name", name).put("detail", detail).put("recommended", recommended));
    }
}
