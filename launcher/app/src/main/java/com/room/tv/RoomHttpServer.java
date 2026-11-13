package com.room.tv;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

/** Bounded HTTP/1.1 transport for the TV's own editor. IPv4 home networks only. */
final class RoomHttpServer implements AutoCloseable {
    interface Handler { RoomLocalApi.Response handle(String method, String path, Map<String, String> headers, String body, String ip) throws Exception; }
    private final Handler handler;
    private final ServerSocket listener;
    private final ThreadPoolExecutor workers = new ThreadPoolExecutor(4, 4, 30, TimeUnit.SECONDS, new ArrayBlockingQueue<>(12),r->{Thread thread=new Thread(r,"room-http-worker");thread.setPriority(Thread.MIN_PRIORITY);return thread;});
    private volatile boolean running = true;
    RoomHttpServer(int port, Handler handler) throws IOException {
        this.handler = handler; listener = new ServerSocket(); listener.setReuseAddress(true);
        listener.bind(new InetSocketAddress(InetAddress.getByName("0.0.0.0"), port), 12);
        Thread accept = new Thread(() -> {
            while (running) try {
                Socket socket = listener.accept();
                if (!localAddress(socket.getInetAddress())) { socket.close(); continue; }
                try { workers.execute(() -> serve(socket)); } catch (RejectedExecutionException full) { socket.close(); }
            } catch (IOException ignored) { if (!running) break; }
        }, "room-local-http"); accept.setDaemon(true); accept.start();
    }
    int port() { return listener.getLocalPort(); }
    static boolean localAddress(InetAddress address) {
        return address instanceof Inet4Address && (address.isSiteLocalAddress() || address.isLoopbackAddress());
    }
    static final class Request {
        final String method, path, body; final Map<String, String> headers;
        Request(String method, String path, Map<String, String> headers, String body) { this.method = method; this.path = path; this.headers = headers; this.body = body; }
    }
    private static String line(InputStream in, int limit) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(); int ch;
        while ((ch = in.read()) != -1) {
            if (ch == '\n') {
                byte[] raw = bytes.toByteArray();
                if (raw.length == 0 || raw[raw.length - 1] != '\r') throw new IOException("Invalid line");
                return new String(raw, 0, raw.length - 1, StandardCharsets.US_ASCII);
            }
            if (ch > 127 || ch == 0 || bytes.size() >= limit) throw new IOException("Invalid line"); bytes.write(ch);
        }
        throw new EOFException();
    }
    static Request readRequest(InputStream in) throws IOException {
        String[] start = line(in, 2048).split(" ");
        if (start.length != 3 || !start[2].equals("HTTP/1.1") || !start[0].matches("GET|HEAD|POST|PUT|PATCH|DELETE|OPTIONS") || !start[1].startsWith("/") || start[1].contains("#")) throw new IOException("Invalid request");
        Map<String, String> headers = new HashMap<>(); int size = 0;
        while (true) {
            String line = line(in, 2048); size += line.length() + 2;
            if (size > 8192) throw new IOException("Headers too large"); if (line.isEmpty()) break;
            int colon = line.indexOf(':'); if (colon <= 0) throw new IOException("Invalid header");
            String key = line.substring(0, colon).toLowerCase(Locale.ROOT), value = line.substring(colon + 1).trim();
            if (!key.matches("[a-z0-9-]+") || headers.put(key, value) != null || value.matches(".*[\\x00-\\x1f\\x7f].*")) throw new IOException("Invalid header");
        }
        if (!headers.containsKey("host") || headers.containsKey("transfer-encoding")) throw new IOException("Invalid framing");
        String length = headers.getOrDefault("content-length", "0");
        if (!length.matches("[0-9]{1,7}")) throw new IOException("Invalid length"); int count = Integer.parseInt(length);
        int maximum=start[0].equals("POST")&&start[1].equals("/api/wallpapers/upload")?1100000:65536;
        if (count > maximum || ((start[0].equals("GET") || start[0].equals("HEAD")) && count != 0)) throw new IOException("Invalid body length");
        byte[] bytes = new byte[count]; int offset = 0;
        while (offset < count) { int read = in.read(bytes, offset, count - offset); if (read < 0) throw new EOFException(); offset += read; }
        return new Request(start[0], start[1].split("\\?", 2)[0], headers, new String(bytes, StandardCharsets.UTF_8));
    }
    private void serve(Socket socket) {
        try (Socket connection = socket) {
            connection.setSoTimeout(5000); Request request = null; RoomLocalApi.Response response;
            try {
                request = readRequest(new BufferedInputStream(connection.getInputStream()));
                response = handler.handle(request.method, request.path, request.headers, request.body, connection.getInetAddress().getHostAddress());
            } catch (SocketTimeoutException | EOFException idle) { return; }
            catch (IOException invalid) { System.err.println("Room HTTP rejected request: "+invalid.getMessage()); response = RoomLocalApi.error(400, "The request is invalid or too large."); }
            catch (Exception failure) { response = RoomLocalApi.error(500, "The TV could not complete that request."); }
            OutputStream out = connection.getOutputStream(); StringBuilder head = new StringBuilder("HTTP/1.1 " + response.status + " " + (response.status < 400 ? "OK" : "Error") + "\r\n");
            response.headers.put("Content-Length", String.valueOf(response.body.length)); response.headers.put("Connection", "close");
            response.headers.putIfAbsent("Cache-Control", "no-store"); response.headers.put("X-Content-Type-Options", "nosniff"); response.headers.put("Referrer-Policy", "no-referrer");
            response.headers.put("Content-Security-Policy", "default-src 'none'; script-src 'self'; style-src 'self' 'unsafe-inline'; font-src 'self'; img-src 'self' data: blob: https:; connect-src 'self'; frame-ancestors 'none'; base-uri 'none'; form-action 'self'");
            for (Map.Entry<String, String> header : response.headers.entrySet()) head.append(header.getKey()).append(": ").append(header.getValue()).append("\r\n");
            head.append("\r\n"); out.write(head.toString().getBytes(StandardCharsets.US_ASCII));
            if (request == null || !request.method.equals("HEAD")) out.write(response.body); out.flush();
        } catch (IOException ignored) { /* Disconnected browsers do not affect the launcher. */ }
    }
    @Override public void close() { running = false; try { listener.close(); } catch (IOException ignored) {} workers.shutdownNow(); }
}
