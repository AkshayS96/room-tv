package com.room.tv;
import java.net.*;
/** Only the API configured in the APK can use a private HTTP address for local development. */
final class RoomThemeSource {
    static URI catalog()throws Exception{
        String source=BuildConfig.PUBLIC_THEME_API_URL;if(source.isEmpty())return null;
        URI uri=new URI(source);if(source.length()>2048||uri.getHost()==null||uri.getRawUserInfo()!=null||uri.getRawQuery()!=null||uri.getRawFragment()!=null)throw new IllegalArgumentException("Invalid public theme API address.");
        boolean local=false;for(InetAddress address:InetAddress.getAllByName(uri.getHost())){if(address.isLoopbackAddress()||address.isLinkLocalAddress()||address.isAnyLocalAddress()||address.isMulticastAddress())throw new IllegalArgumentException("Invalid public theme API address.");local|=address.isSiteLocalAddress();}
        if(local&&!BuildConfig.ALLOW_LOCAL_THEME_API||!"https".equals(uri.getScheme())&&!(local&&BuildConfig.ALLOW_LOCAL_THEME_API&&"http".equals(uri.getScheme())&&uri.getHost().matches("[0-9.]+")))throw new IllegalArgumentException("Use HTTPS for the public theme API.");
        return uri;
    }
    static boolean localAsset(URI image){
        if(!BuildConfig.ALLOW_LOCAL_THEME_API)return false;
        try{URI api=catalog();return api!=null&&api.getScheme().equals(image.getScheme())&&api.getHost().equals(image.getHost())&&api.getPort()==image.getPort()&&image.getRawUserInfo()==null;}catch(Exception invalid){return false;}
    }
    static String bundledImage(String image){
        try{URI uri=new URI(image),api=catalog();if(api!=null&&api.getScheme().equals(uri.getScheme())&&api.getHost().equals(uri.getHost())&&api.getPort()==uri.getPort()){if("/wallpapers/alpine.jpg".equals(uri.getPath()))return "alpine";if("/wallpapers/dunes.jpg".equals(uri.getPath()))return "dunes";}}catch(Exception ignored){}
        return image;
    }
}
