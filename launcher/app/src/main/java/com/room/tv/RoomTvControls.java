package com.room.tv;
import android.content.*;
import android.media.AudioManager;
import android.os.*;
import android.provider.Settings;
import org.json.*;

/** Bounded TV controls using supported Android APIs. No arbitrary intents or shell input. */
final class RoomTvControls {
    private final Context context; private final AudioManager audio;
    RoomTvControls(Context context){this.context=context;audio=(AudioManager)context.getSystemService(Context.AUDIO_SERVICE);}
    JSONObject status()throws Exception{return new JSONObject().put("volume",audio.getStreamVolume(AudioManager.STREAM_MUSIC)).put("maximum",audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)).put("muted",audio.isStreamMute(AudioManager.STREAM_MUSIC)).put("fixed",audio.isVolumeFixed()).put("pictureSliders",false).put("pictureMessage","Picture adjustments use this TV’s own settings. Direct sliders have not been verified for this model.");}
    JSONObject volume(JSONObject input)throws Exception{
        if(audio.isVolumeFixed())throw new IllegalArgumentException("Volume is controlled by this TV’s connected audio device. Use its remote.");
        if(input.has("level")){Object level=input.get("level");int max=audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);if(!(level instanceof Number)||((Number)level).doubleValue()!=((Number)level).intValue()||((Number)level).intValue()<0||((Number)level).intValue()>max)throw new IllegalArgumentException("Choose a valid volume level.");audio.setStreamVolume(AudioManager.STREAM_MUSIC,((Number)level).intValue(),AudioManager.FLAG_SHOW_UI);}
        if(input.has("muted")){if(!(input.get("muted") instanceof Boolean))throw new IllegalArgumentException("Choose mute or unmute.");audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,input.getBoolean("muted")?AudioManager.ADJUST_MUTE:AudioManager.ADJUST_UNMUTE,AudioManager.FLAG_SHOW_UI);}
        return status();
    }
    void open(String page){
        Intent intent;
        switch(page){case "picture":intent=SystemSettings.displayIntent(context);break;case "network":intent=SystemSettings.intent(context,Settings.ACTION_WIFI_SETTINGS);break;case "sound":intent=SystemSettings.intent(context,Settings.ACTION_SOUND_SETTINGS);break;case "apps":intent=SystemSettings.intent(context,Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS);break;case "storage":intent=SystemSettings.intent(context,Settings.ACTION_INTERNAL_STORAGE_SETTINGS);break;case "system":intent=SystemSettings.intent(context,Settings.ACTION_SETTINGS);break;default:throw new IllegalArgumentException("Choose a supported settings page.");}
        if(context.getPackageManager().resolveActivity(intent,0)==null)throw new IllegalArgumentException("This TV does not expose that settings screen.");
        RoomLocalServer.get(context).openSettings(intent);
    }
}
