package com.room.tv;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Static images are downloaded once, bounded, validated and kept in private storage. */
final class RoomWallpapers {
    static boolean bundled(String value) { return value.equals("alpine") || value.equals("dunes"); }
    static File file(Context context, String url) throws Exception {
        StringBuilder id = new StringBuilder(); for (byte b : MessageDigest.getInstance("SHA-256").digest(url.getBytes(StandardCharsets.UTF_8))) id.append(String.format(Locale.ROOT,"%02x",b&255));
        return new File(new File(context.getFilesDir(),"room-wallpapers"),id+".img");
    }
    static InputStream open(Context context, JSONObject pack) throws Exception {
        String value = pack.optString("wallpaper", "");
        return bundled(value) ? context.getAssets().open("studio/wallpapers/"+value+".jpg") : new FileInputStream(file(context,value));
    }
    static Bitmap bitmap(Context context, JSONObject pack) throws Exception {
        BitmapFactory.Options options = new BitmapFactory.Options(); options.inJustDecodeBounds = true;
        try(InputStream in=open(context,pack)){BitmapFactory.decodeStream(in,null,options);}
        options.inSampleSize=1; while(options.outWidth/options.inSampleSize>1600 || options.outHeight/options.inSampleSize>900) options.inSampleSize*=2;
        options.inJustDecodeBounds=false; options.inPreferredConfig=Bitmap.Config.ARGB_8888;
        try(InputStream in=open(context,pack)){return BitmapFactory.decodeStream(in,null,options);}
    }
    static void verifyReady(Context context,JSONObject pack)throws Exception{
        if(pack==null||!pack.has("wallpaper"))return;
        if(pack.has("wallpapers")){for(int i=0;i<pack.getJSONArray("wallpapers").length();i++)verifyReady(context,RoomThemeSpec.frame(pack,i));return;}
        String value=pack.getString("wallpaper");
        if(!bundled(value)&&!file(context,value).isFile())throw new IllegalArgumentException("Download or import this theme on the TV before applying it.");
        try(InputStream in=open(context,pack)){BitmapFactory.Options options=new BitmapFactory.Options();options.inJustDecodeBounds=true;BitmapFactory.decodeStream(in,null,options);if(options.outWidth<=0||options.outHeight<=0)throw new IOException("This wallpaper cannot be read. Download the theme again.");}
    }
    static synchronized void prepare(Context context, JSONObject pack) throws Exception {
        if(pack==null || !pack.has("wallpaper"))return;
        if(pack.has("wallpapers")){for(int i=0;i<pack.getJSONArray("wallpapers").length();i++)prepare(context,RoomThemeSpec.frame(pack,i));return;}
        if(bundled(pack.getString("wallpaper"))){try(InputStream in=open(context,pack)){BitmapFactory.Options options=new BitmapFactory.Options();options.inJustDecodeBounds=true;BitmapFactory.decodeStream(in,null,options);if(options.outWidth<=0||options.outHeight<=0)throw new IOException("This wallpaper is missing from the installed Room build.");}return;}
        String address=pack.getString("wallpaper"); File target=file(context,address); if(target.isFile())return;
        if(address.startsWith("upload:"))throw new IllegalArgumentException("Upload this wallpaper to this TV first.");
        URI uri=new URI(address); boolean local=false;
        for(InetAddress resolved:InetAddress.getAllByName(uri.getHost())){
            if(resolved.isLoopbackAddress() || resolved.isLinkLocalAddress() || resolved.isAnyLocalAddress() || resolved.isMulticastAddress())throw new IllegalArgumentException("That wallpaper address is unavailable.");
            local|=resolved.isSiteLocalAddress();
        }
        if(local && !BuildConfig.DEBUG&&!RoomThemeSource.localAsset(uri))throw new IllegalArgumentException("Use a public wallpaper source.");
        if(!"https".equals(uri.getScheme()) && !((BuildConfig.DEBUG||RoomThemeSource.localAsset(uri)) && local && uri.getHost().matches("[0-9.]+")))throw new IllegalArgumentException("Use HTTPS for wallpapers.");
        File dir=target.getParentFile();
        File[] existing=dir.listFiles();long used=0;if(existing!=null)for(File item:existing)if(item.isFile())used+=item.length();
        if(used>96L*1024*1024 || context.getFilesDir().getUsableSpace()<8L*1024*1024)throw new IOException("The TV needs more free storage before another wallpaper can be added."); if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Wallpaper storage unavailable.");
        File temporary=new File(dir,target.getName()+".tmp"); HttpURLConnection connection=(HttpURLConnection)uri.toURL().openConnection();
        try{
            connection.setInstanceFollowRedirects(false);connection.setConnectTimeout(5000);connection.setReadTimeout(8000);connection.setRequestProperty("Accept","image/jpeg,image/png,image/webp");
            if(connection.getResponseCode()!=200 || connection.getContentLengthLong()>2097152)throw new IOException("Use a wallpaper smaller than 2 MB. Redirects are not followed.");
            try(InputStream in=connection.getInputStream();FileOutputStream out=new FileOutputStream(temporary)){
                byte[] buffer=new byte[8192];int count,total=0;while((count=in.read(buffer))!=-1){total+=count;if(total>2097152)throw new IOException("Wallpaper is too large.");out.write(buffer,0,count);}out.getFD().sync();
            }
            BitmapFactory.Options options=new BitmapFactory.Options();options.inJustDecodeBounds=true;BitmapFactory.decodeFile(temporary.getAbsolutePath(),options);
            if(!Arrays.asList("image/jpeg","image/png","image/webp").contains(options.outMimeType) || options.outWidth<320 || options.outHeight<180 || options.outWidth>4096 || options.outHeight>4096 || (long)options.outWidth*options.outHeight>12582912)throw new IOException("Choose a JPEG, PNG or WebP wallpaper up to 4096 pixels and 12 megapixels.");
            if(!temporary.renameTo(target))throw new IOException("Could not keep the wallpaper.");
        }finally{connection.disconnect();temporary.delete();}
    }
    static synchronized String upload(Context context,String encoded)throws Exception{
        if(encoded.length()>1048576 || !encoded.matches("[A-Za-z0-9+/]+={0,2}"))throw new IllegalArgumentException("Choose a smaller JPEG wallpaper.");
        byte[] bytes;try{bytes=Base64.getDecoder().decode(encoded);}catch(IllegalArgumentException bad){throw new IllegalArgumentException("This image upload is invalid.");}
        if(bytes.length>786432)throw new IllegalArgumentException("The optimized wallpaper must be smaller than 768 KB.");
        BitmapFactory.Options options=new BitmapFactory.Options();options.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(bytes,0,bytes.length,options);
        if(!"image/jpeg".equals(options.outMimeType)||options.outWidth<320||options.outHeight<180||options.outWidth>2560||options.outHeight>1440)throw new IllegalArgumentException("Upload a JPEG between 320 × 180 and 2560 × 1440.");
        StringBuilder digest=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))digest.append(String.format(Locale.ROOT,"%02x",b&255));
        String reference="upload:"+digest;File target=file(context,reference),dir=target.getParentFile();
        if(target.isFile())return reference;
        long used=0;File[] files=dir.listFiles();if(files!=null)for(File item:files)used+=item.length();
        if(used+bytes.length>96L*1024*1024||context.getFilesDir().getUsableSpace()<8L*1024*1024)throw new IOException("Free some TV storage before adding another wallpaper.");
        if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Wallpaper storage unavailable.");
        File temp=new File(dir,target.getName()+".tmp");try{try(FileOutputStream out=new FileOutputStream(temp)){out.write(bytes);out.getFD().sync();}if(!temp.renameTo(target))throw new IOException("Could not keep this wallpaper.");}finally{temp.delete();}
        return reference;
    }
}
