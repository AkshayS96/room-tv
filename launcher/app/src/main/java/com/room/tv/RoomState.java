package com.room.tv;

import org.json.JSONObject;
import java.util.LinkedHashMap;
import java.util.Map;

/** A single atomic transaction owns only the current layout and its revision. */
final class RoomState {
    interface Store { String get(String key, String fallback); boolean commit(Map<String,String> values); }
    private final Store store;
    RoomState(Store store) { this.store=store; }
    synchronized JSONObject configuration() throws Exception { return RoomLocalApi.validateConfig(new JSONObject(store.get("studio_config","{}"))); }
    synchronized long revision() {
        long value=Long.parseLong(store.get("local_revision","1"));
        if(value<1 || value==Long.MAX_VALUE)throw new IllegalStateException("The saved TV settings could not be read.");
        return value;
    }
    synchronized boolean save(JSONObject input,long expected) throws Exception {
        long current=revision(); if(current!=expected)throw new IllegalStateException("This layout changed in another browser. Load it again first.");
        JSONObject config=RoomLocalApi.validateConfig(input),before=configuration();
        if(config.toString().equals(before.toString()))return false;
        Map<String,String> values=new LinkedHashMap<>();values.put("studio_config",config.toString());values.put("local_revision",String.valueOf(current+1));
        if(!store.commit(values))throw new IllegalStateException("The TV could not save that layout. Its previous layout is intact.");
        return true;
    }
}
