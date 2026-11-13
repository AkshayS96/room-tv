package com.room.tv;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.util.LruCache;
import java.io.ByteArrayOutputStream;

/** Small cached copies of the same installed app banners used by the native grid. */
final class RoomArtwork {
    private static final LruCache<String, byte[]> cache = new LruCache<>(32);
    static synchronized byte[] get(Context context, String pkg) throws Exception {
        byte[] cached=cache.get(pkg); if(cached!=null)return cached;
        ResolveInfo activity=null;
        for(ResolveInfo candidate:context.getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER).setPackage(pkg),0)) {
            if(pkg.equals(context.getPackageName()) && !candidate.activityInfo.name.equals(RoomConnectActivity.class.getName()))continue;
            activity=candidate;break;
        }
        if(activity==null)for(ResolveInfo candidate:context.getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(pkg),0)){activity=candidate;break;}
        if(activity==null)throw new IllegalArgumentException("App artwork unavailable.");
        Drawable drawable=AppAdapter.loadBanner(context,context.getPackageManager(),activity);boolean banner=drawable!=null && AppAdapter.isBannerShaped(drawable.getIntrinsicWidth(),drawable.getIntrinsicHeight());
        if(!banner)drawable=activity.loadIcon(context.getPackageManager());
        Bitmap bitmap=Bitmap.createBitmap(320,180,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(bitmap);canvas.drawColor(Color.rgb(21,32,43));
        if(banner){int width=drawable.getIntrinsicWidth(),height=drawable.getIntrinsicHeight();float scale=width>0&&height>0?Math.max(320f/width,180f/height):1;int w=width>0?Math.round(width*scale):320,h=height>0?Math.round(height*scale):180;drawable.setBounds((320-w)/2,(180-h)/2,(320+w)/2,(180+h)/2);}
        else drawable.setBounds(108,25,212,129);
        drawable.draw(canvas);
        if(!banner){Paint text=new Paint(Paint.ANTI_ALIAS_FLAG);text.setColor(Color.WHITE);text.setTextAlign(Paint.Align.CENTER);text.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));text.setTextSize(20);String label=activity.loadLabel(context.getPackageManager()).toString();canvas.drawText(label.length()>24?label.substring(0,24):label,160,160,text);}
        ByteArrayOutputStream out=new ByteArrayOutputStream();bitmap.compress(Bitmap.CompressFormat.PNG,100,out);bitmap.recycle();byte[] data=out.toByteArray();cache.put(pkg,data);return data;
    }
}
