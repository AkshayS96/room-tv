package com.room.tv;

import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Runs against the same local API and HTTP parser that are packaged in the APK. */
public final class RoomLocalApiTestMain {
    static int checks;
    static void check(boolean condition, String name) { if (!condition) throw new AssertionError(name); checks++; System.out.println("PASS " + name); }
    static final class Store implements RoomLocalApi.Store {
        final Map<String, String> values = new HashMap<>();
        public String get(String k, String fallback) { return values.getOrDefault(k, fallback); }
        public void put(String k, String v) { values.put(k, v); }
        public void saveLayout(JSONObject config, long revision) { values.put("studio_config", config.toString()); values.put("local_revision", String.valueOf(revision)); }
        public JSONObject device() throws Exception { return new JSONObject().put("id", "local").put("name", get("local_name", "Test TV")).put("config", new JSONObject(get("studio_config", "{}"))).put("revision", Long.parseLong(get("local_revision", "1"))); }
        public boolean allowsDiscoveryOrigin(String origin){return RoomDiscoveryOrigin.allows(origin,"https://room.example",true);}
        public boolean allowsHost(String host) { return host.equals("192.168.1.5:4317"); }
    }
    static Map<String, String> headers(String cookie) {
        Map<String, String> h = new HashMap<>(); h.put("host", "192.168.1.5:4317"); h.put("origin", "http://192.168.1.5:4317"); h.put("content-type", "application/json"); h.put("cookie", cookie); return h;
    }
    static String cookie(RoomLocalApi.Response r) { return r.headers.get("Set-Cookie").split(";", 2)[0]; }
    static JSONObject json(RoomLocalApi.Response r) throws Exception { return new JSONObject(new String(r.body, StandardCharsets.UTF_8)); }
    static RoomLocalApi.Response request(RoomLocalApi api, String method, String path, String cookie, String body) { return api.handle(method, path, headers(cookie), body, "192.168.1.73"); }
    static boolean badHttp(String raw) { try { RoomHttpServer.readRequest(new ByteArrayInputStream(raw.getBytes(StandardCharsets.UTF_8))); return false; } catch (IOException expected) { return true; } }
    public static void main(String[] args) throws Exception {
        String direct="http://192.168.1.5:4317",link=RoomConnectionLink.url("https://room.example",direct);
        java.net.URI publicLink=new java.net.URI(link);
        check(link.equals("https://room.example/#tv=http%3A%2F%2F192.168.1.5%3A4317"),"production QR opens permission guidance with a local numeric target");
        check(publicLink.getRawQuery()==null&&publicLink.getPath().equals("/"),"TV address never enters the website request path or query");
        check(RoomConnectionLink.url("http://192.168.1.73:4317",direct).equals(direct),"local development keeps direct offline QR access");
        check(RoomConnectionLink.url("",direct).equals(direct),"unconfigured website keeps direct offline QR access");
        for(String invalid:new String[]{"http://8.8.8.8:4317","http://192.168.1.5:9000","http://user@192.168.1.5:4317","http://192.168.1.5:4317/api/session","javascript:alert(1)"})check(RoomConnectionLink.url("https://room.example",invalid).isEmpty(),"QR rejects unsafe target "+invalid);
        Store store = new Store(); RoomLocalApi api = new RoomLocalApi(store);
        check(json(request(api, "GET", "/api/session", "", "")).getJSONArray("devices").length() == 1, "opening the TV address immediately returns its layout without cookies");
        check(json(request(api, "GET", "/api/session", "", "")).getString("access").equals("local-network"), "access mode explicitly reports local network");
        check(request(api, "POST", "/api/pair", "", "{}").status == 404, "there is no pairing code endpoint");
        check(request(api, "GET", "/api/browsers", "", "").status == 404, "there are no browser approvals to manage");
        Map<String, String> evil = headers(""); evil.put("origin", "https://attacker.example");
        check(api.handle("PUT", "/api/devices/local/config", evil, "{}", "192.168.1.73").status == 403, "foreign websites cannot change the TV");
        check(api.handle("GET", "/api/session", evil, "", "192.168.1.73").status == 403, "foreign origin cannot read the TV state");
        for(String local:new String[]{"http://localhost:4317","http://127.0.0.1:4317","http://[::1]:4317"}){
            check(RoomDiscoveryOrigin.allows(local,"http://192.168.1.73:4317",true),"local development discovery accepts "+local);
            check(!RoomDiscoveryOrigin.allows(local,"https://room.example",false),"production discovery rejects loopback origin "+local);
        }
        for(String invalid:new String[]{"http://localhost.evil:4317","http://localhost:4318","http://localhost:4317/path","http://user@localhost:4317","http://localhost:4317?x=1","null"})check(!RoomDiscoveryOrigin.allows(invalid,"https://room.example",true),"discovery rejects invalid development origin "+invalid);
        Map<String,String> development=headers("");development.put("origin","http://localhost:4317");
        check(api.handle("GET","/api/discovery",development,"","192.168.1.73").status==200,"localhost can read neutral discovery metadata in development");
        check(api.handle("GET","/api/session",development,"","192.168.1.73").status==403,"localhost discovery grant cannot read TV configuration");
        check(api.handle("PUT","/api/devices/local/config",development,"{}","192.168.1.73").status==403,"localhost discovery grant cannot change TV configuration");
        Map<String,String> website=headers("");website.put("origin","https://room.example");
        RoomLocalApi.Response discovery=api.handle("GET","/api/discovery",website,"","192.168.1.73");
        check(discovery.status==200&&"https://room.example".equals(discovery.headers.get("Access-Control-Allow-Origin")),"only Room website can read neutral discovery metadata");
        check(!json(discovery).has("config")&&!json(discovery).has("apps"),"discovery does not expose TV layout or apps");
        check(api.handle("GET","/api/session",website,"","192.168.1.73").status==403,"discovery CORS does not grant website access to full session");
        check(api.handle("PUT","/api/devices/local/config",website,"{}","192.168.1.73").status==403,"discovery CORS does not permit website mutations");
        check(api.handle("GET","/api/discovery",evil,"","192.168.1.73").status==403,"unrelated website cannot discover this TV");
        check(api.handle("OPTIONS","/api/discovery",website,"","192.168.1.73").status==204,"discovery handles read-only CORS preflight");
        check(api.handle("POST","/api/discovery",website,"{}","192.168.1.73").status==403,"discovery rejects cross-origin POST");
        evil = headers(""); evil.put("host", "attacker.example:4317");
        check(api.handle("GET", "/api/session", evil, "", "192.168.1.73").status == 403, "DNS rebinding host rejected");
        evil = headers(""); evil.remove("origin");
        check(api.handle("PUT", "/api/devices/local/config", evil, "{}", "192.168.1.73").status == 403, "mutations still require the TV origin");
        JSONObject desired = new JSONObject().put("theme", "forest").put("dnsMode", "family").put("background_command", "unsafe");
        JSONObject body = new JSONObject().put("revision", 1).put("config", desired);
        RoomLocalApi.Response save = request(api, "PUT", "/api/devices/local/config", "", body.toString());
        check(save.status == 200 && json(save).getJSONObject("device").getLong("revision") == 2, "a local browser can save with no code or cookie");
        check(!save.headers.containsKey("Set-Cookie"), "saving creates no browser credentials");
        check(!new JSONObject(store.get("studio_config", "{}")).has("background_command"), "unsupported config keys never reach the launcher");
        check(json(api.handle("GET", "/api/session", headers(""), "", "192.168.1.99")).getJSONArray("devices").getJSONObject(0).getJSONObject("config").getString("theme").equals("forest"), "another phone on the LAN immediately sees the saved layout");
        check(request(api, "PUT", "/api/devices/local/config", "", body.toString()).status == 409, "a stale browser cannot overwrite a newer layout");
        body.put("revision", 2).put("config", new JSONObject().put("dnsMode", "custom").put("dnsHostname", "https://invalid.example"));
        check(request(api, "PUT", "/api/devices/local/config", "", body.toString()).status == 400 && store.get("local_revision", "").equals("2"), "invalid settings cannot partially modify layout");
        check(RoomHttpServer.localAddress(java.net.InetAddress.getByName("192.168.1.99")), "home network accepted");
        check(!RoomHttpServer.localAddress(java.net.InetAddress.getByName("8.8.8.8")), "public source address rejected");
        check(!RoomHttpServer.localAddress(java.net.InetAddress.getByName("169.254.1.1")), "link local source rejected");
        String start = "GET /api/session HTTP/1.1\r\nHost: 192.168.1.5:4317\r\n";
        check(RoomHttpServer.readRequest(new ByteArrayInputStream((start + "\r\n").getBytes(StandardCharsets.US_ASCII))).path.equals("/api/session"), "HTTP parser accepts a normal browser request");
        check(RoomHttpServer.readRequest(new ByteArrayInputStream("OPTIONS /api/discovery HTTP/1.1\r\nHost: 192.168.1.5:4317\r\n\r\n".getBytes(StandardCharsets.US_ASCII))).method.equals("OPTIONS"),"discovery OPTIONS reaches the API through the real HTTP parser");
        check(badHttp(start + "Host: evil.example\r\n\r\n"), "duplicate Host rejected");
        check(badHttp(start + "Transfer-Encoding: chunked\r\n\r\n"), "ambiguous HTTP framing rejected");
        check(badHttp("PUT /api/devices/local/config HTTP/1.1\r\nHost: 192.168.1.5:4317\r\nContent-Length: 65537\r\n\r\n"), "oversized bodies rejected before allocation");
        String imageBody="x".repeat(70000);
        check(RoomHttpServer.readRequest(new ByteArrayInputStream(("POST /api/wallpapers/upload HTTP/1.1\r\nHost: 192.168.1.5:4317\r\nContent-Length: 70000\r\n\r\n"+imageBody).getBytes(StandardCharsets.US_ASCII))).body.length()==70000,"wallpaper upload has its own bounded body allowance");
        check(badHttp("POST /api/wallpapers/upload HTTP/1.1\r\nHost: 192.168.1.5:4317\r\nContent-Length: 1100001\r\n\r\n"),"wallpaper uploads above their limit are rejected before allocation");
        check(badHttp("POST /api/parents/unlock HTTP/1.1\r\nHost: 192.168.1.5:4317\r\nContent-Length: 70000\r\n\r\n"+imageBody),"larger image allowance does not enlarge unrelated endpoints");
        check(badHttp(start + "X-Header: " + "x".repeat(3000) + "\r\n\r\n"), "unbounded header lines rejected");
        RoomLocalApi restarted = new RoomLocalApi(store);
        check(json(request(restarted, "GET", "/api/session", "", "")).getJSONArray("devices").getJSONObject(0).getLong("revision") == 2, "restart keeps the layout and needs no approval");
        if (args.length > 0) {
            JSONArray fixtures = new JSONArray(java.nio.file.Files.readString(java.nio.file.Path.of(args[0])));
            for (int i = 0; i < fixtures.length(); i++) {
                JSONObject fixture = fixtures.getJSONObject(i); boolean valid = true; JSONObject config = null;
                try { config = RoomLocalApi.validateConfig(fixture.getJSONObject("input")); } catch (Exception invalid) { valid = false; }
                check(valid == fixture.getBoolean("valid"), "web/native validation agrees: " + fixture.getString("name"));
                if (valid) check(config.similar(fixture.getJSONObject("expected")), "web/native normalized config agrees: " + fixture.getString("name"));
            }
        }
        System.out.println(checks + " direct-TV checks passed.");
    }
}
