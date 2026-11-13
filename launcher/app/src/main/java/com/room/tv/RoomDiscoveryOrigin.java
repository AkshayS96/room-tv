package com.room.tv;
import java.net.URI;
/** Only neutral discovery metadata gets these extra local-development origins. */
final class RoomDiscoveryOrigin {
    static boolean allows(String origin,String website,boolean localDevelopment){
        if(website!=null&&!website.isEmpty()&&website.equals(origin))return true;
        if(!localDevelopment||origin==null)return false;
        try {
            URI uri=new URI(origin);
            if(!"http".equals(uri.getScheme())||uri.getRawUserInfo()!=null||uri.getRawQuery()!=null||uri.getRawFragment()!=null||!uri.getRawPath().isEmpty())return false;
            String host=uri.getHost();boolean loopback="localhost".equals(host)||"127.0.0.1".equals(host)||"[::1]".equals(host)||"::1".equals(host);
            int expectedPort=4317;
            if(website!=null&&!website.isEmpty()){URI configured=new URI(website);if("http".equals(configured.getScheme())&&configured.getPort()>=4317&&configured.getPort()<=4327)expectedPort=configured.getPort();}
            return loopback&&uri.getPort()==expectedPort;
        }catch(Exception invalid){return false;}
    }
}
