package com.room.tv;

import android.content.Context;
import android.content.ComponentName;
import android.content.pm.ActivityInfo;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import org.json.*;
import java.io.File;
import java.util.*;
import java.util.concurrent.*;

/** One serialized action queue, shared by the editor and the TV recovery screen. */
final class RoomMaintenance {
    private final Context context; private final RoomLocalServer server; private final SharedPreferences prefs;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor();
    private JSONObject job = new JSONObject(); private boolean busy;
    final RoomThemes themes; final RoomCleanupEngine cleanup; final RoomAppControls apps; final RoomStorage storage;
    private volatile RoomAdbClient connection;
    private String accessMessage = "Enable cleanup access once to review and apply changes.";
    private long verifiedAt;
    interface Work { JSONObject run() throws Exception; }
    RoomMaintenance(Context context, RoomLocalServer server) {
        this.context = context; this.server = server; prefs = context.getSharedPreferences(RoomNetwork.PREFS, Context.MODE_PRIVATE); themes = new RoomThemes(context);
        JSONArray profile;
        try { profile = RoomCleanupProfiles.forDevice(Build.MODEL, Build.PRODUCT, Build.VERSION.SDK_INT, BuildConfig.DEBUG && packageState("app.roomtv.fixture") >= 0); }
        catch (Exception unavailable) { profile = new JSONArray(); }
        apps=new RoomAppControls(context,this::shell,profile);
        storage=new RoomStorage(context,server,this,this::shell);
        cleanup = new RoomCleanupEngine(new RoomCleanupEngine.Store() {
            public String get(String key, String fallback) { return prefs.getString(key, fallback); }
            public void put(String key, String value) throws Exception { if (!prefs.edit().putString(key, value).commit()) throw new Exception("TV storage is unavailable."); }
        }, new RoomCleanupEngine.Packages() {
            public int state(String pkg) { return apps.state(pkg); }
            public JSONArray inventory() throws Exception { return apps.inventory(); }
            public void set(String pkg, int state) throws Exception {
                if (!pkg.matches("[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+")) throw new IllegalArgumentException("Invalid app.");
                String action = state == 3 ? "disable-user" : state == 0 ? "default-state" : state == 1 ? "enable" : state == 2 ? "disable" : state == 4 ? "disable-until-used" : "";
                if (action.isEmpty()) throw new IllegalArgumentException("That change is unsupported.");
                apps.requireChange(pkg,state);
                shell("pm " + action + " --user 0 " + pkg);
                apps.changed(pkg,state);RoomNetwork.invalidate();server.requestDisplay();
            }
        }, profile, Build.MODEL + "/" + Build.PRODUCT + "/" + Build.VERSION.SDK_INT);
    }
    private int packageState(String pkg) {
        try { context.getPackageManager().getApplicationInfo(pkg, PackageManager.MATCH_DISABLED_COMPONENTS); return context.getPackageManager().getApplicationEnabledSetting(pkg); }
        catch (Exception absent) { return -1; }
    }
    String shell(String command) throws Exception {
        RoomAdbClient client = new RoomAdbClient(); connection = client;
        ScheduledFuture<?> timeout = timer.schedule(client::close, 95, TimeUnit.SECONDS);
        try {
            RoomAdbIdentity identity = RoomAdbIdentity.load(new File(context.getNoBackupFilesDir(), "room-adb"));
            List<String> hosts = new ArrayList<>(); hosts.add("127.0.0.1"); hosts.addAll(RoomLocalServer.addresses());
            String result = client.execute(hosts, identity, message -> message(message.contains("fingerprint") ? "Approve Room's debugging connection on the TV." : "Connecting to your TV’s cleanup service…"), command);
            synchronized (this) { verifiedAt = System.currentTimeMillis(); accessMessage = "Cleanup access is ready."; } return result;
        } catch (Exception failure) { synchronized (this) { verifiedAt = 0; accessMessage = "Enable Android debugging in TV settings, then retry cleanup access and approve Android's request."; } throw failure; }
        finally { timeout.cancel(false); client.close(); connection = null; }
    }
    synchronized void message(String text) { try { job.put("message", text); } catch (Exception ignored) {} }
    synchronized JSONObject currentJob() throws Exception { return new JSONObject(job.toString()); }
    synchronized JSONObject start(String kind, Work action) throws Exception {
        if (busy) throw new IllegalStateException("Another TV action is running. Wait for it to finish.");
        busy = true; String id = UUID.randomUUID().toString();
        job = new JSONObject().put("id", id).put("kind", kind).put("status", "running").put("message", "Working on your TV…").put("startedAt", System.currentTimeMillis());
        worker.execute(() -> {
            try { JSONObject result = action.run(); synchronized (this) { job.put("status", "succeeded").put("message", "Done. Your TV has confirmed the change.").put("result", result); } }
            catch (Exception failure) { synchronized (this) { try { job.put("status", "failed").put("message", failure.getMessage() == null ? "The TV could not complete this action." : failure.getMessage()); } catch (Exception ignored) {} } }
            finally { synchronized (this) { busy = false; try { job.put("finishedAt", System.currentTimeMillis()); } catch (Exception ignored) {} } }
        }); return currentJob();
    }
    JSONObject authorize() throws Exception { return start("access", () -> { apps.scan(); return new JSONObject().put("ready", true); }); }
    private static String shellArg(String value){return "'"+value.replace("'","'\\''")+"'";}
    private void restoreEnabledState(String target,int state)throws Exception{
        String action=state==0?"default-state":state==1?"enable":state==2?"disable":state==3?"disable-user":state==4?"disable-until-used":"";
        if(action.isEmpty())throw new IllegalArgumentException("Unsupported app state.");shell("pm "+action+" --user 0 "+shellArg(target));
    }
    private JSONObject changeHome(ComponentName target)throws Exception{
        target=RoomHomeChoice.require(context,target.flattenToString());
        PackageManager pm=context.getPackageManager();ActivityInfo info=pm.getActivityInfo(target,PackageManager.MATCH_DISABLED_COMPONENTS);
        ComponentName before=RoomHomeChoice.current(context);String component=target.flattenToString(),pkg=target.getPackageName();
        int packageState=pm.getApplicationEnabledSetting(pkg),componentState=pm.getComponentEnabledSetting(target);
        boolean packageChanged=false,componentChanged=false;
        if(pkg.equals(context.getPackageName()))RoomHomeChoice.rememberCurrent(context);
        try{
            if(!info.applicationInfo.enabled){packageChanged=true;shell("pm enable --user 0 "+shellArg(pkg));}
            if(!info.enabled){componentChanged=true;shell("pm enable --user 0 "+shellArg(component));}
            shell("cmd package set-home-activity "+shellArg(component));
            if(!target.equals(RoomHomeChoice.current(context)))throw new IllegalStateException("The TV did not change its Home screen.");
            RoomNetwork.invalidate();return RoomHomeChoice.status(context);
        }catch(Exception failure){
            try{if(before!=null&&target.equals(RoomHomeChoice.current(context)))shell("cmd package set-home-activity "+shellArg(before.flattenToString()));if(componentChanged)restoreEnabledState(component,componentState);if(packageChanged)restoreEnabledState(pkg,packageState);}
            catch(Exception rollback){throw new IllegalStateException("The switch could not finish. Check Home apps in TV settings.",failure);}
            throw failure;
        }
    }
    JSONObject setDefaultHome()throws Exception{return start("home",()->changeHome(new ComponentName(context,MainActivity.class)));}
    JSONObject switchHome(String id,boolean open)throws Exception{
        ComponentName target=RoomHomeChoice.require(context,id);
        return start("home",()->{JSONObject result=changeHome(target);if(open)new android.os.Handler(android.os.Looper.getMainLooper()).post(()->RoomHomeChoice.openCurrent(context));return result;});
    }
    synchronized boolean accessReady(){return verifiedAt>0;}
    JSONObject state() throws Exception {
        JSONObject result;
        synchronized(this){result=new JSONObject().put("model",Build.MODEL).put("accessReady",verifiedAt>0).put("verifiedAt",verifiedAt).put("accessMessage",accessMessage).put("job",currentJob());}
        return result.put("candidates",cleanup.candidates()).put("history",cleanup.history());
    }
    JSONObject recoverCleanup() throws Exception {
        JSONArray list = cleanup.history(); for (int i = list.length() - 1; i >= 0; i--) {
            JSONObject run = list.getJSONObject(i); if (!Arrays.asList("restored", "rolled_back").contains(run.getString("status"))) { String id = run.getString("id"); return start("restore", () -> cleanup.restore(id)); }
        } throw new IllegalArgumentException("There are no Room cleanup changes to restore.");
    }
    JSONObject applyTheme(JSONObject pack) throws Exception { return server.applyTheme(pack); }
    RoomLocalApi.Response handle(String method, String path, JSONObject input, String owner) {
        try {
            JSONObject result = null; int status = 200;
            if ((path.equals("/api/access/setup") || path.equals("/api/privacy/setup")) && method.equals("POST")) {
                Class<?> screen=path.equals("/api/access/setup")?RoomOptimizeActivity.class:RoomPrivacyActivity.class;
                server.openScreen(screen.asSubclass(android.app.Activity.class));
                return RoomLocalApi.json(200,new JSONObject().put("openedOnTV",true));
            }
            if (path.equals("/api/display/retry") && method.equals("POST")) {server.requestDisplay();return RoomLocalApi.json(202,new JSONObject().put("ok",true));}
            if (path.equals("/api/maintenance") && method.equals("GET")) result = state();
            else if(path.equals("/api/storage")&&method.equals("GET"))result=storage.status();
            else if(path.equals("/api/storage/scan")&&method.equals("POST")){result=new JSONObject().put("job",start("storage",()->storage.scan()));status=202;}
            else if(path.equals("/api/storage/access")&&method.equals("POST")){result=new JSONObject().put("job",start("storage",()->storage.allowUsage()));status=202;}
            else if(path.equals("/api/storage/cache")&&method.equals("POST")){result=new JSONObject().put("job",start("storage",()->storage.trimCache()));status=202;}
            else if(path.equals("/api/storage/app")&&method.equals("POST")){storage.appSettings(input.getString("package"));result=new JSONObject().put("openedOnTV",true);}
            else if(path.equals("/api/storage/room/plan")&&method.equals("POST"))result=new JSONObject().put("plan",storage.planRoom(owner));
            else if(path.equals("/api/storage/room/apply")&&method.equals("POST")){result=new JSONObject().put("job",start("storage",()->storage.removeRoom(input.getString("planId"),owner)));status=202;}
            else if(path.equals("/api/storage/files/list")&&method.equals("POST")){result=new JSONObject().put("job",start("files",()->new JSONObject().put("listing",storage.files.list(input.getString("root"),input.optString("path",""),input.optInt("offset",0),owner))));status=202;}
            else if(path.equals("/api/storage/files/plan")&&method.equals("POST"))result=new JSONObject().put("plan",storage.files.plan(input.getJSONArray("ids"),owner));
            else if(path.equals("/api/storage/files/apply")&&method.equals("POST")){result=new JSONObject().put("job",start("files",()->storage.files.remove(input.getString("planId"),owner)));status=202;}
            else if(path.equals("/api/home")&&method.equals("GET"))result=RoomHomeChoice.status(context);
            else if(path.equals("/api/home/select")&&method.equals("POST")){result=new JSONObject().put("job",switchHome(input.getString("id"),true));status=202;}
            else if(path.equals("/api/tv/controls")&&method.equals("GET"))result=new RoomTvControls(context).status();
            else if(path.equals("/api/tv/volume")&&method.equals("POST"))result=new RoomTvControls(context).volume(input);
            else if(path.equals("/api/tv/settings")&&method.equals("POST")){new RoomTvControls(context).open(input.getString("page"));result=new JSONObject().put("requested",true);}
            else if(path.equals("/api/apps/refresh")&&method.equals("POST")){result=new JSONObject().put("job",start("apps",()->{apps.scan();return new JSONObject().put("ready",true);}));status=202;}
            else if(path.equals("/api/apps/plan")&&method.equals("POST")){synchronized(this){if(busy)throw new IllegalStateException("Wait for the current action to finish.");if(!(input.opt("enabled") instanceof Boolean))throw new IllegalArgumentException("Choose enable or disable.");result=new JSONObject().put("plan",cleanup.planChange(input.getString("package"),input.getBoolean("enabled"),owner));}}
            else if(path.equals("/api/wallpapers/upload")&&method.equals("POST")){String data=input.getString("data"),name=input.optString("name","Photo");boolean imageOnly=input.optBoolean("imageOnly",false);result=new JSONObject().put("job",start("theme",()->imageOnly?new JSONObject().put("wallpaper",RoomWallpapers.upload(context,data)):new JSONObject().put("pack",themes.upload(data,name))));status=202;}
            else if(path.equals("/api/themes/album")&&method.equals("POST")){result=new JSONObject().put("job",start("theme",()->new JSONObject().put("pack",themes.album(input))));status=202;}
            else if (path.equals("/api/access/enable") && method.equals("POST")) { result = new JSONObject().put("job", authorize()); status = 202; }
            else if (path.equals("/api/cleanup/plan") && method.equals("POST")) { synchronized (this) { if (busy) throw new IllegalStateException("Wait for the current action to finish."); result = new JSONObject().put("plan", cleanup.plan(input.getJSONArray("packages"), owner)); } }
            else if (path.equals("/api/cleanup/apply") && method.equals("POST")) { String id = input.getString("planId"); result = new JSONObject().put("job", start("cleanup", () -> cleanup.apply(id, owner))); status = 202; }
            else if (path.startsWith("/api/cleanup/history/")) {
                String id = path.substring("/api/cleanup/history/".length()); if (!id.matches("[a-f0-9-]{36}")) throw new IllegalArgumentException("Invalid cleanup record.");
                if (method.equals("POST")) { result = new JSONObject().put("job", start("restore", () -> cleanup.restore(id))); status = 202; }
                else if (method.equals("DELETE")) { synchronized (this) { if (busy) throw new IllegalStateException("Wait for the current action to finish."); cleanup.delete(id); result = new JSONObject().put("ok", true); } }
            }
            else if (path.equals("/api/themes") && method.equals("GET")) {themes.refreshInBackground();result = new JSONObject().put("catalog",themes.catalog()).put("catalogRefreshing",themes.refreshing()).put("catalogUpdatedAt",themes.updatedAt()).put("installed",themes.installed());}
            
            else if (path.equals("/api/themes/install") && method.equals("POST")) {String id=input.getString("id");result=new JSONObject().put("job",start("theme",()->new JSONObject().put("pack",themes.fromLibrary(id))));status=202;}
            else if (path.equals("/api/themes/import") && method.equals("POST")) {JSONObject pack=RoomThemeSpec.validate(input.getJSONObject("pack"));result=new JSONObject().put("job",start("theme",()->new JSONObject().put("pack",themes.install(pack,"Imported file"))));status=202;}
            else if (path.equals("/api/themes/download") && method.equals("POST")) { String url = input.getString("url"); result = new JSONObject().put("job", start("theme", () -> new JSONObject().put("pack", themes.download(url)))); status = 202; }
            else if (path.startsWith("/api/themes/") && method.equals("DELETE")) { themes.remove(path.substring("/api/themes/".length()), server.configuration()); result = new JSONObject().put("ok", true); }
            if (result == null) return null;
            return RoomLocalApi.json(status, result);
        } catch (IllegalStateException conflict) { return RoomLocalApi.error(409, conflict.getMessage()); }
        catch (IllegalArgumentException | JSONException invalid) { return RoomLocalApi.error(400, invalid.getMessage()); }
        catch (Exception unavailable) { return RoomLocalApi.error(500, unavailable.getMessage() == null ? "The TV could not complete this action." : unavailable.getMessage()); }
    }
}
