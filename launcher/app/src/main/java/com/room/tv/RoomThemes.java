package com.room.tv;

import android.content.Context;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

final class RoomThemes {
    private final Context context;
    private JSONArray online=new JSONArray();
    private volatile boolean refreshing;private long lastAttempt;private volatile long updatedAt;
    RoomThemes(Context context) { this.context = context;try{online=new JSONArray(context.getSharedPreferences(RoomNetwork.PREFS,Context.MODE_PRIVATE).getString("public_theme_catalog","[]"));}catch(Exception ignored){} }
    synchronized JSONArray catalog() throws Exception {
        JSONArray bundled;try(InputStream in=context.getAssets().open("studio/theme-catalog.json")){bundled=new JSONObject(read(in,24576)).getJSONArray("themes");}
        Map<String,JSONObject> all=new LinkedHashMap<>();for(int i=0;i<bundled.length();i++){JSONObject pack=bundled.getJSONObject(i);all.put(pack.getString("id"),pack);}for(int i=0;i<online.length();i++){JSONObject pack=online.getJSONObject(i);all.put(pack.getString("id"),pack);}return new JSONArray(all.values());
    }
    boolean refreshing(){return refreshing;}
    long updatedAt(){return updatedAt;}
    String catalogSource(){return BuildConfig.PUBLIC_THEME_API_URL;}
    synchronized void refreshInBackground(){
        long now=System.currentTimeMillis();if(BuildConfig.PUBLIC_THEME_API_URL.isEmpty()||refreshing||now-lastAttempt<300000)return;refreshing=true;lastAttempt=now;
        Thread worker=new Thread(()->{try{refreshCatalog();}catch(Exception unavailable){android.util.Log.i("Room","Public themes unavailable; using cached themes.");}finally{refreshing=false;}},"room-public-themes");worker.setPriority(Thread.MIN_PRIORITY);worker.start();
    }
    private void refreshCatalog()throws Exception{
        URI uri=RoomThemeSource.catalog();if(uri==null)return;
        HttpURLConnection connection=(HttpURLConnection)uri.toURL().openConnection();JSONArray validated=new JSONArray();
        try{connection.setInstanceFollowRedirects(false);connection.setConnectTimeout(5000);connection.setReadTimeout(8000);connection.setRequestProperty("Accept","application/json");
            if(connection.getResponseCode()!=200||connection.getContentLengthLong()>131072)throw new IllegalArgumentException("The public theme API is unavailable.");
            JSONObject root;try(InputStream in=connection.getInputStream()){root=new JSONObject(read(in,131072));}if(root.getInt("version")!=1)throw new IllegalArgumentException("Use a version 1 Room catalog.");JSONArray list=root.getJSONArray("themes");if(list.length()>64)throw new IllegalArgumentException("A catalog can list up to 64 themes.");Set<String> seen=new HashSet<>();
            for(int i=0;i<list.length();i++){JSONObject entry=new JSONObject(list.getJSONObject(i).toString());entry.remove("downloadUrl");entry.remove("previewUrl");if(entry.has("wallpaper"))entry.put("wallpaper",RoomThemeSource.bundledImage(entry.getString("wallpaper")));if(entry.has("wallpapers")){JSONArray images=entry.getJSONArray("wallpapers");for(int frame=0;frame<images.length();frame++)images.put(frame,RoomThemeSource.bundledImage(images.getString(frame)));}
                JSONObject pack=RoomThemeSpec.validate(entry);if(!seen.add(pack.getString("id")))throw new IllegalArgumentException("Duplicate public theme IDs.");validated.put(pack);}
        }finally{connection.disconnect();}
        if(!context.getSharedPreferences(RoomNetwork.PREFS,Context.MODE_PRIVATE).edit().putString("public_theme_catalog",validated.toString()).commit())throw new Exception("Could not cache public themes.");
        synchronized(this){online=validated;updatedAt=System.currentTimeMillis();}
    }
    JSONArray installed() throws Exception { return new JSONArray(context.getSharedPreferences(RoomNetwork.PREFS, Context.MODE_PRIVATE).getString("installed_themes", "[]")); }
    synchronized JSONObject install(JSONObject input, String source) throws Exception {
        JSONObject pack = RoomThemeSpec.validate(input); JSONArray list = installed(), next = new JSONArray();
        for (int i = 0; i < list.length(); i++) if (!list.getJSONObject(i).getJSONObject("pack").getString("id").equals(pack.getString("id"))) next.put(list.getJSONObject(i));
        if (next.length() >= 32) throw new IllegalArgumentException("Remove a theme before adding another. This TV can keep 32 downloaded themes.");
        RoomWallpapers.prepare(context, pack);
        next.put(new JSONObject().put("pack", pack).put("installedAt", System.currentTimeMillis()).put("source", source));
        if (!context.getSharedPreferences(RoomNetwork.PREFS, Context.MODE_PRIVATE).edit().putString("installed_themes", next.toString()).commit()) throw new Exception("Could not keep the theme on this TV."); return pack;
    }
    JSONObject fromLibrary(String id) throws Exception {
        JSONArray list = catalog(); for (int i = 0; i < list.length(); i++) if (id.equals(list.getJSONObject(i).getString("id"))) return install(list.getJSONObject(i), "Room library");
        throw new IllegalArgumentException("That theme is not in the library.");
    }
    synchronized JSONObject upload(String data,String name)throws Exception{
        if(name.trim().isEmpty()||name.length()>40||java.util.regex.Pattern.compile("[\\x00-\\x1f]").matcher(name).find())throw new IllegalArgumentException("Give this wallpaper a name up to 40 characters.");
        if(installed().length()>=32)throw new IllegalArgumentException("Remove a theme before uploading another wallpaper.");
        String reference=RoomWallpapers.upload(context,data);
        JSONObject pack=new JSONObject().put("version",1).put("id","photo-"+reference.substring(7,23)).put("name",name.trim()).put("description","Your photo, stored on this TV.").put("colors",new JSONArray().put("#101c2c").put("#14283c").put("#080f19")).put("glow",false).put("dockOpacity",70).put("wallpaper",reference);
        return install(pack,"Your upload");
    }
    synchronized JSONObject album(JSONObject input)throws Exception{
        JSONObject pack=new JSONObject().put("version",1).put("id","album-"+UUID.randomUUID().toString().replace("-","").substring(0,16)).put("name",input.getString("name")).put("description","").put("colors",new JSONArray().put("#101c2c").put("#14283c").put("#080f19")).put("glow",false).put("dockOpacity",70).put("wallpapers",input.getJSONArray("wallpapers")).put("wallpaperInterval",input.get("wallpaperInterval"));
        return RoomThemeSpec.validate(pack);
    }
    JSONObject download(String address) throws Exception {
        URI uri = new URI(address);
        if (address.length() > 2048 || uri.getHost() == null || uri.getRawUserInfo() != null || uri.getRawQuery() != null || uri.getRawFragment() != null || uri.getPath() == null || !uri.getPath().endsWith(".json")) throw new IllegalArgumentException("Use a direct JSON theme link without credentials or a query.");
        boolean https = "https".equalsIgnoreCase(uri.getScheme()), local = false;
        for (InetAddress resolved : InetAddress.getAllByName(uri.getHost())) {
            if (resolved.isLoopbackAddress() || resolved.isLinkLocalAddress() || resolved.isAnyLocalAddress() || resolved.isMulticastAddress()) throw new IllegalArgumentException("That theme address is unavailable.");
            local |= resolved.isSiteLocalAddress();
        }
        if (!https && !(BuildConfig.DEBUG && "http".equals(uri.getScheme()) && local && uri.getHost().matches("[0-9.]+"))) throw new IllegalArgumentException("Use HTTPS for theme downloads. Local debug builds also accept a private network IP.");
        if (!BuildConfig.DEBUG && local) throw new IllegalArgumentException("Use a public HTTPS theme source.");
        HttpURLConnection connection = (HttpURLConnection) uri.toURL().openConnection();
        try {
            connection.setInstanceFollowRedirects(false); connection.setConnectTimeout(5000); connection.setReadTimeout(8000); connection.setRequestProperty("Accept", "application/json");
            if (connection.getResponseCode() != 200 || connection.getContentLengthLong() > 24576) throw new IllegalArgumentException("The theme link did not return a small JSON theme. Redirects are not followed.");
            try (InputStream in = connection.getInputStream()) { return install(new JSONObject(read(in, 24576)), "Downloaded theme"); }
        } finally { connection.disconnect(); }
    }
    synchronized void remove(String id, JSONObject config) throws Exception {
        JSONObject active = config.optJSONObject("themePack"); if (active != null && id.equals(active.getString("id"))) throw new IllegalArgumentException("Choose another theme before removing this one.");
        JSONArray list = installed(), next = new JSONArray(); for (int i = 0; i < list.length(); i++) if (!id.equals(list.getJSONObject(i).getJSONObject("pack").getString("id"))) next.put(list.getJSONObject(i));
        if (!context.getSharedPreferences(RoomNetwork.PREFS, Context.MODE_PRIVATE).edit().putString("installed_themes", next.toString()).commit()) throw new Exception("Could not remove the theme.");
    }
    static String read(InputStream in, int maximum) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream(); byte[] buffer = new byte[4096]; int count;
        while ((count = in.read(buffer)) != -1) { if (out.size() + count > maximum) throw new IOException("The theme file is too large."); out.write(buffer, 0, count); } return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }
}
