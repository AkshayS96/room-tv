package com.room.tv;

import java.io.IOException;
import java.net.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import javax.jmdns.*;
import org.json.*;

/** Bonjour host naming, collision handling and peer discovery. Never contacts a public server. */
final class RoomMdns implements AutoCloseable {
    static final String TYPE="_http._tcp.local.";
    private final JmDNS dns;
    private final String id;
    private final Map<String,Peer> peers=new ConcurrentHashMap<>();
    private static final class Peer {
        final String id,name,url;
        Peer(String id,String name,String url){this.id=id;this.name=name;this.url=url;}
    }
    RoomMdns(String ip,int port,String id,String name)throws IOException {
        this.id=id;
        System.setProperty("slf4j.provider","org.slf4j.nop.NOPServiceProvider");
        // Supply the host label on the address too: otherwise JmDNS performs a reverse
        // DNS lookup during construction, which can stall on TVs using filtered DNS.
        InetAddress address=InetAddress.getByAddress("room",InetAddress.getByName(ip).getAddress());
        dns=JmDNS.create(address,"room");
        try {
            dns.addServiceListener(TYPE,new ServiceListener(){
                public void serviceAdded(ServiceEvent event){if(event.getName().startsWith("Room ")&&!event.getName().equals("Room "+id))dns.requestServiceInfo(TYPE,event.getName(),true,2000);}
                public void serviceRemoved(ServiceEvent event){peers.remove(event.getName());}
                public void serviceResolved(ServiceEvent event){remember(event.getName(),event.getInfo());}
            });
            Map<String,String> info=new HashMap<>();info.put("app","room-tv");info.put("version","1");info.put("id",id);info.put("name",name);info.put("path","/");
            dns.registerService(ServiceInfo.create(TYPE,"Room "+id,port,0,0,true,info));
        }catch(Exception failure){try{dns.close();}catch(Exception ignored){}throw new IOException("Local discovery could not start.",failure);}
    }
    private void remember(String service,ServiceInfo info){
        try {
            JSONObject peer=peer(info,id);if(peer==null)return;
            if(peers.size()<32||peers.containsKey(service))peers.put(service,new Peer(peer.getString("id"),peer.getString("name"),peer.getString("url")));
        }catch(Exception ignored){}
    }
    static JSONObject peer(ServiceInfo info,String ownId)throws Exception {
        byte[] label=info.getPropertyBytes("name");if(label==null||label.length==0)return null;
        String id=info.getPropertyString("id"),name=info.getPropertyString("name");
        if(!"room-tv".equals(info.getPropertyString("app"))||!"1".equals(info.getPropertyString("version"))||id==null||id.equals(ownId)||!id.matches("[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}")||name==null||name.trim().isEmpty()||name.length()>48||name.matches(".*[\\x00-\\x1f\\x7f].*"))return null;
        int port=info.getPort();if(port<4317||port>4327)return null;
        for(Inet4Address address:info.getInet4Addresses())if(address.isSiteLocalAddress())return new JSONObject().put("id",id).put("name",name).put("url","http://"+address.getHostAddress()+":"+port);
        return null;
    }
    String host(){String name=dns.getHostName().toLowerCase(Locale.ROOT);return name.endsWith(".")?name.substring(0,name.length()-1):name;}
    JSONArray peers()throws Exception {
        JSONArray result=new JSONArray();
        for(Map.Entry<String,Peer> entry:peers.entrySet()){
            Peer peer=entry.getValue();
            result.put(new JSONObject().put("id",peer.id).put("name",peer.name).put("url",peer.url));if(result.length()==32)break;
        }
        return result;
    }
    @Override public void close()throws IOException{peers.clear();dns.close();}
}
