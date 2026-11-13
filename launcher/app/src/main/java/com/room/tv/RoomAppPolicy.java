package com.room.tv;

import java.util.*;
import java.util.regex.*;
import org.json.*;

/** Model-independent app inventory parsing and essential-service protection. */
final class RoomAppPolicy {
    static final String DUMP="dumpsys package packages | grep -E 'Package \\[|userId=|appId=|pkgFlags=|flags=|User 0:|android.permission.(REBOOT|DEVICE_POWER|CONNECTIVITY_INTERNAL|NETWORK_STACK|NETWORK_SETTINGS|INJECT_EVENTS|MONITOR_INPUT)'";
    private static final Pattern PACKAGE=Pattern.compile("^\\s*Package \\[([A-Za-z][A-Za-z0-9_]*(?:\\.[A-Za-z0-9_]+)*)\\].*");
    private static final Pattern UID=Pattern.compile("^\\s*(?:userId|appId)=(\\+?[0-9]+).*");
    private static final Pattern STATE=Pattern.compile("\\benabled=([0-4])\\b");
    private static final String[] CORE={"android","com.android.systemui","com.android.settings","com.android.tv.settings","com.android.providers.settings","com.android.providers.media","com.android.providers.downloads","com.android.providers.tv","com.android.externalstorage","com.android.documentsui","com.google.android.documentsui","com.android.webview","com.google.android.webview","com.google.android.trichromelibrary","com.android.captiveportallogin","com.google.android.captiveportallogin","com.android.proxyhandler","com.android.ext.services","com.google.android.ext.services","com.android.ext.shared","com.google.android.ext.shared","com.android.permissioncontroller","com.google.android.permissioncontroller","com.android.packageinstaller","com.google.android.packageinstaller","com.android.networkstack","com.google.android.networkstack","com.android.bluetooth","com.android.wifi","com.android.shell","com.android.certinstaller","com.google.android.gms","com.google.android.gsf","com.google.android.tv.remote.service","com.google.android.apps.mediashell"};
    private static final String[] CRITICAL={"android.permission.REBOOT","android.permission.DEVICE_POWER","android.permission.CONNECTIVITY_INTERNAL","android.permission.NETWORK_STACK","android.permission.NETWORK_SETTINGS","android.permission.INJECT_EVENTS","android.permission.MONITOR_INPUT"};
    static JSONArray parse(String raw)throws Exception{
        if(raw==null||raw.length()>262144)throw new IllegalArgumentException("App inventory is too large.");
        LinkedHashMap<String,JSONObject> apps=new LinkedHashMap<>();JSONObject current=null;
        for(String line:raw.split("\\n")){
            Matcher pkg=PACKAGE.matcher(line);
            if(pkg.matches()){
                String name=pkg.group(1);if(apps.containsKey(name)){current=null;continue;}
                if(apps.size()>=1000)throw new IllegalArgumentException("Too many installed apps.");
                current=new JSONObject().put("package",name).put("uid",-1).put("state",-1).put("systemApp",false).put("persistent",false).put("critical",false);apps.put(name,current);continue;
            }
            if(current==null)continue;
            Matcher uid=UID.matcher(line);if(uid.matches())current.put("uid",Integer.parseInt(uid.group(1)));
            if(line.trim().startsWith("pkgFlags=")||line.trim().startsWith("flags=")){
                current.put("systemApp",Pattern.compile("\\b(?:SYSTEM|UPDATED_SYSTEM_APP)\\b").matcher(line).find());
                current.put("persistent",Pattern.compile("\\bPERSISTENT\\b").matcher(line).find());
            }
            if(line.trim().startsWith("User 0:")){
                Matcher state=STATE.matcher(line);if(!line.contains("installed=false")&&state.find())current.put("state",Integer.parseInt(state.group(1)));
            }
            for(String permission:CRITICAL)if(line.trim().startsWith(permission)&&line.contains("granted=true"))current.put("critical",true);
        }
        JSONArray result=new JSONArray();for(JSONObject app:apps.values())if(app.getInt("state")>=0)result.put(app);return result;
    }
    static String protection(String pkg,int uid,boolean persistent,boolean role,boolean critical,boolean suggested,String ownPackage){
        if(pkg.equals(ownPackage))return "Room keeps the editor and recovery available.";
        for(String core:CORE)if(pkg.equals(core)||pkg.startsWith(core+"."))return "Essential Android or TV service.";
        if(role)return "Used by the current Home screen, Settings, a physical TV input, the keyboard or device administration.";
        if(persistent)return "Persistent TV system service.";
        if(uid<0)return "App details are unavailable. Refresh the app list.";
        if(!suggested&&uid%100000<10000)return "Controls an essential system, network, power or input function.";
        if(Pattern.compile("(^|\\.)(?:ota|fota|updater|systemupdate|firmwareupdate|softwareupdate)(?:\\.|$)",Pattern.CASE_INSENSITIVE).matcher(pkg).find())return "Keeps TV updates available.";
        return "";
    }
    static boolean essentialInput(boolean passthrough,int uid){return passthrough||uid>=0&&uid%100000<10000;}
    static boolean criticalPermission(String permission){for(String known:CRITICAL)if(known.equals(permission))return true;return false;}
    static String category(String pkg,int category,boolean protectedApp){
        if(protectedApp)return "System";
        if(category==0)return "Games";
        if(category==1)return "Music";
        if(category==2)return "Video";
        if(category==3)return "Photos";
        if(category==4)return "Social";
        if(category==5)return "News";
        if(category==6||category==7)return "Tools";
        if(Arrays.asList("com.netflix.ninja","com.google.android.youtube.tv","com.amazon.amazonvideo.livingroom","in.startv.hotstar","com.disney.disneyplus","com.graymatrix.did","com.mitv.tvhome.mitvplus","com.google.android.videos").contains(pkg))return "Video";
        if(Arrays.asList("com.spotify.tv.android","com.google.android.youtube.tvmusic").contains(pkg))return "Music";
        return "Unknown";
    }
}
