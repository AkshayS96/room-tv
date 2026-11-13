package com.room.tv;
import android.app.*;
import android.widget.*;
import android.text.InputType;

/** Native escape to parent controls, with a short-lived unlock and no bypass button. */
final class RoomParentUi {
    private static volatile String token="";
    static void accept(android.content.Context context,String value){if(RoomLocalServer.get(context).parents.authorized(value))token=value;}
    static boolean unlocked(Activity activity){RoomParents parents=RoomLocalServer.get(activity).parents;return !parents.active()||parents.authorized(token);}
    static boolean guard(Activity activity){if(unlocked(activity))return false;LinearLayout body=RoomUi.page(activity);body.addView(RoomUi.text(activity,"Parent access",28,true));Button unlock=RoomUi.button(activity,"Unlock with parent PIN",true);unlock.setOnClickListener(v->require(activity,activity::recreate));body.addView(unlock);activity.setContentView(body);require(activity,activity::recreate);return true;}
    static void require(Activity activity,Runnable next){
        if(unlocked(activity)){next.run();return;}
        EditText pin=new EditText(activity);pin.setHint("Parent PIN");pin.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        AlertDialog dialog=new AlertDialog.Builder(activity).setTitle("Parent access").setView(pin).setNegativeButton("Cancel",(d,w)->{}).setPositiveButton("Unlock",null).create();
        dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String value=pin.getText().toString();pin.setText("");pin.setEnabled(false);dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
            new Thread(()->{try{String result=RoomLocalServer.get(activity).parents.unlock(value);activity.runOnUiThread(()->{token=result;dialog.dismiss();next.run();});}catch(Exception e){activity.runOnUiThread(()->{pin.setEnabled(true);dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);pin.setError(e.getMessage());});}},"room-parent-unlock").start();
        }));dialog.show();
    }
}
