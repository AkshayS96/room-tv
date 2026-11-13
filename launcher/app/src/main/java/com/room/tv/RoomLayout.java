package com.room.tv;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONObject;

/** Translate the authoritative layout in memory. Rendering never rewrites a config file. */
final class RoomLayout {
    private static String cachedSource;
    private static JSONObject cachedOverlay;
    private RoomLayout() {}
    static String[] palette(JSONObject config) throws Exception {
        JSONObject pack=config.optJSONObject("themePack");
        if(pack!=null){org.json.JSONArray p=pack.getJSONArray("colors");return new String[]{p.getString(0),p.getString(1),p.getString(2)};}
        switch(config.optString("theme","midnight")){
            case "aurora":return new String[]{"#103c3d","#16394b","#0b1728"};
            case "dusk":return new String[]{"#573b4b","#34324d","#16182d"};
            case "forest":return new String[]{"#243b32","#172c26","#0c1916"};
            default:return new String[]{"#101c2c","#14283c","#080f19"};
        }
    }
    static JSONObject translate(JSONObject config) throws Exception {
        JSONObject pack=config.optJSONObject("themePack");
        return new JSONObject().put("dock_row",pack==null||!pack.optString("layout","dock").equals("grid")).put("dock_title",pack==null||pack.optString("layout","dock").equals("dock")).put("dock_band",pack==null||!pack.optString("dockStyle","glass").equals("none")).put("icon_only_buttons",pack!=null&&pack.optBoolean("iconOnlyHeader",false)).put("icon_only_inputs",pack!=null&&pack.optBoolean("iconOnlyHeader",false)).put("background_color",palette(config)[0]).put("sky_intensity",0)
            .put("ambient_glow",pack!=null&&pack.getBoolean("glow")).put("dock_opacity",pack==null?100:pack.getInt("dockOpacity"))
            .put("wallpaper",false).put("dock_apps",config.getJSONArray("dockApps")).put("library_apps",config.getJSONArray("dockApps"))
            .put("hidden_apps",config.getJSONArray("hiddenApps")).put("columns",config.getInt("columns"))
            .put("greeting_name",config.getString("greeting")).put("show_greeting",config.getBoolean("showGreeting"))
            .put("show_stats",config.getBoolean("showStats")).put("clock_format",config.getString("clockFormat"))
            .put("advanced_effects",false).put("reduced_motion",config.getBoolean("reducedMotion")).put("app_library",false)
            .put("show_home_settings_shortcut",false).put("launcher_settings_button",false).put("always_show_names",false)
            .put("fill_dock",config.getJSONArray("dockApps").length()==0);
    }
    static synchronized JSONObject overlay(Context context,JSONObject legacy) {
        try{
            String raw=context.getSharedPreferences(RoomNetwork.PREFS,Context.MODE_PRIVATE).getString("studio_config","{}");
            if(!raw.equals(cachedSource)){cachedOverlay=translate(RoomLocalApi.validateConfig(new JSONObject(raw)));cachedSource=raw;}
            JSONObject result=legacy==null?new JSONObject():new JSONObject(legacy.toString());
            java.util.Iterator<String> keys=cachedOverlay.keys();while(keys.hasNext()){String key=keys.next();result.put(key,cachedOverlay.get(key));}
            RoomParents parents=RoomLocalServer.get(context).parents;
            if(parents.active()){
                org.json.JSONArray selected=parents.policy().getJSONArray("apps"),dock=new org.json.JSONArray();
                for(int i=0;i<Math.min(selected.length(),result.getInt("columns"));i++)dock.put(selected.getString(i));
                result.put("dock_apps",dock).put("library_apps",selected).put("hidden_apps",new org.json.JSONArray()).put("fill_dock",true).put("top_bar_apps",new org.json.JSONArray());
            }
            // Exact firmware defaults; no assumptions about another manufacturer's input app or remote.
            if(android.os.Build.MODEL.equals("MiTV-AXSO0") && android.os.Build.PRODUCT.equals("dangal"))result.put("key_filter",false).put("live_tv_package","com.android.tv");
            return result;
        }catch(Exception invalid){android.util.Log.e("Room","Could not read saved layout",invalid);return legacy;}
    }
    static void clearNativeOverrides(Context context,boolean arrangementChanged) {
        SharedPreferences prefs=context.getSharedPreferences(Config.SETTINGS_NAME,Context.MODE_PRIVATE);
        SharedPreferences.Editor edit=null;
        for(String key:new String[]{"columns",Config.CLOCK_FORMAT_KEY,Config.DOCK_OPACITY_KEY,Config.WALLPAPER_CHOICE_KEY})if(prefs.contains(key)){if(edit==null)edit=prefs.edit();edit.remove(key);}
        if(edit!=null)edit.apply();
        if(arrangementChanged)new java.io.File(context.getFilesDir(),Order.FILE_NAME).delete();
    }
}
