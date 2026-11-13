package com.room.tv;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import org.json.JSONObject;
import org.json.JSONArray;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.Inet4Address;
import java.net.NetworkInterface;
import java.util.*;

/** Local editor lives in the launcher process. Discovery uses local multicast only. */
final class RoomLocalServer {
    private static RoomLocalServer instance;
    private final Context context;
    private final SharedPreferences prefs;
    private final Handler main = new Handler(Looper.getMainLooper());
    final RoomLocalApi api;
    private volatile RoomMaintenance maintenance;
    private final RoomState state;
    final RoomParents parents;
    final RoomDiscovery discovery;
    private final java.util.concurrent.ExecutorService lifecycle=java.util.concurrent.Executors.newSingleThreadExecutor(r -> {Thread t=new Thread(r,"room-server-start");t.setPriority(Thread.MIN_PRIORITY);return t;});
    private volatile boolean starting;
    RoomMaintenance maintenance(){RoomMaintenance result=maintenance;if(result==null)synchronized(this){if(maintenance==null)maintenance=new RoomMaintenance(context,this);result=maintenance;}return result;}
    void startAsync(){if(http!=null||starting||!enabled())return;starting=true;lifecycle.execute(()->{try{start();}finally{starting=false;}});}
    void requestDisplay(){main.post(()->{Runnable current=listener;if(current!=null)current.run();});}
    void displayResult(long revision,String failure){
        if(prefs.getLong("applied_revision",0)==revision&&prefs.getString("apply_error","").equals(failure==null?"":failure))return;
        SharedPreferences.Editor editor=prefs.edit().putString("apply_error",failure==null?"":failure);
        if(failure==null)editor.putLong("applied_revision",revision);else editor.putLong("applied_revision",Math.min(prefs.getLong("applied_revision",0),Math.max(0,revision-1)));
        editor.apply();
    }
    private volatile RoomHttpServer http;
    private Runnable listener;
    private java.lang.ref.WeakReference<android.app.Activity> home=new java.lang.ref.WeakReference<>(null);
    void attachHome(android.app.Activity activity){home=new java.lang.ref.WeakReference<>(activity);}
    void detachHome(android.app.Activity activity){if(home.get()==activity)home.clear();}
    void openSettings(android.content.Intent intent){main.post(()->{android.app.Activity activity=home.get();try{if(activity!=null&&!activity.isDestroyed()&&!activity.isFinishing()){intent.removeFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);activity.startActivity(intent);}else context.startActivity(intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));}catch(Exception failure){android.util.Log.w("Room","Could not open TV settings",failure);}});}
    void openScreen(Class<? extends android.app.Activity> screen)throws Exception{
        java.util.concurrent.FutureTask<Void> launch=new java.util.concurrent.FutureTask<>(()->{
            android.content.Intent intent=new android.content.Intent(context,screen);android.app.Activity activity=home.get();
            if(activity!=null&&!activity.isDestroyed()&&!activity.isFinishing())activity.startActivity(intent);
            else context.startActivity(intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK|android.content.Intent.FLAG_ACTIVITY_MULTIPLE_TASK));
            return null;
        });
        main.post(launch);
        try{launch.get(5,java.util.concurrent.TimeUnit.SECONDS);}catch(java.util.concurrent.ExecutionException failure){throw new Exception("Could not open setup on the TV.",failure.getCause());}
    }
    private volatile String error = "";
    private volatile String focusedApp = "";
    void focus(String pkg) { focusedApp = pkg == null ? "" : pkg; }
    private final Map<String, byte[]> assets = new java.util.concurrent.ConcurrentHashMap<>();
    static synchronized RoomLocalServer get(Context context) {
        if (instance == null) instance = new RoomLocalServer(context.getApplicationContext());
        return instance;
    }
    private RoomLocalServer(Context context) {
        this.context = context; prefs = context.getSharedPreferences(RoomNetwork.PREFS, Context.MODE_PRIVATE);
        discovery=new RoomDiscovery(context,this,prefs);
        if(prefs.contains("layout_history")&&prefs.edit().remove("layout_history").commit())android.util.Log.i("Room","Removed previous layout history");
        parents=new RoomParents(new RoomParents.Store(){public String get(String key,String fallback){return prefs.getString(key,fallback);}public void put(String key,String value)throws Exception{String before=prefs.getString(key,null);if(!prefs.edit().putString(key,value).commit()){SharedPreferences.Editor rollback=prefs.edit();if(before==null)rollback.remove(key);else rollback.putString(key,before);rollback.commit();throw new Exception("Could not save parent settings.");}}},System::currentTimeMillis);
        api = new RoomLocalApi(new RoomLocalApi.Store() {
            public String get(String key, String fallback) { return prefs.getString(key, fallback); }
            public void put(String key, String value) throws Exception { if (!prefs.edit().putString(key, value).commit()) throw new Exception("Storage unavailable"); }
            public boolean allowsHost(String host) { return allowedHost(host); }
            public boolean allowsDiscoveryOrigin(String origin){return discovery.enabled()&&RoomDiscoveryOrigin.allows(origin,RoomDiscovery.website(),BuildConfig.ALLOW_LOCAL_THEME_API);}
            public JSONObject discovery()throws Exception{return new JSONObject().put("type","room-tv").put("version",1).put("id",discovery.id()).put("name",prefs.getString("local_name",Build.MODEL)).put("localAddress",discovery.localUrl()).put("peers",discovery.peers());}
            public RoomLocalApi.Response authorize(String method,String path,Map<String,String> headers){
                if(!parents.canWrite(method,path,headers.getOrDefault("x-room-parent","")))return RoomLocalApi.error(423,"Unlock parent access before making changes.");
                return null;
            }
            public JSONObject device() throws Exception { return RoomLocalServer.this.device(); }
            public void saveLayout(JSONObject config, long revision) throws Exception { saveConfiguration(config, revision - 1); }
            public RoomLocalApi.Response actionWithHeaders(String method, String path, JSONObject input, String owner,Map<String,String> headers)throws Exception {
                if(path.startsWith("/api/parents/")){try{return parentAction(method,path,input,headers.getOrDefault("x-room-parent",""));}catch(IllegalArgumentException invalid){return RoomLocalApi.error(400,invalid.getMessage());}}
                if(path.equals("/api/access/setup")||path.equals("/api/privacy/setup"))RoomParentUi.accept(context,headers.getOrDefault("x-room-parent",""));
                return maintenance().handle(method, path, input, owner);
            }

        });
        state=new RoomState(new RoomState.Store(){
            public String get(String key,String fallback){return prefs.getString(key,fallback);}
            public boolean commit(Map<String,String> values){
                Map<String,String> before=new HashMap<>();SharedPreferences.Editor edit=prefs.edit();
                for(Map.Entry<String,String> value:values.entrySet()){before.put(value.getKey(),prefs.getString(value.getKey(),null));edit.putString(value.getKey(),value.getValue());}
                if(edit.commit())return true;
                SharedPreferences.Editor rollback=prefs.edit();for(Map.Entry<String,String> value:before.entrySet())if(value.getValue()==null)rollback.remove(value.getKey());else rollback.putString(value.getKey(),value.getValue());rollback.commit();return false;
            }
        });
    }
    JSONObject configuration() throws Exception { return state.configuration(); }
    private RoomLocalApi.Response parentAction(String method,String path,JSONObject input,String token)throws Exception{
        if(path.equals("/api/parents/status")&&method.equals("GET"))return RoomLocalApi.json(200,parents.status(token));
        if(path.equals("/api/parents/unlock")&&method.equals("POST"))return RoomLocalApi.json(200,new JSONObject().put("token",parents.unlock(input.getString("pin"))));
        if(path.equals("/api/parents/pin")&&method.equals("POST")){parents.setPin(input.getString("pin"));return RoomLocalApi.json(200,new JSONObject().put("token",parents.unlock(input.getString("pin"))));}
        if(path.equals("/api/parents/lock")&&method.equals("POST")){parents.lock(token);return RoomLocalApi.json(200,parents.status(""));}
        if(path.equals("/api/parents/pin")&&method.equals("DELETE")){parents.removePin();requestDisplay();return RoomLocalApi.json(200,parents.status(""));}
        if(path.equals("/api/parents/policy")&&method.equals("POST")){
            Set<String> available=new HashSet<>();JSONArray apps=RoomNetwork.apps(context);for(int i=0;i<apps.length();i++){String pkg=apps.getJSONObject(i).getString("package");if(!pkg.equals(context.getPackageName())&&!pkg.equals("com.android.tv.settings"))available.add(pkg);}
            parents.savePolicy(input,available);requestDisplay();return RoomLocalApi.json(200,parents.status(token));
        }
        return RoomLocalApi.error(404,"That parent action is unavailable.");
    }
    long revision() { return state.revision(); }
    JSONObject device() throws Exception {
        long now = System.currentTimeMillis();
        return new JSONObject().put("id", "local").put("name", prefs.getString("local_name", Build.MODEL))
                .put("editorVersion",BuildConfig.VERSION_CODE).put("config", configuration()).put("revision", revision()).put("appliedRevision", prefs.getLong("applied_revision", 0))
                .put("kids",parents.policy())
                .put("applyError",prefs.getString("apply_error","")).put("focusedApp", focusedApp).put("apps", RoomNetwork.apps(context)).put("lastSeen", now).put("privacy", RoomPrivacy.status(context)).put("privacySeen", now);
    }
    synchronized void saveConfiguration(JSONObject input, long expected) throws Exception {
        JSONObject config=RoomLocalApi.validateConfig(input),before=configuration();
        RoomWallpapers.verifyReady(context,config.optJSONObject("themePack"));
        if(!state.save(config,expected))return;
        boolean arrangementChanged=!config.getJSONArray("dockApps").toString().equals(before.getJSONArray("dockApps").toString())||!config.getJSONArray("hiddenApps").toString().equals(before.getJSONArray("hiddenApps").toString());
        RoomLayout.clearNativeOverrides(context,arrangementChanged);
        prefs.edit().putString("apply_error","").apply();
        requestDisplay();
    }
    synchronized JSONObject applyTheme(JSONObject pack) throws Exception {
        JSONObject config = configuration(); config.put("themePack", pack == null ? JSONObject.NULL : RoomThemeSpec.validate(pack));
        saveConfiguration(config, revision()); return new JSONObject().put("device", device());
    }
    synchronized void start() {
        if (http != null) return;
        if (!prefs.getBoolean("local_server_enabled", true)) return;
        try {
            for (int port = 4317; port <= 4327; port++) {
                try { http = new RoomHttpServer(port, this::handle); error = ""; discovery.start(); return; }
                catch (java.net.BindException busy) { if (port == 4327) throw busy; }
            }
        } catch (Exception unavailable) { error = "Room could not start its local editor. Check the TV network and try again."; }
    }
    synchronized void setEnabled(boolean enabled) {
        prefs.edit().putBoolean("local_server_enabled", enabled).apply();
        if (!enabled) { discovery.stop(); if (http != null) http.close(); http = null; }
        else startAsync();
    }
    boolean enabled() { return prefs.getBoolean("local_server_enabled", true); }
    boolean running() { return http != null; }
    String error() { return error; }
    void listen(Runnable value) { listener = value; }
    void unlisten(Runnable value) { if (listener == value) listener = null; }
    static List<String> addresses() {
        List<String> values = new ArrayList<>();
        try { for (NetworkInterface network : Collections.list(NetworkInterface.getNetworkInterfaces())) {
            if (!network.isUp() || network.isLoopback()) continue;
            for (java.net.InetAddress address : Collections.list(network.getInetAddresses())) if (address instanceof Inet4Address && address.isSiteLocalAddress()) values.add(address.getHostAddress());
        } } catch (Exception ignored) {}
        return values;
    }
    String address() { List<String> addresses = addresses(); return http == null || addresses.isEmpty() ? "" : "http://" + addresses.get(0) + ":" + http.port(); }
    private boolean allowedHost(String host) {
        if (http == null) return false;
        for (String address : addresses()) if (host.equals(address + ":" + http.port())) return true;
        return host.equals("127.0.0.1:" + http.port())||(!discovery.host().isEmpty()&&host.equals(discovery.host()+":"+http.port()));
    }
    private RoomLocalApi.Response handle(String method, String path, Map<String, String> headers, String body, String ip) throws Exception {
        if (!allowedHost(headers.getOrDefault("host", ""))) return RoomLocalApi.error(403, "Use the TV's local address.");
        if (path.startsWith("/api/")) return api.handle(method, path, headers, body, ip);
        if (!method.equals("GET") && !method.equals("HEAD")) return RoomLocalApi.error(405, "Use GET.");
        if (path.matches("/artwork/[a-zA-Z][a-zA-Z0-9_]*(?:\\.[a-zA-Z0-9_]+)+\\.png")) {
            try {
                String pkg=path.substring("/artwork/".length(),path.length()-4);byte[] bytes=RoomArtwork.get(context,pkg);
                Map<String,String> imageHeaders=new HashMap<>();imageHeaders.put("Content-Type","image/png");imageHeaders.put("Cache-Control","public, max-age=300");
                return new RoomLocalApi.Response(200,bytes,imageHeaders);
            }catch(Exception absent){return RoomLocalApi.error(404,"App artwork unavailable.");}
        }
        String file = path.equals("/") || path.equals("/pair") ? "index.html" : path.startsWith("/") ? path.substring(1) : "";
        java.util.regex.Matcher photo=java.util.regex.Pattern.compile("/wallpapers/theme/([a-z][a-z0-9-]{2,39})(?:/([0-9]{1,2}))?\\.jpg").matcher(path);
        if(photo.matches()){
            String id=photo.group(1);int frame=photo.group(2)==null?0:Integer.parseInt(photo.group(2));JSONObject pack=configuration().optJSONObject("themePack");
            if (pack == null || !id.equals(pack.optString("id"))) { pack = null; JSONArray installed = maintenance().themes.installed(); for (int i=0;i<installed.length();i++) if(id.equals(installed.getJSONObject(i).getJSONObject("pack").getString("id"))) pack=installed.getJSONObject(i).getJSONObject("pack"); }
            if (pack == null || !pack.has("wallpaper")) return RoomLocalApi.error(404,"Wallpaper unavailable.");
            pack=RoomThemeSpec.frame(pack,frame);
            try (InputStream in=RoomWallpapers.open(context,pack); ByteArrayOutputStream out=new ByteArrayOutputStream()) {
                byte[] buffer=new byte[8192];int count;while((count=in.read(buffer))!=-1){if(out.size()+count>2097152)throw new Exception("Image too large");out.write(buffer,0,count);}
                Map<String,String> imageHeaders=new HashMap<>();String source=pack.optString("wallpaper").toLowerCase(java.util.Locale.ROOT);imageHeaders.put("Content-Type",source.endsWith(".png")?"image/png":source.endsWith(".webp")?"image/webp":"image/jpeg");imageHeaders.put("Cache-Control","no-cache");
                return new RoomLocalApi.Response(200,out.toByteArray(),imageHeaders);
            }
        }
        if (!Arrays.asList("wallpapers/alpine.jpg", "wallpapers/dunes.jpg", "index.html", "editor.js", "editor.css", "fonts/outfit.ttf", "fonts/LICENSE.txt", "editor.js.LICENSE.txt", "favicon.svg", "favicon.ico", "apple-touch-icon.png").contains(file)) return RoomLocalApi.error(404, "Not found.");
        boolean gzip = headers.getOrDefault("accept-encoding", "").matches(".*\\bgzip\\b.*") && (file.endsWith(".js") || file.endsWith(".css") || file.endsWith(".ttf"));
        String asset = file + (gzip ? ".gz" : "");
        byte[] data = assets.get(asset);
        if (data == null) {
            try (InputStream in = context.getAssets().open("studio/" + asset); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[8192]; int count; while ((count = in.read(buffer)) != -1) { if (out.size() + count > 2 * 1024 * 1024) throw new Exception("Asset too large"); out.write(buffer, 0, count); } data = out.toByteArray();
            }
            assets.put(asset, data);
        }
        // Assets are text except for the local font; preserve all bytes unchanged.
        RoomLocalApi.Response response = new RoomLocalApi.Response(200, "");
        response.headers.put("Content-Type", file.endsWith(".svg")?"image/svg+xml":file.endsWith(".ico")?"image/x-icon":file.endsWith(".png")?"image/png":file.endsWith(".jpg") ? "image/jpeg" : file.endsWith(".js") ? "text/javascript; charset=utf-8" : file.endsWith(".css") ? "text/css; charset=utf-8" : file.endsWith(".ttf") ? "font/ttf" : file.endsWith(".txt") ? "text/plain; charset=utf-8" : "text/html; charset=utf-8");
        String tag = "\"" + java.util.Base64.getEncoder().encodeToString(java.security.MessageDigest.getInstance("SHA-256").digest(data)) + "\"";
        response.headers.put("ETag", tag); response.headers.put("Vary", "Accept-Encoding");
        response.headers.put("Cache-Control", file.equals("index.html") ? "no-cache" : "public, max-age=86400");
        if (gzip) response.headers.put("Content-Encoding", "gzip");
        if (tag.equals(headers.get("if-none-match"))) return new RoomLocalApi.Response(304, new byte[0], response.headers);
        return new RoomLocalApi.Response(200, data, response.headers);
    }
}
