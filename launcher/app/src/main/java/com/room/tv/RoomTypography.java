package com.room.tv;
import android.content.Context;
import android.graphics.Typeface;
import android.view.*;
import android.widget.TextView;
import org.json.JSONObject;
final class RoomTypography {
    private static String source="",rawSource="";private static Typeface face;
    private static final java.util.Map<View,String> applied=new java.util.WeakHashMap<>();
    static synchronized void apply(View root){
        Context context=root.getContext();String raw=context.getSharedPreferences(RoomNetwork.PREFS,Context.MODE_PRIVATE).getString("studio_config","{}");
        String font=source.isEmpty()?"rounded":source;if(!raw.equals(rawSource)){rawSource=raw;font="rounded";try{JSONObject pack=new JSONObject(raw).optJSONObject("themePack");if(pack!=null)font=pack.optString("font","rounded");}catch(Exception ignored){}}
        if(face==null||!source.equals(font)){source=font;face=font.equals("serif")?Typeface.create("serif",Typeface.NORMAL):font.equals("clean")?Typeface.create("sans-serif",Typeface.NORMAL):context.getResources().getFont(R.font.outfit);}
        if(source.equals(applied.get(root)))return;walk(root,face);applied.put(root,source);
    }
    private static void walk(View view,Typeface font){if(view instanceof TextView){TextView text=(TextView)view;int style=text.getTypeface()==null?Typeface.NORMAL:text.getTypeface().getStyle();if(android.os.Build.VERSION.SDK_INT>=28&&text.getTypeface()!=null)text.setTypeface(Typeface.create(font,text.getTypeface().getWeight(),text.getTypeface().isItalic()));else text.setTypeface(font,style);}if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++)walk(group.getChildAt(i),font);}}
}
