package com.room.tv;

import android.content.*;
import android.app.AppOpsManager;
import android.app.usage.StorageStats;
import android.app.usage.StorageStatsManager;
import android.os.*;
import android.os.storage.StorageManager;
import org.json.*;
import java.io.*;
import java.util.*;

/** Storage work is explicit and runs on the maintenance worker, never the Home render path. */
final class RoomStorage {
    private final Context context;private final RoomLocalServer server;private final RoomMaintenance maintenance;
    final RoomFiles files;
    private volatile JSONArray appSizes=new JSONArray(),volumes=new JSONArray();private volatile long scannedAt;
    private JSONObject roomPlan;
    RoomStorage(Context context,RoomLocalServer server,RoomMaintenance maintenance,RoomFiles.Shell shell){this.context=context;this.server=server;this.maintenance=maintenance;files=new RoomFiles(shell,System::currentTimeMillis);}
    private boolean usageAllowed(){try{AppOpsManager ops=(AppOpsManager)context.getSystemService(Context.APP_OPS_SERVICE);return ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,android.os.Process.myUid(),context.getPackageName())==AppOpsManager.MODE_ALLOWED;}catch(Exception unavailable){return false;}}
    private static JSONObject space(File file)throws Exception{StatFs fs=new StatFs(file.getPath());return new JSONObject().put("total",fs.getTotalBytes()).put("free",fs.getAvailableBytes());}
    JSONObject status()throws Exception{
        JSONObject result=space(Environment.getDataDirectory()).put("usageAllowed",usageAllowed()).put("apps",new JSONArray(appSizes.toString())).put("scannedAt",scannedAt).put("accessReady",maintenance.accessReady());
        JSONArray roots=new JSONArray();for(int i=0;i<volumes.length();i++){JSONObject root=new JSONObject(volumes.getJSONObject(i).toString());try{root.put("space",space(new File(RoomFiles.base(root.getString("id")))));}catch(Exception unplugged){}roots.put(root);}
        return result.put("roots",roots).put("room",roomUsage());
    }
    JSONObject scan()throws Exception{
        volumes=files.roots();JSONArray inventory=maintenance.apps.inventory();List<JSONObject> sizes=new ArrayList<>();
        if(usageAllowed()){
            StorageStatsManager stats=(StorageStatsManager)context.getSystemService(Context.STORAGE_STATS_SERVICE);
            for(int i=0;i<inventory.length();i++){JSONObject app=inventory.getJSONObject(i);try{StorageStats size=stats.queryStatsForPackage(StorageManager.UUID_DEFAULT,app.getString("package"),android.os.Process.myUserHandle());sizes.add(new JSONObject().put("package",app.getString("package")).put("name",app.getString("name")).put("appBytes",size.getAppBytes()).put("dataBytes",size.getDataBytes()).put("cacheBytes",size.getCacheBytes()).put("total",size.getAppBytes()+size.getDataBytes()).put("protected",app.optBoolean("protected")));}catch(Exception unavailable){}}
        }
        sizes.sort((a,b)->Long.compare(b.optLong("total"),a.optLong("total")));appSizes=new JSONArray(sizes);scannedAt=System.currentTimeMillis();return new JSONObject().put("storage",status());
    }
    JSONObject allowUsage()throws Exception{maintenance.shell("appops set "+context.getPackageName()+" GET_USAGE_STATS allow");if(!usageAllowed())throw new IllegalArgumentException("Open Usage Access in TV settings to allow storage details.");return scan();}
    JSONObject trimCache()throws Exception{
        StatFs before=new StatFs(Environment.getDataDirectory().getPath());long available=before.getAvailableBytes(),target=Math.min(before.getTotalBytes(),available+256L*1024*1024);
        String output=maintenance.shell("pm trim-caches "+target+" internal");if(output.contains("Error:")||output.contains("Exception")||output.contains("Failure"))throw new IllegalArgumentException("This TV could not clear temporary cache.");
        long now=new StatFs(Environment.getDataDirectory().getPath()).getAvailableBytes();return new JSONObject().put("freeIncrease",Math.max(0,now-available)).put("free",now);
    }
    private static long bytes(File file){if(file==null||!file.exists())return 0;if(file.isFile())return file.length();long total=0;File[] children=file.listFiles();if(children!=null)for(File child:children)if(!java.nio.file.Files.isSymbolicLink(child.toPath()))total+=bytes(child);return total;}
    private Set<String> keptWallpapers()throws Exception{
        Set<String> result=new HashSet<>();keep(server.configuration().optJSONObject("themePack"),result);JSONArray packs=maintenance.themes.installed();for(int i=0;i<packs.length();i++)keep(packs.getJSONObject(i).getJSONObject("pack"),result);return result;
    }
    private void keep(JSONObject pack,Set<String> result)throws Exception{if(pack==null)return;if(pack.has("wallpapers")){JSONArray refs=pack.getJSONArray("wallpapers");for(int i=0;i<refs.length();i++)result.add(RoomWallpapers.file(context,refs.getString(i)).getName());}else if(pack.has("wallpaper"))result.add(RoomWallpapers.file(context,pack.getString("wallpaper")).getName());}
    private List<File> unused()throws Exception{
        Set<String> keep=keptWallpapers();File[] all=new File(context.getFilesDir(),"room-wallpapers").listFiles();List<File> unused=new ArrayList<>();if(all!=null)for(File file:all)if(file.isFile()&&!java.nio.file.Files.isSymbolicLink(file.toPath())&&!keep.contains(file.getName()))unused.add(file);return unused;
    }
    private JSONObject roomUsage()throws Exception{
        long unused=0;List<File> files=unused();for(File file:files)unused+=file.length();return new JSONObject().put("wallpaperBytes",bytes(new File(context.getFilesDir(),"room-wallpapers"))).put("unusedBytes",unused).put("unusedCount",files.size()).put("themes",maintenance.themes.installed());
    }
    synchronized JSONObject planRoom(String owner)throws Exception{
        JSONArray list=new JSONArray();long bytes=0;for(File file:unused()){list.put(new JSONObject().put("name",file.getName()).put("bytes",file.length()).put("modified",file.lastModified()));bytes+=file.length();}
        if(list.length()==0)throw new IllegalArgumentException("There are no unused Room photos to remove.");
        roomPlan=new JSONObject().put("id",UUID.randomUUID().toString()).put("owner",owner).put("expires",System.currentTimeMillis()+300000).put("files",list);return new JSONObject().put("id",roomPlan.getString("id")).put("count",list.length()).put("bytes",bytes);
    }
    JSONObject removeRoom(String id,String owner)throws Exception{
        JSONObject plan;synchronized(this){if(roomPlan==null||!id.equals(roomPlan.optString("id"))||!owner.equals(roomPlan.optString("owner"))||roomPlan.optLong("expires")<System.currentTimeMillis())throw new IllegalArgumentException("Review unused photos again.");plan=roomPlan;roomPlan=null;}
        long removed=0;int count=0;synchronized(server){synchronized(maintenance.themes){synchronized(RoomWallpapers.class){Set<String> allowed=new HashSet<>();for(File file:unused())allowed.add(file.getName());JSONArray list=plan.getJSONArray("files");for(int i=0;i<list.length();i++){JSONObject item=list.getJSONObject(i);File file=new File(new File(context.getFilesDir(),"room-wallpapers"),item.getString("name"));if(allowed.contains(file.getName())&&file.length()==item.getLong("bytes")&&file.lastModified()==item.getLong("modified")&&file.delete()){removed+=item.getLong("bytes");count++;}}}}}
        return new JSONObject().put("deleted",count).put("bytes",removed);
    }
    void appSettings(String pkg)throws Exception{
        if(!pkg.matches("[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+")||maintenance.apps.app(pkg)==null)throw new IllegalArgumentException("Choose an installed app.");Intent intent=SystemSettings.appInfo(context,pkg);if(intent==null)throw new IllegalArgumentException("Open app storage in your TV settings.");server.openSettings(intent);
    }
}
