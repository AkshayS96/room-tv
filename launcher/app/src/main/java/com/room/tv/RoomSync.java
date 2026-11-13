package com.room.tv;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.FrameLayout;
import org.json.JSONObject;

/** Event-driven native updates. No HTTP requests, disk writes or bitmap decoding on D-pad movement. */
final class RoomSync {
    private final Activity activity;
    private final RoomLocalServer server;
    private final SharedPreferences prefs;
    private boolean active;
    private long renderedRevision,request;
    private JSONObject renderedConfig;
    private String parentPolicy;
    private final Runnable changed=this::checkLayout;
    private final Handler timer=new Handler(Looper.getMainLooper());
    private final Runnable slide=this::checkLayout;
    RoomSync(Activity activity){
        this.activity=activity;server=RoomLocalServer.get(activity);prefs=activity.getSharedPreferences(RoomNetwork.PREFS,Activity.MODE_PRIVATE);
        server.attachHome(activity);
        parentPolicy=prefs.getString("parent_policy","");
        renderedRevision=server.revision();try{renderedConfig=server.configuration();}catch(Exception invalid){renderedConfig=new JSONObject();}
    }
    void start(){active=true;server.startAsync();server.listen(changed);checkLayout();}
    void stop(){active=false;server.unlisten(changed);timer.removeCallbacks(slide);request++;}
    void close(){stop();server.detachHome(activity);}
    private void checkLayout(){
        if(!active||activity.isFinishing()||activity.isDestroyed())return;
        try{
            if(!parentPolicy.equals(prefs.getString("parent_policy",""))){activity.recreate();return;}
            long latest=server.revision();JSONObject config=server.configuration();
            if(latest!=renderedRevision){
                JSONObject nextStyle=config.optJSONObject("themePack"),oldStyle=renderedConfig.optJSONObject("themePack");
                for(String key:new String[]{"layout","font","dockStyle","iconOnlyHeader"})if(!java.util.Objects.equals(nextStyle==null?null:nextStyle.opt(key),oldStyle==null?null:oldStyle.opt(key))){activity.recreate();return;}

                for(String key:new String[]{"columns","dockApps","hiddenApps","reducedMotion"})if(!String.valueOf(config.opt(key)).equals(String.valueOf(renderedConfig.opt(key)))){activity.recreate();return;}
            }
            renderedRevision=latest;renderedConfig=config;
            if(activity instanceof MainActivity)((MainActivity)activity).applyRoomAppearance(config);
            activity.findViewById(R.id.ampm).setVisibility(config.getBoolean("showClock")&&config.getString("clockFormat").equals("12")?View.VISIBLE:View.GONE);
            activity.findViewById(R.id.clock).setVisibility(config.getBoolean("showClock")?View.VISIBLE:View.GONE);
            activity.findViewById(R.id.date).setVisibility(config.getBoolean("showDate")?View.VISIBLE:View.GONE);
            activity.findViewById(R.id.clockDivider).setVisibility(config.getBoolean("showDate")&&config.getBoolean("showClock")?View.VISIBLE:View.GONE);
            long ticket=++request;
            JSONObject pack=config.optJSONObject("themePack"),display=new JSONObject(config.toString());
            timer.removeCallbacks(slide);
            if(pack!=null&&pack.has("wallpapers")){
                display.put("themePack",RoomThemeSpec.frame(pack,RoomThemeSpec.frameIndex(pack,System.currentTimeMillis())));
                if(pack.getJSONArray("wallpapers").length()>1){long interval=pack.getLong("wallpaperInterval")*1000;timer.postDelayed(slide,interval-Math.floorMod(System.currentTimeMillis(),interval)+50);}
            }
            RoomBackground.load(activity,display,(drawable,error)->{
                if(!active||ticket!=request||activity.isDestroyed()||server.revision()!=latest)return;
                if(drawable!=null){FrameLayout root=activity.findViewById(R.id.root);root.setBackground(drawable);}
                server.displayResult(latest,error);
            });
        }catch(Exception failure){android.util.Log.e("Room","Layout could not be applied",failure);server.displayResult(renderedRevision,"This layout could not be applied. Try choosing another theme.");}
    }
}
