package com.room.tv;

import org.json.*;
import java.util.*;
import java.security.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Optional local parent lock. Credentials never appear in API status or layout backups. */
final class RoomParents {
    interface Store { String get(String key,String fallback); void put(String key,String value) throws Exception; }
    interface Clock { long now(); }
    private final Store store; private final Clock clock;
    private final Map<String,Long> sessions=new HashMap<>();
    RoomParents(Store store,Clock clock){this.store=store;this.clock=clock;}
    synchronized boolean configured(){return !store.get("parent_credentials","").isEmpty();}
    synchronized JSONObject policy() throws Exception {return new JSONObject(store.get("parent_policy","{\"enabled\":false,\"apps\":[]}"));}
    synchronized boolean active(){try{return policy().getBoolean("enabled");}catch(Exception e){return configured();}}
    synchronized boolean allows(String pkg){if("com.room.tv".equals(pkg)||!active())return true;try{JSONArray apps=policy().getJSONArray("apps");for(int i=0;i<apps.length();i++)if(pkg.equals(apps.getString(i)))return true;}catch(Exception ignored){}return false;}
    synchronized boolean authorized(String token){Long until=sessions.get(token);return !configured() || (until!=null&&until>clock.now());}
    boolean canWrite(String method,String path,String token){if(method.equals("GET")||method.equals("HEAD")||method.equals("POST")&&path.equals("/api/parents/unlock"))return true;if(path.equals("/api/parents/pin"))return authorized(token);return !active()||authorized(token);}
    private static String hash(String pin,byte[] salt)throws Exception{
        PBEKeySpec spec=new PBEKeySpec(pin.toCharArray(),salt,120000,256);
        try{return Base64.getEncoder().encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded());}finally{spec.clearPassword();}
    }
    synchronized void setPin(String pin)throws Exception{
        if(!pin.matches("[0-9]{6,12}"))throw new IllegalArgumentException("Use a parent PIN with 6 to 12 digits.");
        byte[] salt=new byte[16];new SecureRandom().nextBytes(salt);
        String credentials=Base64.getEncoder().encodeToString(salt)+":"+hash(pin,salt);
        store.put("parent_failures","0");store.put("parent_blocked_until","0");
        store.put("parent_credentials",credentials);sessions.clear();
    }
    synchronized String unlock(String pin)throws Exception{
        long blocked=Long.parseLong(store.get("parent_blocked_until","0"));
        if(blocked>clock.now())throw new IllegalArgumentException("Too many attempts. Try again in a minute.");
        String[] parts=store.get("parent_credentials","").split(":");
        boolean valid=pin.matches("[0-9]{6,12}")&&parts.length==2&&MessageDigest.isEqual(hash(pin,Base64.getDecoder().decode(parts[0])).getBytes(java.nio.charset.StandardCharsets.US_ASCII),parts[1].getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        if(!valid){int failures=Integer.parseInt(store.get("parent_failures","0"))+1;store.put("parent_failures",String.valueOf(failures>=5?0:failures));if(failures>=5)store.put("parent_blocked_until",String.valueOf(clock.now()+60000));throw new IllegalArgumentException("That parent PIN is incorrect.");}
        store.put("parent_failures","0");
        sessions.entrySet().removeIf(e->e.getValue()<=clock.now());if(sessions.size()>=16)sessions.clear();
        byte[] bytes=new byte[32];new SecureRandom().nextBytes(bytes);String token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);sessions.put(token,clock.now()+15*60*1000);return token;
    }
    synchronized void lock(String token){sessions.remove(token);}
    synchronized void removePin()throws Exception{store.put("parent_policy","{\"enabled\":false,\"apps\":[]}");store.put("parent_credentials","");sessions.clear();}
    synchronized JSONObject status(String token)throws Exception{return new JSONObject().put("configured",configured()).put("unlocked",authorized(token)).put("enabled",active()).put("apps",policy().getJSONArray("apps"));}
    synchronized void savePolicy(JSONObject input,Set<String> available)throws Exception{
        if(!configured())throw new IllegalArgumentException("Set a parent PIN first.");
        if(!(input.opt("enabled") instanceof Boolean)||!(input.opt("apps") instanceof JSONArray))throw new IllegalArgumentException("Choose the kids home apps.");
        JSONArray apps=input.getJSONArray("apps");Set<String> unique=new HashSet<>();
        if(apps.length()>100 || (input.getBoolean("enabled")&&apps.length()==0))throw new IllegalArgumentException("Choose at least one app for the kids home.");
        for(int i=0;i<apps.length();i++){String pkg=apps.getString(i);if(!available.contains(pkg)||!unique.add(pkg))throw new IllegalArgumentException("Choose installed apps once each.");}
        store.put("parent_policy",new JSONObject().put("enabled",input.getBoolean("enabled")).put("apps",apps).toString());
    }
}
