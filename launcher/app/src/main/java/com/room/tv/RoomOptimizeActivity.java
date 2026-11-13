package com.room.tv;

import android.app.Activity;
import android.content.Intent;
import android.os.*;
import android.provider.Settings;
import android.widget.*;
import org.json.JSONObject;

/** Guided authorization. Cleanup and restore controls live in the editor. */
public class RoomOptimizeActivity extends Activity {
    private RoomMaintenance maintenance; private TextView status; private Button enable;
    private final Handler handler=new Handler(Looper.getMainLooper());private final Runnable tick=this::refresh;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);if(RoomParentUi.guard(this))return;maintenance=RoomLocalServer.get(this).maintenance();
        LinearLayout body=RoomUi.page(this);body.addView(RoomUi.text(this,"room.   /   APP CONTROLS",17,true));body.addView(RoomUi.text(this,"Connect app controls",28,true));
        body.addView(RoomUi.text(this,"Approve Room’s connection here. Then review cleanup choices and restore changes from your phone.",15,false));
        body.addView(RoomUi.text(this,"1   Open Developer options and enable network or USB debugging.\n\n2   Choose Connect app controls below.\n\n3   On Android’s prompt, select Always allow and approve Room’s key. Android may call it a computer.\n\nYour TV must support network debugging. This build supports the older connection used by this Xiaomi; other firmware may need a different setup.",14,false));
        enable=RoomUi.button(this,"Connect app controls",true);enable.setOnClickListener(v->{try{maintenance.authorize();}catch(Exception e){status.setText(e.getMessage());}});body.addView(enable);
        Button settings=RoomUi.button(this,"Open developer settings",false);settings.setOnClickListener(v->{try{startActivity(SystemSettings.intent(this,Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));}catch(Exception e){try{startActivity(new Intent(Settings.ACTION_SETTINGS));}catch(Exception ignored){status.setText("Open Developer options using your remote.");}}});body.addView(settings);
        status=RoomUi.text(this,"",14,false);body.addView(status);
        body.addView(RoomUi.text(this,"Enabling access only checks the connection. Room changes packages after you review and apply a cleanup in the editor. Every change is recorded for restoration.",12,false));
        Button back=RoomUi.button(this,"Back to Room Studio",false);back.setOnClickListener(v->finish());body.addView(back);
        ScrollView scroll=new ScrollView(this);scroll.addView(body);setContentView(scroll);enable.requestFocus();
    }
    private void refresh(){if(status==null)return;try{JSONObject state=maintenance.state(),job=state.getJSONObject("job");boolean busy="running".equals(job.optString("status"));enable.setEnabled(!busy);status.setText(busy?job.optString("message"):state.getBoolean("accessReady")?"You’re connected. Open the editor to review cleanup or restore changes.":job.optString("status").equals("failed")?job.optString("message"):state.getString("accessMessage"));}catch(Exception e){status.setText("Open Room again to check the connection.");}handler.postDelayed(tick,1000);}
    @Override protected void onResume(){super.onResume();handler.post(tick);}@Override protected void onPause(){handler.removeCallbacks(tick);super.onPause();}
}
