package com.room.tv;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import org.json.JSONObject;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Backgrounds are decoded/rasterized once off the UI thread, then drawn as one GPU texture. */
final class RoomBackground {
    interface Result { void complete(Drawable drawable, String error); }
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private static final ExecutorService WORK=Executors.newSingleThreadExecutor(r->new Thread(()->{android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);r.run();},"room-background"));
    private static final LruCache<String,Bitmap> CACHE=new LruCache<String,Bitmap>(8*1024*1024){@Override protected int sizeOf(String key,Bitmap bitmap){return bitmap.getByteCount();}};
    static void load(Context source,JSONObject configuration,Result result) {
        Context context=source.getApplicationContext();
        WORK.execute(()->{
            try {
                JSONObject pack=configuration.optJSONObject("themePack");String wallpaper=pack==null?"":pack.optString("wallpaper","");String[] palette=RoomLayout.palette(configuration);
                String key=wallpaper.isEmpty()?java.util.Arrays.toString(palette):wallpaper;
                Bitmap bitmap=CACHE.get(key);
                if(bitmap==null){
                    if(!wallpaper.isEmpty())bitmap=RoomWallpapers.bitmap(context,pack);
                    else{
                        bitmap=Bitmap.createBitmap(480,270,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(bitmap);Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
                        int[] colors=new int[]{Color.parseColor(palette[0]),Color.parseColor(palette[1]),Color.parseColor(palette[2])};
                        paint.setShader(new LinearGradient(52.5f,-52.5f,427.5f,322.5f,colors,null,Shader.TileMode.CLAMP));canvas.drawRect(0,0,480,270,paint);
                    }
                    if(bitmap==null)throw new java.io.IOException("The wallpaper could not be decoded.");
                    CACHE.put(key,bitmap);
                }
                Drawable drawable=new Texture(bitmap);MAIN.post(()->result.complete(drawable,null));
            }catch(Exception failure){android.util.Log.e("Room","Background could not be rendered",failure);MAIN.post(()->result.complete(null,"Could not display this wallpaper. Try another photo."));}
        });
    }
    private static final class Texture extends Drawable {
        private final Bitmap bitmap;private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);private final BitmapShader shader;private final Matrix matrix=new Matrix();
        Texture(Bitmap bitmap){this.bitmap=bitmap;shader=new BitmapShader(bitmap,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);paint.setShader(shader);}
        @Override protected void onBoundsChange(Rect b){float scale=Math.max(b.width()/(float)bitmap.getWidth(),b.height()/(float)bitmap.getHeight());matrix.setScale(scale,scale);matrix.postTranslate(b.left+(b.width()-bitmap.getWidth()*scale)/2f,b.top+(b.height()-bitmap.getHeight()*scale)/2f);shader.setLocalMatrix(matrix);}
        @Override public void draw(Canvas canvas){canvas.drawRect(getBounds(),paint);}
        @Override public void setAlpha(int alpha){paint.setAlpha(alpha);invalidateSelf();}
        @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}
        @Override public int getOpacity(){return PixelFormat.OPAQUE;}
    }
}
