package com.room.tv;
import org.json.*;
import java.util.*;
public final class RoomStateTestMain {
    static int checks;static void check(boolean yes,String name){if(!yes)throw new AssertionError(name);checks++;System.out.println("PASS "+name);}
    static final class Store implements RoomState.Store{final Map<String,String> values=new HashMap<>();int writes;boolean fail;public String get(String k,String fallback){return values.getOrDefault(k,fallback);}public boolean commit(Map<String,String> next){writes++;if(fail)return false;values.putAll(next);return true;}}
    public static void main(String[]args)throws Exception{
        Store store=new Store();RoomState state=new RoomState(store);for(int i=0;i<40;i++){state.configuration();state.revision();}check(store.writes==0,"rendering does not write state");
        JSONObject forest=RoomLocalApi.validateConfig(new JSONObject().put("theme","forest"));state.save(forest,1);check(state.revision()==2&&store.writes==1,"layout and revision save atomically");
        check(!state.save(forest,2)&&store.writes==1,"unchanged layouts do not write");
        try{state.save(new JSONObject(),1);throw new AssertionError("stale");}catch(IllegalStateException expected){}check(state.configuration().getString("theme").equals("forest"),"stale writes preserve the current layout");
        store.fail=true;try{state.save(new JSONObject().put("theme","dusk"),2);throw new AssertionError("failed");}catch(IllegalStateException expected){}check(state.revision()==2&&state.configuration().getString("theme").equals("forest"),"storage failure keeps the last committed state");
        store.fail=false;RoomState restart=new RoomState(store);check(restart.configuration().getString("theme").equals("forest"),"current settings survive restart");
        for(int i=0;i<30;i++)restart.save(new JSONObject().put("greeting","Room "+i),restart.revision());
        check(store.values.keySet().equals(Set.of("studio_config","local_revision")),"no previous layouts or history are stored after repeated changes");
        try{restart.save(new JSONObject().put("columns",50),restart.revision());throw new AssertionError("invalid");}catch(IllegalArgumentException expected){}check(restart.configuration().getInt("columns")==5,"invalid settings cannot partially save");
        System.out.println(checks+" current-state checks passed.");
    }
}
