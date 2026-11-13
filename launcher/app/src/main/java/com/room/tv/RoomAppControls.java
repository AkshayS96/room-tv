package com.room.tv;

import android.content.*;
import android.content.pm.*;
import android.app.admin.DevicePolicyManager;
import android.view.inputmethod.InputMethodManager;
import android.view.inputmethod.InputMethodInfo;
import org.json.*;
import java.util.*;

/** Installed app controls. Inventory stays on the TV and is refreshed explicitly. */
final class RoomAppControls {
    interface Shell {String run(String command)throws Exception;}
    private final Context context;private final Shell shell;private final JSONArray suggestions;
    private JSONArray scanned=new JSONArray(),cached;private long cachedAt;
    RoomAppControls(Context context,Shell shell,JSONArray suggestions){this.context=context;this.shell=shell;this.suggestions=suggestions;}
    synchronized void invalidate(){cached=null;}
    void scan()throws Exception{JSONArray fresh=RoomAppPolicy.parse(shell.run(RoomAppPolicy.DUMP));if(fresh.length()==0)throw new IllegalArgumentException("The TV did not return an app inventory.");synchronized(this){scanned=fresh;cached=null;}}
    private Set<String> roles(){
        Set<String> result=new HashSet<>();PackageManager pm=context.getPackageManager();
        ComponentName home=RoomHomeChoice.current(context);if(home!=null)result.add(home.getPackageName());
        for(Intent intent:new Intent[]{new Intent(android.provider.Settings.ACTION_SETTINGS),new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)}){
            ResolveInfo info=pm.resolveActivity(intent,PackageManager.MATCH_DEFAULT_ONLY);if(info!=null&&info.activityInfo!=null)result.add(info.activityInfo.packageName);
        }
        try{InputMethodManager inputs=(InputMethodManager)context.getSystemService(Context.INPUT_METHOD_SERVICE);for(InputMethodInfo input:inputs.getInputMethodList())result.add(input.getPackageName());}catch(Exception ignored){}
        try{DevicePolicyManager admin=(DevicePolicyManager)context.getSystemService(Context.DEVICE_POLICY_SERVICE);List<ComponentName> admins=admin.getActiveAdmins();if(admins!=null)for(ComponentName name:admins)result.add(name.getPackageName());}catch(Exception ignored){}
        try{android.media.tv.TvInputManager inputs=(android.media.tv.TvInputManager)context.getSystemService(Context.TV_INPUT_SERVICE);for(android.media.tv.TvInputInfo input:inputs.getTvInputList())if(RoomAppPolicy.essentialInput(input.isPassthroughInput(),input.getServiceInfo().applicationInfo.uid))result.add(input.getServiceInfo().packageName);}catch(Exception ignored){}
        return result;
    }
    private JSONObject suggestion(String pkg)throws Exception{for(int i=0;i<suggestions.length();i++)if(pkg.equals(suggestions.getJSONObject(i).getString("package")))return suggestions.getJSONObject(i);return null;}
    private JSONObject describe(String pkg,JSONObject scanned,Set<String> roles,Set<String> launchable)throws Exception{
        PackageManager pm=context.getPackageManager();JSONObject data=scanned==null?new JSONObject().put("uid",-1).put("state",-1):new JSONObject(scanned.toString());
        String label=pkg;int category=-1;
        try{
            ApplicationInfo app=pm.getApplicationInfo(pkg,PackageManager.MATCH_DISABLED_COMPONENTS);
            label=pm.getApplicationLabel(app).toString();category=app.category;
            data.put("uid",app.uid).put("state",pm.getApplicationEnabledSetting(pkg)).put("systemApp",(app.flags&(ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0).put("persistent",(app.flags&ApplicationInfo.FLAG_PERSISTENT)!=0);
            try{PackageInfo info=pm.getPackageInfo(pkg,PackageManager.GET_PERMISSIONS);String[] permissions=info.requestedPermissions;int[] grants=info.requestedPermissionsFlags;if(permissions!=null&&grants!=null)for(int i=0;i<permissions.length;i++)if((grants[i]&PackageInfo.REQUESTED_PERMISSION_GRANTED)!=0&&RoomAppPolicy.criticalPermission(permissions[i]))data.put("critical",true);}catch(Exception ignored){}
        }catch(Exception absent){}
        JSONObject hint=suggestion(pkg);
        String reason=RoomAppPolicy.protection(pkg,data.optInt("uid",-1),data.optBoolean("persistent"),roles.contains(pkg),data.optBoolean("critical"),hint!=null,context.getPackageName());
        int state=data.optInt("state",-1);boolean protectedApp=!reason.isEmpty();
        return data.put("package",pkg).put("name",label.length()>100?label.substring(0,100):label).put("category",RoomAppPolicy.category(pkg,category,protectedApp)).put("protected",protectedApp).put("protectedReason",reason)
            .put("needsCare",data.optBoolean("critical")&&!protectedApp).put("launchable",launchable.contains(pkg)).put("detail",protectedApp?reason:hint!=null?hint.getString("detail"):data.optBoolean("systemApp")?"Preinstalled app":"Installed app")
            .put("recommended",hint!=null&&hint.optBoolean("recommended")).put("suggested",hint!=null).put("state",state).put("alreadyOff",state>=2).put("installed",state>=0).put("available",state>=0&&!protectedApp);
    }
    synchronized JSONArray inventory()throws Exception{
        long now=android.os.SystemClock.elapsedRealtime();if(cached!=null&&now-cachedAt<15000)return new JSONArray(cached.toString());
        Map<String,JSONObject> all=new LinkedHashMap<>();for(int i=0;i<scanned.length();i++){JSONObject app=scanned.getJSONObject(i);all.put(app.getString("package"),app);}
        PackageManager pm=context.getPackageManager();for(ApplicationInfo app:pm.getInstalledApplications(PackageManager.MATCH_DISABLED_COMPONENTS))all.putIfAbsent(app.packageName,null);
        Set<String> launchable=new HashSet<>();for(String category:new String[]{Intent.CATEGORY_LEANBACK_LAUNCHER,Intent.CATEGORY_LAUNCHER})for(ResolveInfo info:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(category),PackageManager.MATCH_DISABLED_COMPONENTS))if(info.activityInfo!=null)launchable.add(info.activityInfo.packageName);
        Set<String> roles=roles();List<JSONObject> sorted=new ArrayList<>();for(Map.Entry<String,JSONObject> entry:all.entrySet()){JSONObject item=describe(entry.getKey(),entry.getValue(),roles,launchable);if(item.optBoolean("installed"))sorted.add(item);}
        sorted.sort((a,b)->a.optString("name").compareToIgnoreCase(b.optString("name")));JSONArray list=new JSONArray();for(JSONObject app:sorted)list.put(app);cached=list;cachedAt=now;return new JSONArray(list.toString());
    }
    synchronized JSONObject app(String pkg)throws Exception{JSONArray list=inventory();for(int i=0;i<list.length();i++)if(pkg.equals(list.getJSONObject(i).getString("package")))return list.getJSONObject(i);return null;}
    int state(String pkg){
        if(!pkg.matches("[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+"))return -1;
        try{context.getPackageManager().getApplicationInfo(pkg,PackageManager.MATCH_DISABLED_COMPONENTS);return context.getPackageManager().getApplicationEnabledSetting(pkg);}catch(Exception hidden){
            try{JSONArray exact=RoomAppPolicy.parse(shell.run("dumpsys package "+pkg+" | grep -E 'Package \\[|userId=|appId=|pkgFlags=|flags=|User 0:'"));if(exact.length()>0)return exact.getJSONObject(0).getInt("state");}catch(Exception unavailable){}return -1;
        }
    }
    synchronized void changed(String pkg,int state)throws Exception{
        for(int i=0;i<scanned.length();i++)if(pkg.equals(scanned.getJSONObject(i).getString("package")))scanned.getJSONObject(i).put("state",state);
        cached=null;
    }
    void requireChange(String pkg,int target)throws Exception{
        if(!pkg.matches("[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+"))throw new IllegalArgumentException("Invalid app.");
        JSONObject known=app(pkg);if(known==null)throw new IllegalArgumentException("Refresh the installed app list.");
        JSONArray exact=RoomAppPolicy.parse(shell.run("dumpsys package "+pkg+" | grep -E 'Package \\[|userId=|appId=|pkgFlags=|flags=|User 0:|android.permission.(REBOOT|DEVICE_POWER|CONNECTIVITY_INTERNAL|NETWORK_STACK|NETWORK_SETTINGS|INJECT_EVENTS|MONITOR_INPUT)'"));
        if(exact.length()==0)throw new IllegalArgumentException("The TV could not verify this app.");
        JSONObject live=describe(pkg,exact.getJSONObject(0),roles(),known.optBoolean("launchable")?Collections.singleton(pkg):Collections.emptySet());
        if(live.getBoolean("protected")&&target>=2)throw new IllegalArgumentException(live.getString("protectedReason"));
    }
}
