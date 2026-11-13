package com.room.tv;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.wifi.WifiManager;
import java.net.*;
import java.util.concurrent.*;
import org.json.JSONArray;

/** Local multicast only. No address directory, heartbeat or cloud credentials. */
final class RoomDiscovery {
    private final Context context;
    private final RoomLocalServer server;
    private final SharedPreferences prefs;
    private final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor(r->{Thread t=new Thread(r,"room-mdns");t.setPriority(Thread.MIN_PRIORITY);t.setDaemon(true);return t;});
    private ScheduledFuture<?> watchdog;
    private volatile RoomMdns mdns;
    private WifiManager.MulticastLock multicast;
    private String binding="";
    private String lastFailure="";
    RoomDiscovery(Context context,RoomLocalServer server,SharedPreferences prefs){this.context=context;this.server=server;this.prefs=prefs;prefs.edit().remove("discovery_secret").remove("website_discovery").apply();}
    static String website(){try{URI uri=new URI(BuildConfig.PUBLIC_THEME_API_URL);if(uri.getHost()==null||uri.getRawUserInfo()!=null)return "";return new URI(uri.getScheme(),null,uri.getHost(),uri.getPort(),null,null,null).toString();}catch(Exception invalid){return "";}}
    boolean enabled(){return prefs.getBoolean("local_discovery",true);}
    void setEnabled(boolean value){prefs.edit().putBoolean("local_discovery",value).apply();if(value&&server.running())start();else stop();}
    synchronized void start(){if(!enabled()||watchdog!=null)return;watchdog=worker.scheduleWithFixedDelay(this::refresh,0,15,TimeUnit.SECONDS);}
    synchronized void stop(){if(watchdog!=null){watchdog.cancel(false);watchdog=null;}worker.execute(this::closeMdns);}
    synchronized String id(){String id=prefs.getString("discovery_id","");if(id.isEmpty()){id=java.util.UUID.randomUUID().toString();prefs.edit().putString("discovery_id",id).apply();}return id;}
    String host(){RoomMdns current=mdns;return enabled()&&server.running()&&current!=null?current.host():"";}
    String localUrl(){String host=host();if(host.isEmpty())return "";try{return "http://"+host+":"+new URI(server.address()).getPort();}catch(Exception invalid){return "";}}
    JSONArray peers(){try{RoomMdns current=mdns;return enabled()&&current!=null?current.peers():new JSONArray();}catch(Exception ignored){return new JSONArray();}}
    private void refresh(){
        try {
            String address=server.address(),name=prefs.getString("local_name",android.os.Build.MODEL);
            if(!enabled()||!server.running()||address.isEmpty()){closeMdns();return;}
            String target=address+"/"+name;if(target.equals(binding)&&mdns!=null)return;
            closeMdns();
            WifiManager wifi=(WifiManager)context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if(wifi!=null){multicast=wifi.createMulticastLock("room-local-discovery");multicast.setReferenceCounted(false);multicast.acquire();}
            URI uri=new URI(address);RoomMdns created=new RoomMdns(uri.getHost(),uri.getPort(),id(),name);
            if(!enabled()||!server.running()){created.close();closeMdns();return;}
            mdns=created;binding=target;lastFailure="";
        }catch(Exception unsupported){String failure=unsupported.toString();if(!failure.equals(lastFailure))android.util.Log.w("Room","Local multicast discovery unavailable",unsupported);lastFailure=failure;closeMdns();/* Direct IP and QR keep working without multicast. */}
    }
    private void closeMdns(){RoomMdns old=mdns;mdns=null;binding="";if(old!=null)try{old.close();}catch(Exception ignored){}if(multicast!=null){try{if(multicast.isHeld())multicast.release();}catch(Exception ignored){}multicast=null;}}
}
