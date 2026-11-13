package com.room.tv;

import org.json.*;
import java.util.*;

/** Durable per-package ownership journal. Installed optional apps, with essential services protected. */
final class RoomCleanupEngine {
    interface Store { String get(String key, String fallback); void put(String key, String value) throws Exception; }
    interface Packages { int state(String pkg) throws Exception; void set(String pkg, int state) throws Exception; default JSONArray inventory() throws Exception { return null; } }
    private final Store store; private final Packages packages; private final JSONArray profile; private final String model;
    RoomCleanupEngine(Store store, Packages packages, JSONArray profile, String model) { this.store = store; this.packages = packages; this.profile = profile; this.model = model; }
    private JSONObject allowed(String pkg) throws Exception { return allowed(pkg, false); }
    private JSONObject allowed(String pkg, boolean recoveryEnable) throws Exception {
        if (!pkg.matches("[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+")) throw new IllegalArgumentException("Invalid app.");
        JSONArray inventory = packages.inventory();
        if (inventory != null) {
            for (int i=0;i<inventory.length();i++) { JSONObject app=inventory.getJSONObject(i); if(pkg.equals(app.getString("package"))) {
                if(app.optBoolean("protected")&&!recoveryEnable)throw new IllegalArgumentException(app.optString("protectedReason","Essential TV service."));
                return app;
            }}
            throw new IllegalArgumentException("That app is not installed. Refresh the app list.");
        }
        for (int i = 0; i < profile.length(); i++) if (pkg.equals(profile.getJSONObject(i).getString("package"))) return profile.getJSONObject(i);
        throw new IllegalArgumentException("That app is outside this TV's reviewed cleanup list.");
    }
    JSONArray candidates() throws Exception {
        JSONArray inventory=packages.inventory();if(inventory!=null)return inventory;
        JSONArray out = new JSONArray(); for (int i = 0; i < profile.length(); i++) {
            JSONObject item = new JSONObject(profile.getJSONObject(i).toString()); int state = packages.state(item.getString("package"));
            item.put("state", state).put("available", state == 0 || state == 1).put("alreadyOff", state >= 2).put("installed", state >= 0); out.put(item);
        } return out;
    }
    JSONObject plan(JSONArray selected, String owner) throws Exception {
        if (selected.length() == 0 || selected.length() > 20) throw new IllegalArgumentException("Choose apps to review first.");
        JSONArray entries = new JSONArray(); Set<String> seen = new HashSet<>();
        for (int i = 0; i < selected.length(); i++) {
            Object value = selected.get(i); if (!(value instanceof String) || !seen.add((String) value)) throw new IllegalArgumentException("Choose each app once.");
            JSONObject info = allowed((String) value); int before = packages.state((String) value);
            if (before != 0 && before != 1) throw new IllegalArgumentException("An app's state changed. Refresh the cleanup list.");
            entries.put(new JSONObject().put("package", value).put("name", info.getString("name")).put("before", before).put("phase", "pending"));
        }
        JSONObject plan = new JSONObject().put("id", UUID.randomUUID().toString()).put("owner", owner).put("model", model).put("expires", System.currentTimeMillis() + 300000).put("entries", entries);
        store.put("cleanup_plan", plan.toString()); return publicPlan(plan);
    }
    JSONObject planChange(String pkg, boolean enabled, String owner) throws Exception {
        JSONObject info = allowed(pkg); int before = packages.state(pkg), after = enabled ? 1 : 3;
        if (before < 0 || before > 4) throw new IllegalArgumentException("This app is unavailable.");
        if ((enabled && before <= 1) || (!enabled && before >= 2)) throw new IllegalArgumentException("This app is already " + (enabled ? "enabled." : "disabled."));
        JSONObject entry = new JSONObject().put("package",pkg).put("name",info.getString("name")).put("before",before).put("after",after).put("phase","pending");
        JSONObject plan = new JSONObject().put("id",UUID.randomUUID().toString()).put("owner",owner).put("model",model).put("expires",System.currentTimeMillis()+300000).put("entries",new JSONArray().put(entry));
        store.put("cleanup_plan",plan.toString()); return publicPlan(plan);
    }
    private JSONObject publicPlan(JSONObject plan) throws Exception { JSONObject copy = new JSONObject(plan.toString()); copy.remove("owner"); return copy; }
    JSONArray history() throws Exception { return new JSONArray(store.get("cleanup_history", "[]")); }
    private void writeRun(JSONObject run) throws Exception {
        JSONArray list = history(), next = new JSONArray(); boolean found = false;
        for (int i = 0; i < list.length(); i++) { JSONObject old = list.getJSONObject(i); if (old.getString("id").equals(run.getString("id"))) { next.put(run); found = true; } else next.put(old); }
        if (!found) { if (next.length() >= 20) throw new IllegalArgumentException("Restore and remove an old cleanup record before starting another."); next.put(run); }
        store.put("cleanup_history", next.toString());
    }
    JSONObject apply(String id, String owner) throws Exception {
        JSONObject plan = new JSONObject(store.get("cleanup_plan", "{}"));
        if (!id.equals(plan.optString("id")) || !owner.equals(plan.optString("owner")) || !model.equals(plan.optString("model")) || plan.optLong("expires") < System.currentTimeMillis()) throw new IllegalArgumentException("This review expired or belongs to another browser. Review the apps again.");
        JSONArray entries = plan.getJSONArray("entries");
        for (int i = 0; i < entries.length(); i++) { JSONObject e = entries.getJSONObject(i); allowed(e.getString("package")); if (packages.state(e.getString("package")) != e.getInt("before")) throw new IllegalArgumentException("An app changed after review. Refresh and review again."); }
        JSONObject run = new JSONObject().put("id", UUID.randomUUID().toString()).put("createdAt", System.currentTimeMillis()).put("model", model).put("status", "running").put("entries", entries);
        writeRun(run); store.put("cleanup_plan", "{}");
        try {
            for (int i = 0; i < entries.length(); i++) {
                JSONObject e = entries.getJSONObject(i); String pkg = e.getString("package");
                if (packages.state(pkg) != e.getInt("before")) throw new IllegalArgumentException("An app changed while cleanup was starting.");
                e.put("phase", "attempting"); writeRun(run);
                int after=e.optInt("after",3);
                packages.set(pkg, after); if (packages.state(pkg) != after) throw new Exception("The TV refused the app change.");
                e.put("phase", "changed"); writeRun(run);
            }
            run.put("status", "complete"); writeRun(run); return run;
        } catch (Exception failure) {
            boolean restored = restoreEntries(run); run.put("status", restored ? "rolled_back" : "needs_restore"); writeRun(run);
            throw new Exception(restored ? "Cleanup stopped. Changes made by Room were restored." : "Cleanup stopped. Some changes still need restoring; open Restore.");
        }
    }
    private boolean restoreEntries(JSONObject run) throws Exception {
        boolean all = true; JSONArray entries = run.getJSONArray("entries");
        for (int i = entries.length() - 1; i >= 0; i--) {
            JSONObject e = entries.getJSONObject(i); String phase = e.getString("phase");
            if (!phase.equals("changed") && !phase.equals("attempting") && !phase.equals("restore_failed")) continue;
            try {
                String pkg = e.getString("package"); int before = e.getInt("before"); allowed(pkg, before==0||before==1);
                if (before < 0 || before > 4) throw new IllegalArgumentException("The original app state is invalid.");
                int current = packages.state(pkg);
                if (current == e.optInt("after",3)) { packages.set(pkg, before); if (packages.state(pkg) != before) throw new Exception("Restore was refused."); e.put("phase", "restored"); }
                else e.put("phase", current == before ? "restored" : "external_change");
            } catch (Exception unavailable) { e.put("phase", "restore_failed"); all = false; }
            writeRun(run);
        } return all;
    }
    JSONObject restore(String id) throws Exception {
        JSONArray list = history(); JSONObject run = null;
        for (int i = 0; i < list.length(); i++) if (id.equals(list.getJSONObject(i).getString("id"))) run = list.getJSONObject(i);
        if (run == null || !model.equals(run.getString("model"))) throw new IllegalArgumentException("This cleanup record is unavailable for this TV.");
        run.put("status", "restoring"); writeRun(run);
        boolean done = restoreEntries(run); run.put("status", done ? "restored" : "needs_restore"); writeRun(run);
        if (!done) throw new Exception("Some apps could not be restored. Keep cleanup access enabled and try again."); return run;
    }
    void delete(String id) throws Exception {
        JSONArray list = history(), next = new JSONArray(); boolean found = false;
        for (int i = 0; i < list.length(); i++) {
            JSONObject run = list.getJSONObject(i); if (!run.getString("id").equals(id)) { next.put(run); continue; }
            found = true; if (!Arrays.asList("restored", "rolled_back").contains(run.getString("status"))) throw new IllegalArgumentException("Restore these changes before deleting their record.");
        }
        if (!found) throw new IllegalArgumentException("That record is unavailable."); store.put("cleanup_history", next.toString());
    }
}
