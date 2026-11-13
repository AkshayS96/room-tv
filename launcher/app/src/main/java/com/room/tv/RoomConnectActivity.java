package com.room.tv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import org.json.*;

/** Consumer setup: the TV hosts the editor; everything else is managed there. */
public class RoomConnectActivity extends Activity {
    private RoomLocalServer server;
    private TextView address, status,setupStatus;private LinearLayout setup,editor;private boolean customizeFirst,settingHome,choosingHome,leftForHomeSelection,homeOpened;
    private String homeJobId="",homeTarget="";
    private WebView qr;private LinearLayout qrContainer;private boolean qrAttempted;
    private String qrUrl = "";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refresh = this::update;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state); server = RoomLocalServer.get(this); server.startAsync();
        if(state!=null){choosingHome=state.getBoolean("choosingHome");settingHome=state.getBoolean("settingHome");leftForHomeSelection=state.getBoolean("leftForHomeSelection");customizeFirst=state.getBoolean("customizeFirst");homeJobId=state.getString("homeJobId","");homeTarget=state.getString("homeTarget","");}
        LinearLayout body = RoomUi.page(this);
        body.addView(RoomUi.text(this,"room.",20,true));
        setup=RoomUi.column(this);body.addView(setup);
        setup.addView(RoomUi.text(this,"Use Room as your TV’s Home screen",30,true));
        setup.addView(RoomUi.text(this,"Press Home on your remote to return here.",18,false));
        Button setHome=RoomUi.button(this,"Set as default home screen",true);setHome.setOnClickListener(v->chooseHome());setup.addView(setHome);
        Button later=RoomUi.button(this,"Customize first",false);later.setOnClickListener(v->{customizeFirst=true;updateSections();});setup.addView(later);
        setupStatus=RoomUi.text(this,"",14,false);setup.addView(setupStatus);
        editor=RoomUi.column(this);body.addView(editor);
        editor.addView(RoomUi.text(this,"Customize from your phone or laptop",29,true));
        editor.addView(RoomUi.text(this,"Scan the QR or open this address on the same WiFi.",16,false));
        LinearLayout row = new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL); row.setPadding(0,RoomUi.dp(this,15),0,0); editor.addView(row,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout left = RoomUi.column(this); left.setPadding(0,0,RoomUi.dp(this,30),0); row.addView(left,new LinearLayout.LayoutParams(0,-2,1));
        left.addView(RoomUi.text(this,"OPEN YOUR TV’S EDITOR",10,false));
        address = RoomUi.text(this,"",22,true); left.addView(address);
        status = RoomUi.text(this,"",13,false); left.addView(status);
        Button home = RoomUi.button(this,"Open Home screen",false); home.setOnClickListener(v -> openHome()); left.addView(home);
        LinearLayout right = RoomUi.column(this); right.setGravity(Gravity.CENTER); row.addView(right,new LinearLayout.LayoutParams(RoomUi.dp(this,228),-2));
        qrContainer=right;
        right.addView(RoomUi.text(this,"Scan to open the editor",12,false));
        Button options=RoomUi.button(this,"Editor settings",false);options.setOnClickListener(v->recovery());editor.addView(options);
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true); scroll.addView(body); setContentView(scroll);
        qrUrl=server.address(); drawQr();
        updateSections();if(RoomHomeChoice.selected(this))home.requestFocus();else setHome.requestFocus();
    }
    private void createQr(){if(qrAttempted)return;qrAttempted=true;
        try {
            qr = new WebView(this); qr.setBackgroundColor(Color.WHITE); qr.setFocusable(false); qr.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            qr.getSettings().setJavaScriptEnabled(true); qr.getSettings().setAllowFileAccess(false); qr.getSettings().setAllowContentAccess(false); qr.getSettings().setBlockNetworkLoads(true);
            qr.setWebViewClient(new WebViewClient(){ @Override public boolean shouldOverrideUrlLoading(WebView view,String url){return true;} @Override public void onPageFinished(WebView view,String url){drawQr();} });
            qrContainer.addView(qr,new LinearLayout.LayoutParams(RoomUi.dp(this,210),RoomUi.dp(this,210))); qr.loadUrl("file:///android_asset/studio/qr.html");
        } catch(RuntimeException missing){qr=null;}
    }
    private void updateSections(){boolean selected=RoomHomeChoice.selected(this);setup.setVisibility(selected||customizeFirst?View.GONE:View.VISIBLE);editor.setVisibility(selected||customizeFirst?View.VISIBLE:View.GONE);if(selected||customizeFirst)createQr();}
    private void openHome(){openHome(new android.content.ComponentName(this,MainActivity.class));}
    private void openHome(android.content.ComponentName target){
        if(homeOpened)return;homeOpened=true;handler.removeCallbacks(refresh);
        startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setComponent(target).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP));finish();
    }
    private boolean completeHomeSelection(){
        android.content.ComponentName target=android.content.ComponentName.unflattenFromString(homeTarget);
        if(choosingHome&&target!=null&&target.equals(RoomHomeChoice.current(this))){openHome(target);return true;}
        return false;
    }
    private void chooseHome(){
        if(settingHome)return;
        if(!RoomParentUi.unlocked(this)){RoomParentUi.require(this,this::chooseHome);return;}
        choosingHome=true;homeTarget=new android.content.ComponentName(this,MainActivity.class).flattenToString();
        if(completeHomeSelection())return;
        RoomHomeChoice.rememberCurrent(this);
        if(RoomHomeChoice.openPicker(this))return;
        try{RoomMaintenance maintenance=server.maintenance();if(maintenance.accessReady()){
            homeJobId=maintenance.setDefaultHome().optString("id");settingHome=true;setupStatus.setText("Setting your Home screen…");handler.removeCallbacks(refresh);handler.post(refresh);return;
        }}
        catch(Exception failure){choosingHome=false;setupStatus.setText(failure.getMessage());return;}
        new AlertDialog.Builder(this).setTitle("One-time TV setup").setMessage("This TV needs an extra setup step to change its Home screen.").setPositiveButton("Open setup",(d,w)->startActivity(new Intent(this,RoomOptimizeActivity.class))).setNegativeButton("Later",(d,w)->choosingHome=false).setOnCancelListener(d->choosingHome=false).show();
    }
    private void drawQr(){if(qr!=null&&!qrUrl.isEmpty()){String link=RoomConnectionLink.url(RoomDiscovery.website(),qrUrl);if(!link.isEmpty())qr.evaluateJavascript("if(window.RoomQR)window.RoomQR("+JSONObject.quote(link)+")",null);}}
    private void update(){
        if(homeOpened||isFinishing()||completeHomeSelection())return;
        if(settingHome){try{
            JSONObject job=server.maintenance().currentJob();
            if(!homeJobId.equals(job.optString("id"))||!job.optString("status").equals("running")){
                homeChangeFailed(job.optString("status").equals("failed")?job.optString("message"):"The TV did not change its Home screen. Try again.");
            }
        }catch(Exception failure){homeChangeFailed(failure.getMessage());}}
        updateSections();
        String url=server.address(),friendly=server.discovery.localUrl();address.setText(!server.enabled()?"Browser editing is off":url.isEmpty()?"Waiting for your home network…":friendly.isEmpty()?url:friendly);
        status.setText(!server.enabled()?"Browser editing is off. Turn it on in editor settings.":!server.error().isEmpty()?server.error():friendly.isEmpty()?"Ready. Open this address on the same WiFi. No code or sign in.":"Same WiFi only. You can also open "+url);
        if(!url.equals(qrUrl)){qrUrl=url;drawQr();}handler.postDelayed(refresh,settingHome?200:2000);
    }
    private void homeChangeFailed(String message){settingHome=false;choosingHome=false;setupStatus.setText(message);new AlertDialog.Builder(this).setTitle("Couldn’t switch Home screen").setMessage(message).setPositiveButton("OK",null).show();}
    private void switchHome(String id){
        if(!RoomParentUi.unlocked(this)){RoomParentUi.require(this,()->switchHome(id));return;}
        if(settingHome)return;
        try{homeTarget=id;homeJobId=server.maintenance().switchHome(id,false).optString("id");choosingHome=true;settingHome=true;handler.removeCallbacks(refresh);handler.post(refresh);}
        catch(Exception failure){homeChangeFailed(failure.getMessage());}
    }
    private void showHomeChoices(){
        try{
            org.json.JSONArray choices=RoomHomeChoice.status(this).getJSONArray("choices");java.util.List<org.json.JSONObject> targets=new java.util.ArrayList<>();
            for(int i=0;i<choices.length();i++)if(!choices.getJSONObject(i).getBoolean("current"))targets.add(choices.getJSONObject(i));
            targets.sort((a,b)->Boolean.compare(b.optBoolean("previous"),a.optBoolean("previous")));
            if(targets.isEmpty())throw new IllegalStateException("No other Home app is installed on this TV.");
            String[] labels=new String[targets.size()];for(int i=0;i<labels.length;i++){org.json.JSONObject choice=targets.get(i);labels[i]=choice.getString("name")+(choice.optBoolean("previous")?" · Previous":choice.optBoolean("system")?" · System":"")+(!choice.getBoolean("enabled")?" · Turn on":"");}
            new AlertDialog.Builder(this).setTitle("Switch Home screen").setItems(labels,(d,index)->{
                org.json.JSONObject choice=targets.get(index);String id=choice.optString("id");
                if(choice.optBoolean("enabled"))switchHome(id);
                else new AlertDialog.Builder(this).setTitle("Use "+choice.optString("name")+"?").setMessage("This turns the launcher back on and makes it your Home screen. Room stays installed.").setPositiveButton("Use Home screen",(dialog,which)->switchHome(id)).setNegativeButton("Cancel",null).show();
            }).setNegativeButton("Cancel",null).show();
        }catch(Exception failure){new AlertDialog.Builder(this).setMessage(failure.getMessage()).setPositiveButton("OK",null).show();}
    }
    private void recovery(){
        if(!RoomParentUi.unlocked(this)){RoomParentUi.require(this,this::recovery);return;}
        java.util.List<String> labels=new java.util.ArrayList<>();java.util.List<Runnable> actions=new java.util.ArrayList<>();
        if(!RoomHomeChoice.selected(this)){labels.add("Set as default home screen");actions.add(this::chooseHome);}
        labels.add("Switch Home screen");actions.add(this::showHomeChoices);
        labels.add("Undo Room’s last app change");actions.add(()->new AlertDialog.Builder(this).setTitle("Undo app changes?").setPositiveButton("Undo",(dialog,which)->{try{server.maintenance().recoverCleanup();startActivity(new Intent(this,RoomOptimizeActivity.class));}catch(Exception e){new AlertDialog.Builder(this).setMessage(e.getMessage()).setPositiveButton("OK",null).show();}}).setNegativeButton("Cancel",null).show());
        labels.add(server.enabled()?"Turn off browser editing":"Turn on browser editing");actions.add(()->{server.setEnabled(!server.enabled());qrUrl=server.address();drawQr();});
        labels.add(server.discovery.enabled()?"Turn off local discovery":"Turn on local discovery");actions.add(()->server.discovery.setEnabled(!server.discovery.enabled()));
        new AlertDialog.Builder(this).setTitle("Editor settings").setItems(labels.toArray(new String[0]),(d,index)->actions.get(index).run()).show();
    }
    @Override protected void onResume(){
        super.onResume();if(completeHomeSelection())return;
        if(leftForHomeSelection&&!settingHome){choosingHome=false;leftForHomeSelection=false;}
        handler.removeCallbacks(refresh);handler.post(refresh);
    }
    @Override protected void onPause(){if(choosingHome)leftForHomeSelection=true;handler.removeCallbacks(refresh);super.onPause();}
    @Override protected void onSaveInstanceState(Bundle state){
        state.putBoolean("choosingHome",choosingHome);state.putBoolean("settingHome",settingHome);state.putBoolean("leftForHomeSelection",leftForHomeSelection);state.putBoolean("customizeFirst",customizeFirst);state.putString("homeJobId",homeJobId);state.putString("homeTarget",homeTarget);super.onSaveInstanceState(state);
    }
    @Override protected void onDestroy(){handler.removeCallbacks(refresh);if(qr!=null){qr.stopLoading();qr.destroy();}super.onDestroy();}
}
