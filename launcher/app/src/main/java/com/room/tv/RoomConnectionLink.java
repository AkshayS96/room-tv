package com.room.tv;

import java.net.URI;
import java.net.URLEncoder;

/** Carry the TV address in a browser-only fragment, never a website query or backend directory. */
final class RoomConnectionLink {
    static String url(String website,String address) {
        try {
            URI local=new URI(address);
            String host=local.getHost();
            if(!"http".equals(local.getScheme())||host==null||!host.matches("[0-9]+(?:\\.[0-9]+){3}")||
                    local.getRawUserInfo()!=null||local.getRawQuery()!=null||local.getRawFragment()!=null||
                    !local.getRawPath().isEmpty()||local.getPort()<4317||local.getPort()>4327)return "";
            String[] parts=host.split("\\.");int[] ip=new int[4];
            for(int n=0;n<4;n++){ip[n]=Integer.parseInt(parts[n]);if(ip[n]>255)return "";}
            if(!(ip[0]==10||ip[0]==192&&ip[1]==168||ip[0]==172&&ip[1]>=16&&ip[1]<=31))return "";
            URI site=new URI(website==null?"":website);
            String name=site.getHost();
            if(!"https".equals(site.getScheme())||name==null||!name.contains(".")||name.endsWith(".local")||
                    name.endsWith(".localhost")||name.matches("[0-9.]+")||name.contains(":")||
                    site.getRawUserInfo()!=null||site.getRawQuery()!=null||site.getRawFragment()!=null||
                    !(site.getRawPath().isEmpty()||site.getRawPath().equals("/")))return address;
            String origin=new URI("https",null,name,site.getPort(),null,null,null).toString();
            return origin+"/#tv="+URLEncoder.encode(address,"UTF-8");
        }catch(Exception invalid){return "";}
    }
}
