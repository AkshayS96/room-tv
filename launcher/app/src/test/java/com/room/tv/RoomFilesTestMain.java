package com.room.tv;
import org.json.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.TimeUnit;

public final class RoomFilesTestMain {
    static int checks;static void check(boolean yes,String message){if(!yes)throw new AssertionError(message);checks++;System.out.println("PASS "+message);}
    interface Attempt{void run()throws Exception;}static void fails(Attempt action,String message)throws Exception{try{action.run();}catch(Exception expected){check(true,message);return;}throw new AssertionError(message);}
    static JSONObject named(JSONObject listing,String name)throws Exception{JSONArray items=listing.getJSONArray("entries");for(int i=0;i<items.length();i++)if(items.getJSONObject(i).getString("name").equals(name))return items.getJSONObject(i);throw new AssertionError("Missing "+name);}
    static String plan(RoomFiles files,JSONObject item)throws Exception{return files.plan(new JSONArray().put(item.getString("id")),"owner").getString("id");}
    public static void main(String[] args)throws Exception{
        Path work=Files.createTempDirectory("room-file-tests"),root=Files.createDirectory(work.resolve("shared")),bin=Files.createDirectory(work.resolve("bin"));long[] now={10000};
        Path stat=bin.resolve("stat"),link=bin.resolve("readlink");
        Files.writeString(stat,"#!/usr/bin/env python3\nimport os,sys\ns=os.lstat(sys.argv[-1]);print('%x|%d|%d|%d|%d'%(s.st_mode,s.st_size,s.st_mtime,s.st_ino,s.st_dev))\n");stat.toFile().setExecutable(true);
        Files.writeString(link,"#!/usr/bin/env python3\nimport sys\nsys.exit(1)\n");link.toFile().setExecutable(true);
        RoomFiles.Shell shell=command->{ProcessBuilder pb=new ProcessBuilder("/bin/sh","-c",command.replace("/storage/emulated/0",root.toString()));pb.environment().put("PATH",bin+":"+System.getenv("PATH"));pb.redirectErrorStream(true);Process p=pb.start();String output=new String(p.getInputStream().readAllBytes(),StandardCharsets.UTF_8);if(!p.waitFor(10,TimeUnit.SECONDS)){p.destroyForcibly();throw new Exception("Timed out");}return output;};
        RoomFiles files=new RoomFiles(shell,()->now[0]);
        try{
            Files.writeString(root.resolve("movie.mp4"),"sample video");Files.createDirectory(root.resolve("Download"));Files.createDirectory(root.resolve("Android"));
            String unusual="photo's $dollar 雪.jpg";Files.writeString(root.resolve(unusual),"photo");Files.writeString(root.resolve("-leading.apk"),"apk");Files.writeString(root.resolve(".hidden.txt"),"hidden");
            Path outside=work.resolve("outside.txt");Files.writeString(outside,"keep");Files.createSymbolicLink(root.resolve("outside-link"),outside);Files.createSymbolicLink(root.resolve("escape"),work);
            JSONObject listing=files.list("internal","",0,"owner");check(listing.getJSONArray("entries").length()==6,"file listing works without readlink; symlinks are omitted");
            check(named(listing,unusual).getString("name").equals(unusual),"UTF-8, quotes and shell characters survive listing");check(named(listing,"Android").getBoolean("blocked"),"Android app folder is shown as protected");
            fails(()->files.plan(new JSONArray().put(named(listing,"Android").getString("id")),"owner"),"protected Android folder cannot become a deletion plan");
            fails(()->files.list("internal","Android/data",0,"owner"),"private app folders cannot be browsed");
            fails(()->files.list("internal","../",0,"owner"),"path traversal is rejected");fails(()->files.list("internal","/data",0,"owner"),"absolute paths are rejected");fails(()->files.list("../../data","",0,"owner"),"arbitrary storage roots are rejected");
            fails(()->files.list("internal","escape",0,"owner"),"symlinked parent cannot escape shared storage");
            JSONObject photo=named(listing,unusual);fails(()->files.plan(new JSONArray().put(photo.getString("id")),"another"),"a different browser cannot review another listing's file handles");
            String id=plan(files,photo);fails(()->files.remove(id,"another"),"another browser cannot apply a file review");
            check(files.remove(id,"owner").getInt("deleted")==1&&!Files.exists(root.resolve(unusual)),"confirmed unusual filename is deleted exactly");check(Files.exists(outside),"files outside shared storage remain untouched");fails(()->files.remove(id,"owner"),"file deletion review cannot be replayed");
            JSONObject empty=named(listing,"Download");check(files.remove(plan(files,empty),"owner").getInt("deleted")==1,"empty folders can be removed without recursion");
            Files.createDirectory(root.resolve("full"));Files.writeString(root.resolve("full/keep.txt"),"keep");JSONObject full=named(files.list("internal","",0,"owner"),"full");JSONObject result=files.remove(plan(files,full),"owner");check(result.getInt("deleted")==0&&result.getJSONArray("failed").length()==1&&Files.exists(root.resolve("full/keep.txt")),"nonempty folders report failure and preserve their files");
            JSONObject movie=named(files.list("internal","",0,"owner"),"movie.mp4");String changed=plan(files,movie);Files.writeString(root.resolve("movie.mp4"),"new content of a different size");check(files.remove(changed,"owner").getInt("deleted")==0&&Files.exists(root.resolve("movie.mp4")),"file changed after review is preserved");
            movie=named(files.list("internal","",0,"owner"),"movie.mp4");String symlink=plan(files,movie);Files.delete(root.resolve("movie.mp4"));Files.createSymbolicLink(root.resolve("movie.mp4"),outside);check(files.remove(symlink,"owner").getInt("deleted")==0&&Files.readString(outside).equals("keep"),"file swapped for a symlink cannot delete its target");
            JSONObject leading=named(files.list("internal","",0,"owner"),"-leading.apk");check(files.remove(plan(files,leading),"owner").getInt("deleted")==1,"leading dashes cannot become command options");
            JSONObject hidden=named(files.list("internal","",0,"owner"),".hidden.txt");String expired=plan(files,hidden);now[0]+=300001;fails(()->files.remove(expired,"owner"),"expired file deletion plans are rejected");check(Files.exists(root.resolve(".hidden.txt")),"expired plan leaves original file intact");
            for(int i=0;i<160;i++)Files.writeString(root.resolve(String.format("page-%03d.txt",i)),"x");JSONObject first=files.list("internal","",0,"owner"),second=files.list("internal","",150,"owner");check(first.getJSONArray("entries").length()==150&&first.getBoolean("more")&&second.getJSONArray("entries").length()>0,"large folders use bounded pagination");
            fails(()->files.list("internal","",1,"owner"),"invalid page offsets are rejected");
            check(files.roots().getJSONObject(0).getString("id").equals("internal"),"discovery returns an allowed TV storage root");
        }finally{try(var paths=Files.walk(work)){paths.sorted(Comparator.reverseOrder()).forEach(path->{try{Files.deleteIfExists(path);}catch(Exception ignored){}});}}
        System.out.println(checks+" shared storage checks passed.");
    }
}
