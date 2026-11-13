package com.room.tv;
import java.net.*;
import java.util.*;
import javax.jmdns.*;
import javax.jmdns.impl.ServiceInfoImpl;
public final class RoomMdnsTestMain {
    static int checks;
    static void check(boolean condition,String label){if(!condition)throw new AssertionError(label);checks++;System.out.println("PASS "+label);}
    static ServiceInfo fixture(String id,String name,int port,String ip,String app)throws Exception {
        Map<String,String> data=new HashMap<>();data.put("id",id);data.put("name",name);data.put("version","1");data.put("app",app);
        ServiceInfo info=ServiceInfo.create(RoomMdns.TYPE,"Room "+id,port,0,0,true,data);
        java.lang.reflect.Method add=ServiceInfoImpl.class.getDeclaredMethod("addAddress",Inet4Address.class);add.setAccessible(true);add.invoke(info,(Inet4Address)InetAddress.getByName(ip));return info;
    }
    public static void main(String[] args)throws Exception {
        System.setProperty("slf4j.provider","org.slf4j.nop.NOPServiceProvider");
        String id="c069376b-7542-488f-8ab4-b7a20a3b3628";
        check(RoomMdns.peer(fixture(id,"Bedroom",4320,"192.168.1.6","room-tv"),"").getString("url").equals("http://192.168.1.6:4320"),"local Room peers preserve actual ports");
        check(RoomMdns.peer(fixture(id,"Bedroom",4317,"192.168.1.6","room-tv"),id)==null,"a TV does not list itself as a peer");
        check(RoomMdns.peer(fixture(id,"Router",4317,"192.168.1.1","router"),"")==null,"ordinary HTTP services are not advertised as Room TVs");
        check(RoomMdns.peer(fixture(id,"Bedroom",4317,"8.8.8.8","room-tv"),"")==null,"public peer addresses are rejected");
        check(RoomMdns.peer(fixture(id,"Bedroom",9000,"192.168.1.6","room-tv"),"")==null,"non-editor peer ports are rejected");
        check(RoomMdns.peer(fixture("invalid","Bedroom",4317,"192.168.1.6","room-tv"),"")==null,"invalid peer identifiers are rejected");
        check(RoomMdns.peer(fixture(id,"x".repeat(49),4317,"192.168.1.6","room-tv"),"")==null,"unbounded peer names are rejected");
        check(RoomMdns.peer(fixture(id,"",4317,"192.168.1.6","room-tv"),"")==null,"blank peer names are rejected");
        System.out.println(checks+" Bonjour metadata checks passed.");
    }
}
