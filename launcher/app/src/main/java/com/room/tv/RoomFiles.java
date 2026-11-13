package com.room.tv;

import org.json.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Shared-storage file browser. No recursive removal, arbitrary roots or symlink traversal. */
final class RoomFiles {
    interface Shell {String run(String command)throws Exception;}
    interface Clock {long now();}
    private final Shell shell;private final Clock clock;
    private final Map<String,JSONObject> entries=new LinkedHashMap<>(),plans=new HashMap<>();
    RoomFiles(Shell shell,Clock clock){this.shell=shell;this.clock=clock;}
    static String quote(String value){return "'"+value.replace("'","'\\''")+"'";}
    static String relative(String value){
        if(value==null||value.length()>1024||value.startsWith("/")||value.matches("(?s).*[\\x00-\\x1f\\x7f].*"))throw new IllegalArgumentException("Choose a shared-storage folder.");
        if(value.isEmpty())return value;
        String[] parts=value.split("/",-1);if(parts.length>12||value.getBytes(StandardCharsets.UTF_8).length>512)throw new IllegalArgumentException("This folder path is too long.");for(String part:parts)if(part.isEmpty()||part.equals(".")||part.equals(".."))throw new IllegalArgumentException("That path is unavailable.");
        if(parts[0].equalsIgnoreCase("Android")||parts[0].equalsIgnoreCase(".android_secure"))throw new IllegalArgumentException("Android app folders are protected.");
        return value;
    }
    static String base(String root){
        if(root.equals("internal"))return "/storage/emulated/0";
        if(root.matches("[A-Fa-f0-9]{4}-[A-Fa-f0-9]{4}"))return "/storage/"+root;
        throw new IllegalArgumentException("Choose TV storage or a connected USB drive.");
    }
    // Paths are UTF-8 encoded before entering the ASCII ADB command transport.
    private static String decode(String name,String value){return name+"=$(printf %s "+quote(Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8)))+" | base64 -d); ";}
    static String enter(String root,String directory){
        relative(directory);String b=base(root);
        String script="base="+quote(b)+"; root=$(cd -P \"$base\" && pwd -P) || exit 1; [ -d \"$root\" ] || exit 1; here=\"$base\"; ";
        for(String part:directory.isEmpty()?new String[0]:directory.split("/"))script+=decode("part",part)+"here=\"$here/$part\"; [ ! -L \"$here\" ] || exit 1; ";
        return script+"cd -P \"$here\" || exit 1; actual=$(pwd -P); case \"$actual\" in \"$root\"|\"$root\"/*) ;; *) exit 1;; esac; ";
    }
    JSONArray roots()throws Exception{
        String output=shell.run("for p in /storage/emulated/0 /storage/????-????; do [ -d \"$p\" ] || continue; if [ \"$p\" = /storage/emulated/0 ]; then printf 'ROOM_ROOT|internal\\n'; else printf 'ROOM_ROOT|%s\\n' \"${p##*/}\"; fi; done");
        JSONArray roots=new JSONArray();Set<String> seen=new HashSet<>();
        for(String line:output.split("\n"))if(line.startsWith("ROOM_ROOT|")){String id=line.substring(10);if(id.equals("0"))id="internal";try{base(id);}catch(Exception invalid){continue;}if(seen.add(id))roots.put(new JSONObject().put("id",id).put("name",id.equals("internal")?"TV storage":"USB "+id));}
        return roots;
    }
    synchronized JSONObject list(String root,String path,int offset,String owner)throws Exception{
        relative(path);if(offset<0||offset>10000||offset%150!=0)throw new IllegalArgumentException("Choose a valid page.");
        String cmd=enter(root,path)+"printf 'ROOM_LIST_OK\\n'; n=0; for e in ./* ./.[!.]* ./..?*; do [ -e \"$e\" ] || continue; [ ! -L \"$e\" ] || continue; [ -f \"$e\" ] || [ -d \"$e\" ] || continue; n=$((n+1)); [ \"$n\" -gt "+offset+" ] || continue; [ \"$n\" -le "+(offset+150)+" ] || { printf 'ROOM_MORE\\n'; break; }; printf 'ROOM_FILE|'; stat -c '%f|%s|%Y|%i|%d' \"$e\" || exit 1; printf %s \"$e\" | base64 | tr -d '\\n'; printf '\\n'; done; printf 'ROOM_LIST_END\\n'";
        String output=shell.run(cmd);if(!output.contains("ROOM_LIST_OK\n")||!output.contains("ROOM_LIST_END\n"))throw new IllegalArgumentException("This folder is unavailable. Refresh storage or reconnect the drive.");
        expire();List<JSONObject> items=new ArrayList<>();String[] lines=output.split("\n");
        for(int i=0;i<lines.length;i++)if(lines[i].startsWith("ROOM_FILE|")){
            String fingerprint=lines[i].substring(10);String[] meta=fingerprint.split("\\|");if(meta.length!=5||i+1>=lines.length)throw new IllegalArgumentException("The TV returned incomplete file details.");
            String name=new String(Base64.getDecoder().decode(lines[++i]),StandardCharsets.UTF_8);if(!name.startsWith("./"))continue;name=name.substring(2);
            if(name.contains("/"))continue;String child=path.isEmpty()?name:path+"/"+name;boolean blocked=false;try{relative(child);}catch(Exception protectedPath){blocked=true;}
            int mode=Integer.parseInt(meta[0],16)&0xf000;boolean directory=mode==0x4000;if(!directory&&mode!=0x8000)continue;
            String id=UUID.randomUUID().toString();JSONObject entry=new JSONObject().put("id",id).put("name",name).put("directory",directory).put("bytes",directory?0:Long.parseLong(meta[1])).put("modifiedAt",Long.parseLong(meta[2])*1000).put("path",child).put("blocked",blocked);
            entries.put(id,new JSONObject(entry.toString()).put("root",root).put("parent",path).put("fingerprint",fingerprint).put("owner",owner).put("expires",clock.now()+300000));items.add(entry);
        }
        while(entries.size()>1200)entries.remove(entries.keySet().iterator().next());
        items.sort((a,b)->a.optBoolean("directory")!=b.optBoolean("directory")?(a.optBoolean("directory")?-1:1):a.optString("name").compareToIgnoreCase(b.optString("name")));
        return new JSONObject().put("root",root).put("path",path).put("offset",offset).put("more",output.contains("ROOM_MORE\n")).put("entries",new JSONArray(items));
    }
    private void expire(){entries.values().removeIf(e->e.optLong("expires")<clock.now());plans.values().removeIf(e->e.optLong("expires")<clock.now());}
    synchronized JSONObject plan(JSONArray ids,String owner)throws Exception{
        expire();if(ids.length()==0||ids.length()>50)throw new IllegalArgumentException("Select up to 50 files or empty folders.");
        Set<String> seen=new HashSet<>();JSONArray chosen=new JSONArray();long bytes=0;
        for(int i=0;i<ids.length();i++){String id=ids.getString(i);JSONObject entry=entries.get(id);if(!seen.add(id)||entry==null||!owner.equals(entry.optString("owner"))||entry.optBoolean("blocked"))throw new IllegalArgumentException("Refresh the folder and select the files again.");relative(entry.getString("path"));chosen.put(new JSONObject(entry.toString()));bytes+=entry.getLong("bytes");}
        if(plans.size()>=16)throw new IllegalStateException("Finish another file review first.");
        String id=UUID.randomUUID().toString();JSONObject plan=new JSONObject().put("id",id).put("owner",owner).put("expires",clock.now()+300000).put("entries",chosen);plans.put(id,plan);
        JSONArray review=new JSONArray();for(int i=0;i<chosen.length();i++){JSONObject e=chosen.getJSONObject(i);review.put(new JSONObject().put("name",e.getString("name")).put("directory",e.getBoolean("directory")).put("bytes",e.getLong("bytes")));}
        return new JSONObject().put("id",id).put("entries",review).put("bytes",bytes);
    }
    synchronized JSONObject remove(String id,String owner)throws Exception{
        expire();JSONObject plan=plans.get(id);if(plan==null||!owner.equals(plan.optString("owner")))throw new IllegalArgumentException("This file review expired. Select the files again.");plans.remove(id);
        int deleted=0;long bytes=0;JSONArray failed=new JSONArray(),items=plan.getJSONArray("entries");
        for(int i=0;i<items.length();i++){JSONObject item=items.getJSONObject(i);
            String cmd=enter(item.getString("root"),item.getString("parent"))+decode("name",item.getString("name"))+"[ ! -L \"./$name\" ] || exit 1; actual=$(stat -c '%f|%s|%Y|%i|%d' \"./$name\") || exit 1; [ \"$actual\" = "+quote(item.getString("fingerprint"))+" ] || { printf 'ROOM_CHANGED\\n'; exit 1; }; "+(item.getBoolean("directory")?"rmdir":"rm")+" -- \"./$name\" && printf 'ROOM_DELETED\\n'";
            try{String output=shell.run(cmd);if(!output.contains("ROOM_DELETED\n"))throw new IllegalArgumentException(output.contains("ROOM_CHANGED")?"File changed after review":"Folder is not empty, or deletion was refused");deleted++;bytes+=item.getLong("bytes");entries.remove(item.getString("id"));}
            catch(Exception failure){failed.put(new JSONObject().put("name",item.getString("name")).put("error",failure.getMessage()==null?"Could not delete":failure.getMessage()));}
        }
        return new JSONObject().put("deleted",deleted).put("bytes",bytes).put("failed",failed);
    }
}
