package com.room.tv;

import org.json.*;
import java.util.*;

public final class RoomCleanupTestMain {
    static int checks;
    static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);checks++;System.out.println("PASS "+message);}
    interface Attempt{void run()throws Exception;}
    static void fails(Attempt action,String message)throws Exception{try{action.run();}catch(Exception expected){check(true,message);return;}throw new AssertionError(message);}
    static class Store implements RoomCleanupEngine.Store{Map<String,String> values=new HashMap<>();public String get(String k,String d){return values.getOrDefault(k,d);}public void put(String k,String v){values.put(k,v);}}
    static class Packages implements RoomCleanupEngine.Packages{
        Map<String,Integer> states=new HashMap<>();List<String> writes=new ArrayList<>();String fail="";boolean failRestore;
        public int state(String p){return states.getOrDefault(p,-1);}public void set(String p,int s)throws Exception{writes.add(p+":"+s);if(p.equals(fail)&&(s==3||failRestore))throw new Exception("Device refused");states.put(p,s);}
    }
    static JSONArray profile()throws Exception{return new JSONArray("[{\"package\":\"app.first\",\"name\":\"First\"},{\"package\":\"app.second\",\"name\":\"Second\"},{\"package\":\"app.already.off\",\"name\":\"Already off\"}]");}
    static RoomCleanupEngine engine(Store s,Packages p)throws Exception{return new RoomCleanupEngine(s,p,profile(),"test-model");}
    public static void main(String[]args)throws Exception{
        Store s=new Store();Packages p=new Packages();p.states.put("app.first",0);p.states.put("app.second",1);p.states.put("app.already.off",3);RoomCleanupEngine e=engine(s,p);
        check(e.candidates().getJSONObject(2).getBoolean("alreadyOff"),"pre-existing disabled apps are identified");
        for(int off:new int[]{2,3,4}){
            p.states.put("app.already.off",off);JSONObject enable=e.planChange("app.already.off",true,"owner"), enabled=e.apply(enable.getString("id"),"owner");
            check(p.state("app.already.off")==1,"explicit enable works for disabled state "+off);
            engine(s,p).restore(enabled.getString("id"));check(p.state("app.already.off")==off,"undo enable restores exact disabled state "+off);e.delete(enabled.getString("id"));
        }
        p.states.put("app.already.off",3);p.writes.clear();
        fails(()->e.planChange("com.android.systemui",false,"owner"),"manual controls cannot disable unreviewed system apps");
        fails(()->e.plan(new JSONArray().put("app.already.off"),"owner"),"pre-existing disabled apps cannot become Room-owned changes");
        fails(()->e.plan(new JSONArray().put("com.android.systemui"),"owner"),"unlisted system packages rejected");
        fails(()->e.plan(new JSONArray().put("app.first; reboot"),"owner"),"shell input rejected before reaching the bridge");
        fails(()->e.plan(new JSONArray().put("app.first").put("app.first"),"owner"),"duplicate choices rejected");
        JSONObject plan=e.plan(new JSONArray().put("app.first").put("app.second"),"owner");check(!plan.has("owner"),"browser never receives its internal ownership hash");
        fails(()->e.apply(plan.getString("id"),"another-browser"),"another browser cannot apply a reviewed plan");
        check(p.writes.isEmpty(),"rejected plans perform no system writes");
        JSONObject run=e.apply(plan.getString("id"),"owner");check(p.state("app.first")==3&&p.state("app.second")==3,"reviewed cleanup applies requested packages");
        check(e.history().getJSONObject(0).getJSONArray("entries").getJSONObject(0).getInt("before")==0,"exact original default state is durably recorded");
        fails(()->e.apply(plan.getString("id"),"owner"),"reviewed plan cannot be replayed");
        fails(()->e.delete(run.getString("id")),"active restore records cannot be deleted");
        RoomCleanupEngine restarted=engine(s,p);restarted.restore(run.getString("id"));check(p.state("app.first")==0&&p.state("app.second")==1,"restoration survives engine restart and preserves default versus explicit enable");check(p.state("app.already.off")==3,"restoration never enables packages that were previously disabled");
        e.delete(run.getString("id"));check(e.history().length()==0,"completed restore records can be removed");
        RoomCleanupEngine stable=e;JSONObject stale=e.plan(new JSONArray().put("app.first"),"owner");p.states.put("app.first",1);fails(()->stable.apply(stale.getString("id"),"owner"),"state changes after review invalidate the plan");p.states.put("app.first",0);
        JSONObject expired=e.plan(new JSONArray().put("app.first"),"owner");JSONObject saved=new JSONObject(s.get("cleanup_plan","{}"));saved.put("expires",1);s.put("cleanup_plan",saved.toString());fails(()->stable.apply(expired.getString("id"),"owner"),"expired review rejected");
        JSONObject failurePlan=e.plan(new JSONArray().put("app.first").put("app.second"),"owner");p.fail="app.second";fails(()->stable.apply(failurePlan.getString("id"),"owner"),"partial cleanup reports failure");check(p.state("app.first")==0&&p.state("app.second")==1,"partial failure rolls back successful changes");check(e.history().getJSONObject(0).getString("status").equals("rolled_back"),"rollback result is saved for recovery");
        p.fail="";JSONObject change=e.plan(new JSONArray().put("app.first"),"owner");JSONObject changed=e.apply(change.getString("id"),"owner");p.states.put("app.first",1);e.restore(changed.getString("id"));check(p.state("app.first")==1,"restore preserves later changes made outside Room");
        JSONObject interrupted=new JSONObject().put("id",UUID.randomUUID().toString()).put("model","test-model").put("createdAt",1).put("status","running").put("entries",new JSONArray().put(new JSONObject().put("package","app.first").put("name","First").put("before",0).put("phase","attempting")));
        s.put("cleanup_history",new JSONArray().put(interrupted).toString());p.states.put("app.first",3);engine(s,p).restore(interrupted.getString("id"));check(p.state("app.first")==0,"interrupted in-flight changes have a recovery path");
        Store failingStore=new Store(){@Override public void put(String k,String v){throw new IllegalStateException("Disk full");}};Packages untouched=new Packages();untouched.states.put("app.first",0);RoomCleanupEngine noDisk=engine(failingStore,untouched);fails(()->noDisk.plan(new JSONArray().put("app.first"),"owner"),"storage failure stops planning");check(untouched.writes.isEmpty(),"no change occurs without a saved restore record");
        check(RoomCleanupProfiles.forDevice("unknown","unknown",28,false).length()==0,"unknown TVs never receive a guessed cleanup profile");
        check(RoomCleanupProfiles.forDevice("MiTV-AXSO0","dangal",29,false).length()==0,"a different firmware SDK does not reuse this profile");
        JSONArray real=RoomCleanupProfiles.forDevice("MiTV-AXSO0","dangal",28,false);boolean safe=true;for(int i=0;i<real.length();i++){String pkg=real.getJSONObject(i).getString("package");if(pkg.equals("com.google.android.tvlauncher")||pkg.contains("systemui")||pkg.contains("playstore"))safe=false;}check(real.length()==8&&safe,"reviewed profile excludes the stock launcher and core services");
        JSONObject theme=new JSONObject("{\"version\":1,\"id\":\"ocean\",\"name\":\"Ocean\",\"description\":\"Calm\",\"colors\":[\"#AABBCC\",\"#112233\",\"#223344\"],\"glow\":true,\"dockOpacity\":60}");
        check(RoomThemeSpec.validate(theme).getJSONArray("colors").getString(0).equals("#aabbcc"),"theme colors are normalized");
        JSONObject album=RoomThemeSpec.validate(new JSONObject(theme.toString()).put("wallpapers",new JSONArray().put("alpine").put("dunes")).put("wallpaperInterval",30));
        check(album.getString("wallpaper").equals("alpine"),"album cover is its first image");
        check(RoomThemeSpec.frameIndex(album,29999)==0&&RoomThemeSpec.frameIndex(album,30000)==1&&RoomThemeSpec.frameIndex(album,60000)==0,"photo rotation advances and wraps at interval boundaries");
        check(RoomThemeSpec.frame(album,1).getString("wallpaper").equals("dunes")&&!RoomThemeSpec.frame(album,1).has("wallpapers"),"renderer receives only the chosen photo");
        check(album.getJSONArray("wallpapers").length()==2,"frame selection does not modify saved album state");
        fails(()->RoomThemeSpec.validate(new JSONObject(theme.toString()).put("wallpapers",new JSONArray())),"empty albums rejected");
        fails(()->RoomThemeSpec.validate(new JSONObject(theme.toString()).put("wallpapers",new JSONArray().put("alpine").put("alpine"))),"duplicate photos rejected");
        fails(()->RoomThemeSpec.validate(new JSONObject(album.toString()).put("wallpaperInterval",1)),"fast wallpaper loops rejected");
        JSONObject script=new JSONObject(theme.toString()).put("script","reboot");fails(()->RoomThemeSpec.validate(script),"executable or unsupported theme fields rejected");
        JSONObject badColor=new JSONObject(theme.toString()).put("colors",new JSONArray().put("url(http://bad)").put("#112233").put("#223344"));fails(()->RoomThemeSpec.validate(badColor),"theme CSS injection rejected");
        JSONObject path=new JSONObject(theme.toString()).put("id","../private-key");fails(()->RoomThemeSpec.validate(path),"theme path traversal rejected");
        Store dynamicStore=new Store();
        JSONArray inventory=new JSONArray().put(new JSONObject().put("package","com.vendor.optional").put("name","Vendor app").put("protected",false)).put(new JSONObject().put("package","com.vendor.core").put("name","Core").put("protected",true));
        Packages dynamic=new Packages(){@Override public JSONArray inventory(){return inventory;}};
        dynamic.states.put("com.vendor.optional",0);dynamic.states.put("com.vendor.core",0);
        RoomCleanupEngine generic=new RoomCleanupEngine(dynamicStore,dynamic,new JSONArray(),"another-tv");
        check(generic.candidates().length()==2,"any model exposes installed optional and essential apps");
        fails(()->generic.planChange("com.vendor.core",false,"owner"),"essential service is visible but cannot be disabled");
        fails(()->generic.planChange("com.missing.app",false,"owner"),"unknown inventory entry cannot authorize a shell change");
        JSONObject optional=generic.planChange("com.vendor.optional",false,"owner");
        inventory.getJSONObject(0).put("protected",true);
        String optionalId=optional.getString("id");fails(()->generic.apply(optionalId,"owner"),"newly essential app is rechecked after review");
        check(dynamic.writes.isEmpty(),"stale protected plan performs no writes");
        inventory.getJSONObject(0).put("protected",false);
        optional=generic.planChange("com.vendor.optional",false,"owner");JSONObject genericRun=generic.apply(optional.getString("id"),"owner");
        check(dynamic.state("com.vendor.optional")==3,"optional app outside model lists can be disabled");
        inventory.getJSONObject(0).put("protected",true);generic.restore(genericRun.getString("id"));
        check(dynamic.state("com.vendor.optional")==0,"recovery can re-enable an app that became essential");
        System.out.println(checks+" cleanup and theme checks passed.");
    }
}
