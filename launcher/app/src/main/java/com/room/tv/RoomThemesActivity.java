package com.room.tv;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.widget.*;
import org.json.*;

/** The same offline theme library is available with the remote or the editor. */
public class RoomThemesActivity extends Activity {
    @Override public void onCreate(Bundle state){
        super.onCreate(state);if(RoomParentUi.guard(this))return;RoomLocalServer server=RoomLocalServer.get(this);LinearLayout body=RoomUi.page(this);
        body.addView(RoomUi.text(this,"room.   /   THEMES",17,true));body.addView(RoomUi.text(this,"Find your kind of calm.",28,true));body.addView(RoomUi.text(this,"Add a theme to this TV. Download or import more from the browser editor. ",14,false));
        try{
            JSONArray catalog=server.maintenance().themes.catalog();LinearLayout row=null;
            for(int i=0;i<catalog.length();i++){
                if(i%2==0){row=new LinearLayout(this);body.addView(row);}
                JSONObject pack=catalog.getJSONObject(i);LinearLayout card=RoomUi.column(this);card.setPadding(RoomUi.dp(this,14),RoomUi.dp(this,10),RoomUi.dp(this,14),RoomUi.dp(this,12));
                JSONArray colors=pack.getJSONArray("colors");GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{Color.parseColor(colors.getString(0)),Color.parseColor(colors.getString(1)),Color.parseColor(colors.getString(2))});bg.setCornerRadius(RoomUi.dp(this,14));card.setBackground(bg);
                LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(0,-2,1);params.setMargins(RoomUi.dp(this,5),RoomUi.dp(this,5),RoomUi.dp(this,5),RoomUi.dp(this,5));row.addView(card,params);
                if (pack.has("wallpaper")) {
                    ImageView image = new ImageView(this); image.setScaleType(ImageView.ScaleType.CENTER_CROP); card.addView(image,new LinearLayout.LayoutParams(-1,RoomUi.dp(this,100)));
                    new Thread(() -> {try{android.graphics.Bitmap bitmap=RoomWallpapers.bitmap(this,pack);runOnUiThread(()->{if(!isDestroyed())image.setImageBitmap(bitmap);});}catch(Exception ignored){}},"room-theme-preview").start();
                }
                card.addView(RoomUi.text(this,pack.getString("name"),20,true));card.addView(RoomUi.text(this,pack.getString("description"),12,false));Button use=RoomUi.button(this,"Add & use theme",true);card.addView(use);
                use.setOnClickListener(v->{try{JSONObject installed=server.maintenance().themes.fromLibrary(pack.getString("id"));server.applyTheme(installed);new AlertDialog.Builder(this).setMessage("Theme saved on this TV. Return to your home screen to enjoy it.").setPositiveButton("OK",null).show();}catch(Exception e){new AlertDialog.Builder(this).setMessage(e.getMessage()).setPositiveButton("OK",null).show();}});
            }
        }catch(Exception e){body.addView(RoomUi.text(this,"The theme library could not be opened. Try the editor or reopen Room.",14,false));}
        Button back=RoomUi.button(this,"Back to Room Studio",false);back.setOnClickListener(v->finish());body.addView(back);ScrollView scroll=new ScrollView(this);scroll.addView(body);setContentView(scroll);
    }
}
