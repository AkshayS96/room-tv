package com.room.tv;
import org.json.*;
import java.util.*;
public final class RoomParentsTestMain {
    static int checks;static void check(boolean yes,String label){if(!yes)throw new AssertionError(label);checks++;System.out.println("PASS "+label);}
    interface Attempt{void run()throws Exception;}static void fails(Attempt a,String label)throws Exception{try{a.run();}catch(Exception expected){check(true,label);return;}throw new AssertionError(label);}
    public static void main(String[]args)throws Exception{
        Map<String,String> data=new HashMap<>();long[] time={100000};RoomParents.Store store=new RoomParents.Store(){public String get(String k,String d){return data.getOrDefault(k,d);}public void put(String k,String v){data.put(k,v);}};
        RoomParents p=new RoomParents(store,()->time[0]);
        check(p.authorized("")&&!p.active(),"ordinary LAN editing stays open without parent setup");
        fails(()->p.setPin("12"),"weak PIN length rejected");p.setPin("846291");
        check(!data.get("parent_credentials").contains("846291"),"PIN is salted and hashed at rest");check(!p.authorized(""),"setup locks mutations without a token");
        check(!p.canWrite("POST","/api/devices/local/config","")&&!p.canWrite("POST","/api/parents/pin",""),"saved PIN protects all editing while Kids Home is off");
        for(String path:new String[]{"/api/devices/local/config","/api/apps/plan","/api/cleanup/apply","/api/layouts/restore","/api/parents/policy","/api/parents/pin","/api/tv/volume","/api/wallpapers/upload","/api/home/select","/api/access/setup","/api/privacy/setup","/api/storage/files/apply","/api/storage/cache","/api/storage/access","/api/storage/room/apply","/api/storage/app"})check(!p.canWrite("POST",path,""),"parent lock protects "+path);
        check(p.canWrite("POST","/api/parents/unlock","")&&p.canWrite("GET","/api/session",""),"unlock and read-only status remain accessible");
        String token=p.unlock("846291");check(p.authorized(token)&&!p.authorized("invented"),"only an issued token grants parent access");
        check(p.canWrite("PUT","/api/devices/local/config",token),"valid unlock permits changes even with Kids Home off");
        check(!p.status(token).toString().contains(data.get("parent_credentials")),"status excludes credentials");
        JSONObject policy=new JSONObject("{\"enabled\":true,\"apps\":[\"app.video\"]}");p.savePolicy(policy,Set.of("app.video"));
        check(p.allows("app.video")&&!p.allows("app.other"),"kids home restricts its app allowlist");
        check(p.allows("com.room.tv")&&!p.authorized("invented"),"Room Studio remains reachable without bypassing parent authorization");
        check(!p.allows("com.gathin.tvhome"),"kids home does not expose an unrestricted alternate launcher");
        p.savePolicy(new JSONObject("{\"enabled\":false,\"apps\":[\"app.video\"]}"),Set.of("app.video"));
        check(p.configured()&&!p.active()&&!p.canWrite("POST","/api/devices/local/config","")&&p.policy().getJSONArray("apps").length()==1,"turning Kids Home off keeps the PIN and app choices without reopening editing");
        check(!p.canWrite("POST","/api/parents/policy",""),"Kids Home changes require the same overall editor PIN");
        p.savePolicy(policy,Set.of("app.video"));
        check(!p.canWrite("POST","/api/parents/policy",""),"leaving active Kids Home requires parent authorization");
        fails(()->p.savePolicy(new JSONObject("{\"enabled\":true,\"apps\":[]}"),Set.of()),"empty enabled kids home rejected");
        fails(()->p.savePolicy(policy,Set.of("app.other")),"unavailable app rejected");
        RoomParents restart=new RoomParents(store,()->time[0]);check(restart.active()&&!restart.authorized(token),"policy persists but unlock tokens do not survive restart");
        time[0]+=15*60*1000;check(!p.authorized(token),"browser unlock expires after fifteen minutes");
        token=p.unlock("846291");p.lock(token);check(!p.authorized(token),"explicit lock revokes its session");
        for(int i=0;i<5;i++)fails(()->p.unlock("000000"),"wrong PIN rejected");
        fails(()->p.unlock("846291"),"correct PIN also waits during retry cooldown");
        RoomParents retry=new RoomParents(store,()->time[0]);fails(()->retry.unlock("846291"),"retry cooldown survives process restart");
        time[0]+=60001;check(p.authorized(p.unlock("846291")),"parent can retry after cooldown");
        p.removePin();check(!p.active()&&p.authorized(""),"removing PIN disables kids home and reopens LAN editing");
        System.out.println(checks+" parent access checks passed.");
    }
}
