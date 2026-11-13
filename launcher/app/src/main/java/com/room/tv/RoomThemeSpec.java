package com.room.tv;

import org.json.*;
import java.util.*;

/** Declarative themes only: no scripts or native code; optional static wallpaper. */
final class RoomThemeSpec {
    static JSONObject validate(JSONObject input) throws Exception {
        Set<String> allowed = new HashSet<>(Arrays.asList("version", "id", "name", "description", "colors", "glow", "dockOpacity", "wallpaper", "wallpapers", "wallpaperInterval", "layout", "font", "dockStyle", "iconOnlyHeader"));
        Iterator<String> keys = input.keys(); while (keys.hasNext()) if (!allowed.contains(keys.next())) throw new IllegalArgumentException("This theme contains unsupported features.");
        Object version = input.opt("version");
        if (!(version instanceof Number) || ((Number) version).doubleValue() != 1) throw new IllegalArgumentException("Use a version 1 Room theme.");
        String id = string(input, "id", 40), name = string(input, "name", 40), description = string(input, "description", 140);
        if (!id.matches("[a-z][a-z0-9-]{2,39}") || name.trim().isEmpty()) throw new IllegalArgumentException("The theme name is invalid.");
        Object colors = input.opt("colors"); if (!(colors instanceof JSONArray) || ((JSONArray) colors).length() != 3) throw new IllegalArgumentException("A theme needs three colors.");
        JSONArray normalized = new JSONArray(); for (int i = 0; i < 3; i++) {
            Object color = ((JSONArray) colors).get(i); if (!(color instanceof String) || !((String) color).matches("#[0-9a-fA-F]{6}")) throw new IllegalArgumentException("Use six-digit hex colors.");
            normalized.put(((String) color).toLowerCase(Locale.ROOT));
        }
        Object glow = input.opt("glow"), opacity = input.opt("dockOpacity");
        if (!(glow instanceof Boolean) || !(opacity instanceof Number) || ((Number) opacity).doubleValue() != ((Number) opacity).intValue() || ((Number) opacity).intValue() < 30 || ((Number) opacity).intValue() > 100) throw new IllegalArgumentException("The theme surface settings are invalid.");
        JSONObject result = new JSONObject();
        if(input.has("wallpaper"))result.put("wallpaper",wallpaper(string(input,"wallpaper",1024)));
        if(input.has("wallpapers")){
            if(!(input.get("wallpapers") instanceof JSONArray))throw new IllegalArgumentException("Choose a photo album.");
            JSONArray source=input.getJSONArray("wallpapers"),frames=new JSONArray();Set<String> seen=new HashSet<>();
            if(source.length()<1||source.length()>12)throw new IllegalArgumentException("An album can contain 1 to 12 photos.");
            for(int i=0;i<source.length();i++){Object value=source.get(i);if(!(value instanceof String))throw new IllegalArgumentException("Choose valid photos.");String image=wallpaper((String)value);if(!seen.add(image))throw new IllegalArgumentException("Choose each photo once.");frames.put(image);}
            Object interval=input.has("wallpaperInterval")?input.get("wallpaperInterval"):300;
            if(!(interval instanceof Number)||((Number)interval).doubleValue()!=((Number)interval).intValue()||((Number)interval).intValue()<30||((Number)interval).intValue()>3600)throw new IllegalArgumentException("Choose a photo interval between 30 seconds and an hour.");
            if(result.has("wallpaper")&&!result.getString("wallpaper").equals(frames.getString(0)))throw new IllegalArgumentException("The album cover must be its first photo.");
            result.put("wallpaper",frames.getString(0)).put("wallpapers",frames).put("wallpaperInterval",interval);
        }else if(input.has("wallpaperInterval"))throw new IllegalArgumentException("Choose photos before setting an interval.");
        for(String key:new String[]{"layout","font","dockStyle"})if(input.has(key)){
            String value=string(input,key,16);List<String> choices=key.equals("layout")?Arrays.asList("dock","grid","minimal"):key.equals("font")?Arrays.asList("rounded","clean","serif"):Arrays.asList("glass","none");
            if(!choices.contains(value))throw new IllegalArgumentException("Choose a supported theme style.");result.put(key,value);
        }
        if(input.has("iconOnlyHeader")){if(!(input.get("iconOnlyHeader") instanceof Boolean))throw new IllegalArgumentException("Choose a header style.");result.put("iconOnlyHeader",input.getBoolean("iconOnlyHeader"));}
        return result.put("version", 1).put("id", id).put("name", name.trim()).put("description", description).put("colors", normalized).put("glow", glow).put("dockOpacity", ((Number) opacity).intValue());
    }
    static int frameIndex(JSONObject pack,long now){if(pack==null||!pack.has("wallpapers"))return 0;JSONArray frames=pack.optJSONArray("wallpapers");return frames==null||frames.length()==0?0:(int)Math.floorMod(Math.floorDiv(now,pack.optLong("wallpaperInterval",300)*1000),frames.length());}
    static JSONObject frame(JSONObject pack,int index)throws Exception{
        if(pack==null||!pack.has("wallpapers"))return pack;
        JSONArray frames=pack.getJSONArray("wallpapers");if(index<0||index>=frames.length())throw new IllegalArgumentException("Photo not found.");
        JSONObject result=new JSONObject(pack.toString());result.put("wallpaper",frames.getString(index));result.remove("wallpapers");result.remove("wallpaperInterval");return result;
    }
    private static String wallpaper(String value)throws Exception{
        if(value.length()>1024)throw new IllegalArgumentException("The image address is too long.");
        if(Arrays.asList("alpine","dunes").contains(value)||value.matches("upload:[a-f0-9]{64}"))return value;
        java.net.URI uri=new java.net.URI(value);
        boolean local="http".equals(uri.getScheme())&&uri.getHost()!=null&&uri.getHost().matches("(?:10\\..*|192\\.168\\..*|172\\.(?:1[6-9]|2[0-9]|3[01])\\..*)");
        if(!("https".equals(uri.getScheme())||local)||uri.getHost()==null||uri.getRawUserInfo()!=null||uri.getRawQuery()!=null||uri.getRawFragment()!=null||uri.getPath()==null||!uri.getPath().matches("(?i).*\\.(jpg|jpeg|png|webp)"))throw new IllegalArgumentException("Use a direct HTTPS wallpaper image.");
        return value;
    }
    private static String string(JSONObject input, String key, int max) throws Exception {
        Object value = input.opt(key); if (!(value instanceof String) || ((String) value).length() > max || java.util.regex.Pattern.compile("[\\x00-\\x1f]").matcher((String) value).find()) throw new IllegalArgumentException("The theme text is invalid."); return (String) value;
    }
}
