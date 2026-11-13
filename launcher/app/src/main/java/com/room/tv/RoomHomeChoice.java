package com.room.tv;
import android.app.Activity;
import android.content.*;
import android.content.pm.*;
import android.os.Build;
import android.provider.Settings;
import org.json.*;
import java.util.*;

final class RoomHomeChoice {
    private static final String PREVIOUS="previous_home_component";
    static ComponentName current(Context context){
        ResolveInfo home=context.getPackageManager().resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),PackageManager.MATCH_DEFAULT_ONLY);
        return home==null||home.activityInfo==null?null:new ComponentName(home.activityInfo.packageName,home.activityInfo.name);
    }
    static boolean selected(Context context){ComponentName home=current(context);return home!=null&&context.getPackageName().equals(home.getPackageName());}
    static List<ResolveInfo> candidates(Context context){
        List<ResolveInfo> result=new ArrayList<>();Set<String> seen=new HashSet<>();
        for(ResolveInfo info:context.getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),PackageManager.MATCH_DISABLED_COMPONENTS)){
            ActivityInfo a=info.activityInfo;if(a==null||!a.exported||a.permission!=null&&!a.permission.isEmpty())continue;
            String name=a.name.toLowerCase(Locale.ROOT),pkg=a.packageName.toLowerCase(Locale.ROOT);
            if(pkg.equals("android")||pkg.contains("setupwizard")||pkg.contains("setupwraith")||pkg.contains("provision")||name.contains("fallbackhome")||name.contains("resolveractivity")||name.contains("recoveryactivity")||name.contains("stub"))continue;
            ComponentName c=new ComponentName(a.packageName,a.name);if(seen.add(c.flattenToString()))result.add(info);
        }
        return result;
    }
    static ComponentName require(Context context,String id){
        if(id.length()>400)throw new IllegalArgumentException("Choose an installed Home app.");
        ComponentName target=ComponentName.unflattenFromString(id);
        if(target==null||!target.getPackageName().matches("[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+")||!target.getClassName().matches("[a-zA-Z_$][a-zA-Z0-9_.$]*"))throw new IllegalArgumentException("Choose an installed Home app.");
        for(ResolveInfo r:candidates(context))if(target.equals(new ComponentName(r.activityInfo.packageName,r.activityInfo.name)))return target;
        throw new IllegalArgumentException("That app cannot be used as a Home screen.");
    }
    static void rememberCurrent(Context context){
        ComponentName home=current(context);if(home==null||context.getPackageName().equals(home.getPackageName()))return;
        try{require(context,home.flattenToString());context.getSharedPreferences(RoomNetwork.PREFS,Context.MODE_PRIVATE).edit().putString(PREVIOUS,home.flattenToString()).commit();}catch(IllegalArgumentException ignored){}
    }
    static JSONObject status(Context context)throws Exception{
        ComponentName current=current(context);String previous=context.getSharedPreferences(RoomNetwork.PREFS,Context.MODE_PRIVATE).getString(PREVIOUS,"");JSONArray choices=new JSONArray();String currentName="Not selected";
        for(ResolveInfo r:candidates(context)){
            ActivityInfo a=r.activityInfo;ComponentName c=new ComponentName(a.packageName,a.name);String label=r.loadLabel(context.getPackageManager()).toString();boolean active=c.equals(current);if(active)currentName=label;
            choices.put(new JSONObject().put("id",c.flattenToString()).put("name",label).put("current",active).put("previous",c.flattenToString().equals(previous)).put("system",(a.applicationInfo.flags&ApplicationInfo.FLAG_SYSTEM)!=0).put("enabled",a.enabled&&a.applicationInfo.enabled));
        }
        return new JSONObject().put("currentName",currentName).put("current",current==null?"":current.flattenToString()).put("choices",choices);
    }
    static void openCurrent(Context context){ComponentName home=current(context);if(home!=null)context.startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setComponent(home).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP));}
    static boolean openPicker(Activity activity){
        try{
            if(Build.VERSION.SDK_INT>=29){android.app.role.RoleManager roles=activity.getSystemService(android.app.role.RoleManager.class);if(roles!=null&&roles.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME)){activity.startActivityForResult(roles.createRequestRoleIntent(android.app.role.RoleManager.ROLE_HOME),481);return true;}}
            Intent intent=new Intent(Settings.ACTION_HOME_SETTINGS);ResolveInfo result=activity.getPackageManager().resolveActivity(intent,PackageManager.MATCH_DEFAULT_ONLY);
            if(result!=null&&result.activityInfo!=null&&!result.activityInfo.name.toLowerCase(Locale.ROOT).contains("stub")){activity.startActivity(intent);return true;}
        }catch(Exception unavailable){}
        return false;
    }
}
