package com.room.tv;

import org.json.JSONArray;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Locale;
import java.util.regex.Pattern;

/** Direct local network access. The TV owns configuration; there are no pairing credentials. */
final class RoomLocalApi {
    interface Store {
        String get(String key, String fallback);
        void put(String key, String value) throws Exception;
        void saveLayout(JSONObject config, long revision) throws Exception;
        JSONObject device() throws Exception;
        boolean allowsHost(String host);
        default boolean allowsDiscoveryOrigin(String origin){return false;}
        default JSONObject discovery() throws Exception{return new JSONObject().put("type","room-tv").put("version",1);}
        default Response authorize(String method,String path,Map<String,String> headers){return null;}
        default Response action(String method, String path, JSONObject input, String owner) throws Exception { return null; }
        default Response actionWithHeaders(String method,String path,JSONObject input,String owner,Map<String,String> headers)throws Exception{return action(method,path,input,owner);}
    }
    static final class Response {
        final int status; final byte[] body; final Map<String, String> headers = new HashMap<>();
        Response(int status, String body) { this.status = status; this.body = body.getBytes(StandardCharsets.UTF_8); headers.put("Content-Type", "application/json; charset=utf-8"); }
        Response(int status, byte[] body, Map<String, String> headers) { this.status = status; this.body = body; this.headers.putAll(headers); }
    }
    private static final Pattern PACKAGE = Pattern.compile("[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+");
    private static final Pattern HOSTNAME = Pattern.compile("(?i)(?=.{1,253}$)(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z](?:[a-z0-9-]{0,61}[a-z0-9])?");
    private final Store store;
    RoomLocalApi(Store store) { this.store = store; }
    private static final class Problem extends Exception {
        final int status; Problem(int status, String message) { super(message); this.status = status; }
    }
    static Response json(int status, JSONObject body) { return new Response(status, body.toString()); }
    private static JSONObject object(String raw) throws Exception { return new JSONObject(raw); }
    synchronized Response handle(String method, String path, Map<String, String> headers, String raw, String ip) {
        try {
            String host = headers.getOrDefault("host", "");
            if (!store.allowsHost(host)) throw new Problem(403, "Open the TV's local address shown in Room Studio.");
            String origin = "http://" + host;
            if(path.equals("/api/discovery")&&(method.equals("GET")||method.equals("OPTIONS"))){
                String caller=headers.getOrDefault("origin",origin);
                if(!caller.equals(origin)&&!store.allowsDiscoveryOrigin(caller))throw new Problem(403,"Use the Room website or this TV’s editor.");
                Response found=method.equals("OPTIONS")?new Response(204,""):json(200,store.discovery());
                found.headers.put("Cache-Control","no-store");found.headers.put("Vary","Origin");
                if(!caller.equals(origin)){found.headers.put("Access-Control-Allow-Origin",caller);found.headers.put("Access-Control-Allow-Methods","GET");}
                return found;
            }
            if (headers.containsKey("origin") && !origin.equals(headers.get("origin"))) throw new Problem(403, "Open the editor at the TV address.");
            if (!method.equals("GET") && !method.equals("HEAD")) {
                if (!origin.equals(headers.get("origin"))) throw new Problem(403, "Open this editor directly on the TV's address.");
                if (!headers.getOrDefault("content-type", "").startsWith("application/json")) throw new Problem(415, "Send JSON data.");
            }
            Response denied=store.authorize(method,path,headers);if(denied!=null)return denied;
            if (path.equals("/api/health") && method.equals("GET")) return json(200, object("{\"ok\":true,\"mode\":\"direct-tv\"}"));
            // Opening the TV address is sufficient. The transport accepts private LAN addresses only.
            // Host and Origin checks still prevent unrelated websites from issuing browser commands.
            if (path.equals("/api/session") && method.equals("GET")) {
                return json(200, new JSONObject().put("devices", new JSONArray().put(store.device())).put("serverUrl", origin).put("sessionScope", "this-tv").put("localMode", true).put("access", "local-network"));
            }
            if (path.equals("/api/devices/local") && method.equals("GET")) return json(200, new JSONObject().put("device", store.device()));
            if (path.equals("/api/devices/local/config") && method.equals("PUT")) {
                JSONObject input = object(raw), config = validateConfig(input.getJSONObject("config"));
                Object revision = input.opt("revision"); long current = Long.parseLong(store.get("local_revision", "1"));
                if (!(revision instanceof Number) || ((Number) revision).doubleValue() != current) throw new Problem(409, "This layout changed in another browser. Load the saved layout before applying.");
                store.saveLayout(config, current + 1);
                return json(200, new JSONObject().put("device", store.device()));
            }
            if (path.equals("/api/devices/local") && method.equals("PATCH")) {
                Object name = object(raw).opt("name");
                if (!(name instanceof String) || ((String) name).trim().isEmpty() || ((String) name).length() > 48 || Pattern.compile("[\\x00-\\x1f]").matcher((String) name).find()) throw new Problem(400, "Use a TV name of up to 48 characters.");
                store.put("local_name", ((String) name).trim()); return json(200, new JSONObject().put("device", store.device()));
            }
            Response extension = store.actionWithHeaders(method, path, raw.isEmpty() ? new JSONObject() : object(raw), "lan:" + ip,headers);
            if (extension != null) return extension;
            throw new Problem(404, "That action is unavailable on this TV.");
        } catch (Problem e) { return error(e.status, e.getMessage()); }
        catch (IllegalArgumentException | org.json.JSONException e) { return error(400, "The settings or request are invalid."); }
        catch (Exception e) { return error(500, "The TV could not save that change. Try again."); }
    }
    static Response error(int status, String message) {
        try { return json(status, new JSONObject().put("error", message)); }
        catch (Exception impossible) { return new Response(500, "{}"); }
    }
    static JSONObject validateConfig(JSONObject input) throws Exception {
        JSONObject defaults = new JSONObject("{\"theme\":\"midnight\",\"greeting\":\"\",\"showGreeting\":true,\"showClock\":true,\"showDate\":true,\"showStats\":false,\"clockFormat\":\"12\",\"columns\":5,\"reducedMotion\":false,\"dockApps\":[],\"hiddenApps\":[],\"dnsMode\":\"off\",\"dnsHostname\":\"\",\"themePack\":null}");
        JSONObject config = new JSONObject();
        java.util.Iterator<String> keys = defaults.keys();
        while (keys.hasNext()) {
            String key = keys.next(); Object fallback = defaults.get(key), value = input.has(key) && !input.isNull(key) ? input.get(key) : fallback;
            if (key.equals("themePack")) { if (value != JSONObject.NULL) { if (!(value instanceof JSONObject)) throw new IllegalArgumentException(); value = RoomThemeSpec.validate((JSONObject) value); } }
            else if (fallback instanceof Boolean) { if (!(value instanceof Boolean)) throw new IllegalArgumentException(); }
            else if (key.equals("columns")) { if (!(value instanceof Number) || ((Number) value).doubleValue() != ((Number) value).intValue() || ((Number) value).intValue() < 4 || ((Number) value).intValue() > 7) throw new IllegalArgumentException(); }
            else if (fallback instanceof JSONArray) {
                if (!(value instanceof JSONArray) || ((JSONArray) value).length() > 100) throw new IllegalArgumentException();
                java.util.Set<String> unique = new java.util.HashSet<>();
                for (int i = 0; i < ((JSONArray) value).length(); i++) { Object p = ((JSONArray) value).get(i); if (!(p instanceof String) || !PACKAGE.matcher((String) p).matches() || !unique.add((String) p)) throw new IllegalArgumentException(); }
            } else {
                if (!(value instanceof String)) throw new IllegalArgumentException(); String text = (String) value;
                if (key.equals("theme") && !java.util.Arrays.asList("midnight", "aurora", "dusk", "forest").contains(text)) throw new IllegalArgumentException();
                if (key.equals("clockFormat") && !java.util.Arrays.asList("12", "24").contains(text)) throw new IllegalArgumentException();
                if (key.equals("greeting") && (text.length() > 40 || Pattern.compile("[\\x00-\\x1f]").matcher(text).find())) throw new IllegalArgumentException();
                if (key.equals("dnsMode") && !java.util.Arrays.asList("off", "standard", "family", "custom").contains(text)) throw new IllegalArgumentException();
                if (key.equals("dnsHostname") && !text.isEmpty() && !HOSTNAME.matcher(text).matches()) throw new IllegalArgumentException();
            }
            config.put(key, value);
        }
        JSONArray dock = config.getJSONArray("dockApps"), hidden = config.getJSONArray("hiddenApps");
        if (dock.length() > config.getInt("columns")) throw new IllegalArgumentException();
        for (int i = 0; i < dock.length(); i++) for (int j = 0; j < hidden.length(); j++) if (dock.getString(i).equals(hidden.getString(j))) throw new IllegalArgumentException();
        if (config.getString("dnsMode").equals("custom") && config.getString("dnsHostname").isEmpty()) throw new IllegalArgumentException();
        config.put("dnsHostname", config.getString("dnsHostname").toLowerCase(Locale.ROOT)); return config;
    }
}
