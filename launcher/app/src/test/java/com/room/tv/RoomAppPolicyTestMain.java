package com.room.tv;
import org.json.*;
import java.util.*;

public final class RoomAppPolicyTestMain {
    static int checks;
    static void check(boolean yes,String label){if(!yes)throw new AssertionError(label);checks++;System.out.println("PASS "+label);}
    interface Attempt{void run()throws Exception;}
    static void fails(Attempt run,String label)throws Exception{try{run.run();}catch(Exception expected){check(true,label);return;}throw new AssertionError(label);}
    static String block(String pkg,String uid,String flags,String user){return "  Package ["+pkg+"] (123):\n    "+uid+"\n    pkgFlags=[ "+flags+" ]\n    User 0: "+user+"\n";}
    static String protect(String pkg,int uid,boolean persistent,boolean role,boolean critical,boolean suggested){return RoomAppPolicy.protection(pkg,uid,persistent,role,critical,suggested,"com.room.tv");}
    public static void main(String[] args)throws Exception{
        String android9=block("com.vendor.promotions","userId=10042","SYSTEM HAS_CODE","installed=true enabled=3")+block("com.android.systemui","userId=1000","SYSTEM PERSISTENT","installed=true enabled=0")+block("android","userId=1000","SYSTEM","installed=true enabled=0");
        JSONArray parsed=RoomAppPolicy.parse(android9);
        check(parsed.length()==3,"Android 9 inventory includes optional, essential and framework packages");
        check(parsed.getJSONObject(0).getInt("state")==3&&parsed.getJSONObject(0).getBoolean("systemApp"),"preinstalled disabled app keeps its exact state");
        check(parsed.getJSONObject(1).getBoolean("persistent"),"persistent service metadata is recognized");
        String android14=block("com.vendor.video","appId=10222","SYSTEM UPDATED_SYSTEM_APP","installed=true hidden=false enabled=1")+block("com.removed.app","appId=10223","HAS_CODE","installed=false enabled=0")+block("com.vendor.video","appId=10222","SYSTEM","installed=true enabled=0");
        check(RoomAppPolicy.parse(android14).length()==1&&RoomAppPolicy.parse(android14).getJSONObject(0).getInt("state")==1,"modern appId parsing excludes uninstalled and hidden factory duplicates");
        check(protect("com.vendor.promotions",10042,false,false,false,false).isEmpty(),"system flag alone does not lock optional vendor apps");
        check(protect("com.netflix.ninja",10049,false,false,false,false).isEmpty(),"preinstalled streaming apps can be enabled and disabled");
        check(protect("com.android.providers.calendar",10029,false,false,false,false).isEmpty(),"optional calendar provider is not blanket locked");
        for(String pkg:new String[]{"com.room.tv","com.android.systemui","com.android.providers.settings","com.android.tv.settings","com.google.android.gms","com.google.android.webview","com.google.android.apps.mediashell"})check(!protect(pkg,10042,false,false,false,true).isEmpty(),"essential service cannot be bypassed by a suggestion: "+pkg);
        check(protect("com.android.vending",10023,false,false,true,false).isEmpty(),"Play Store is optional even with its connectivity permission");
        check(!RoomAppPolicy.essentialInput(false,10073)&&!RoomAppPolicy.essentialInput(false,10074),"Zee5 and Xiaomi TV+ virtual streaming inputs are optional");
        check(RoomAppPolicy.essentialInput(true,10073)&&RoomAppPolicy.essentialInput(false,1000),"physical inputs and platform TV input services are protected");
        check(!protect("com.vendor.keyboard",10042,false,true,false,false).isEmpty(),"dynamic keyboard, TV input and Home roles are protected");
        check(!protect("com.vendor.unknown",1000,false,false,false,false).isEmpty(),"unknown system UID package is protected");
        check(!protect("com.vendor.hardware",10042,true,false,false,false).isEmpty(),"persistent hardware service is protected");
        check(protect("com.vendor.network",10042,false,false,true,false).isEmpty(),"privileged permission alone does not prove an app is essential");
        check(!protect("com.vendor.ota",10042,false,false,false,false).isEmpty(),"vendor update service stays available");
        check(!protect("com.vendor.missing",-1,false,false,false,false).isEmpty(),"missing metadata cannot authorize a change");
        check(RoomAppPolicy.category("com.netflix.ninja",-1,false).equals("Video")&&RoomAppPolicy.category("app.game",0,false).equals("Games"),"platform categories and known streaming apps are classified");
        check(RoomAppPolicy.category("com.vendor.unclassified",-1,false).equals("Unknown"),"unknown app category is honest rather than guessed");
        String permissions=block("app.test","userId=10111","HAS_CODE","installed=true enabled=0");
        check(!RoomAppPolicy.parse(permissions+"      android.permission.REBOOT\n").getJSONObject(0).getBoolean("critical"),"requesting an ungranted privileged permission does not lock an ordinary app");
        check(RoomAppPolicy.parse(permissions+"      android.permission.REBOOT: granted=true\n").getJSONObject(0).getBoolean("critical"),"granted privileged capability is recognized");
        fails(()->RoomAppPolicy.parse("x".repeat(262145)),"oversized inventory is rejected");
        check(RoomAppPolicy.parse("malformed output").length()==0,"malformed inventory cannot invent apps");
        if(args.length>0){JSONArray real=RoomAppPolicy.parse(java.nio.file.Files.readString(java.nio.file.Path.of(args[0])));check(real.length()>30,"real TV package dump parses more than thirty installed apps");System.out.println("Real TV inventory: "+real.length()+" apps");}
        System.out.println(checks+" installed app policy checks passed.");
    }
}
