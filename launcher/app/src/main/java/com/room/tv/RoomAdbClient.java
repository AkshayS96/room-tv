package com.room.tv;

import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Internal legacy ADB transport. Only reviewed TV-side actions may supply commands. */
final class RoomAdbClient implements AutoCloseable {
    static final int CNXN = 0x4e584e43, AUTH = 0x48545541, OPEN = 0x4e45504f, OKAY = 0x59414b4f, WRTE = 0x45545257, CLSE = 0x45534c43;
    static final String PROBE = "shell:id; getprop ro.product.model; getprop ro.build.version.release; pm list packages -d\0";
    private volatile Socket socket;
    private volatile boolean cancelled;
    interface Progress { void show(String text); }
    static final class Packet {
        final int command, arg0, arg1; final byte[] data;
        Packet(int command, int arg0, int arg1, byte[] data) { this.command = command; this.arg0 = arg0; this.arg1 = arg1; this.data = data; }
    }
    String test(List<String> hosts, RoomAdbIdentity identity, Progress progress) throws Exception {
        return execute(hosts, identity, progress, null);
    }
    String execute(List<String> hosts, RoomAdbIdentity identity, Progress progress, String command) throws Exception {
        if (command != null && (command.indexOf(0) >= 0 || command.length() > 3000)) throw new IllegalArgumentException("Invalid internal action.");
        try {
            for (String host : hosts) {
                if (cancelled) throw new IOException("Test cancelled.");
                Socket candidate = new Socket(); socket = candidate;
                try { candidate.connect(new InetSocketAddress(host, 5555), 2500); }
                catch (IOException refused) { candidate.close(); socket = null; continue; }
                if (cancelled) throw new IOException("Test cancelled.");
                candidate.setSoTimeout(90000);
                progress.show("Connected to this TV's debugging service at " + host + ":5555. Checking Room's authorization…");
                return performCommand(candidate.getInputStream(), candidate.getOutputStream(), identity, progress, command);
            }
            throw new IOException("This TV's network ADB service is unavailable. Enable its network/USB debugging option and try again. This test supports the older port-5555 connection; modern wireless pairing is not implemented yet.");
        } catch (SocketTimeoutException timeout) { throw new IOException("Android did not authorize Room within 90 seconds. Accept Room's debugging prompt on the TV and retry."); }
        finally { close(); }
    }
    static String perform(InputStream in, OutputStream out, RoomAdbIdentity identity, Progress progress) throws Exception {
        return performCommand(in, out, identity, progress, null);
    }
    private static String performCommand(InputStream in, OutputStream out, RoomAdbIdentity identity, Progress progress, String command) throws Exception {
        send(out, CNXN, 0x01000000, 4096, "host::room\0".getBytes(StandardCharsets.US_ASCII));
        boolean signed = false, published = false, connected = false;
        for (int i = 0; i < 5; i++) {
            Packet packet = read(in);
            if (packet.command == CNXN) {
                if (packet.arg0 < 0x01000000 || packet.arg1 < 4096) throw new IOException("The TV's ADB protocol is unsupported.");
                connected = true; break;
            }
            if (packet.command != AUTH || packet.arg0 != 1 || packet.arg1 != 0 || packet.data.length != 20) throw new IOException("The TV sent an invalid authorization response.");
            if (!signed) { send(out, AUTH, 2, 0, identity.signToken(packet.data)); signed = true; }
            else if (!published) {
                progress.show("On the TV, accept Android's ‘Allow USB debugging?’ prompt for Room. Compare this fingerprint:\n" + identity.fingerprint());
                send(out, AUTH, 3, 0, identity.publicKeyMessage()); published = true;
            } else throw new IOException("Room was not authorized. Accept its own debugging prompt on the TV, then retry.");
        }
        if (!connected) throw new IOException("The TV did not complete authorization.");
        progress.show("Room is authorized. Completing your requested action…");
        send(out, OPEN, 1, 0, (command == null ? PROBE : "shell:id; " + command + "\0").getBytes(StandardCharsets.US_ASCII));
        int remote = 0; ByteArrayOutputStream result = new ByteArrayOutputStream();
        long streamStarted=System.nanoTime();
        for (int i = 0; i < 262148; i++) {
            if(System.nanoTime()-streamStarted>90000000000L)throw new IOException("The TV took too long to finish the app request. Try again.");
            Packet packet = read(in);
            if (packet.arg1 != 1) throw new IOException("The TV sent a mismatched stream.");
            if (packet.command == CLSE) {
                if (remote == 0 || packet.arg0 != remote || result.size() == 0) throw new IOException("The TV refused the read-only diagnostic.");
                String text = new String(result.toByteArray(), StandardCharsets.UTF_8).replace("\r", "");
                if (!text.startsWith("uid=2000(shell)") && !text.startsWith("uid=0(root)")) throw new IOException("ADB responded, but shell access was not confirmed.");
                send(out,CLSE,1,remote,new byte[0]);return text;
            }
            if (packet.command == OKAY) {
                if (packet.arg0 == 0 || remote != 0) throw new IOException("Invalid ADB stream.");
                remote = packet.arg0;
            } else if (packet.command == WRTE) {
                if (remote == 0 || packet.arg0 != remote || packet.data.length == 0 || result.size() + packet.data.length > 262144) throw new IOException("The TV's diagnostic response is invalid or too large.");
                result.write(packet.data); send(out, OKAY, 1, remote, new byte[0]);
            } else throw new IOException("Unexpected diagnostic response.");
        }
        throw new IOException("The TV's diagnostic did not finish.");
    }
    static void send(OutputStream out, int command, int arg0, int arg1, byte[] data) throws IOException {
        if (data.length > 4096) throw new IOException("ADB packet is too large.");
        int sum = 0; for (byte b : data) sum += b & 255;
        ByteBuffer header = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN);
        header.putInt(command).putInt(arg0).putInt(arg1).putInt(data.length).putInt(sum).putInt(command ^ -1);
        out.write(header.array()); out.write(data); out.flush();
    }
    static Packet read(InputStream in) throws IOException {
        byte[] bytes = new byte[24]; readFully(in, bytes);
        ByteBuffer header = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        int command = header.getInt(), arg0 = header.getInt(), arg1 = header.getInt(), length = header.getInt(), checksum = header.getInt(), magic = header.getInt();
        if (magic != (command ^ -1) || length < 0 || length > 4096) throw new IOException("Invalid ADB packet header.");
        byte[] data = new byte[length]; readFully(in, data); int sum = 0; for (byte b : data) sum += b & 255;
        if (checksum != sum) throw new IOException("Invalid ADB packet checksum.");
        return new Packet(command, arg0, arg1, data);
    }
    private static void readFully(InputStream in, byte[] data) throws IOException {
        int offset = 0; while (offset < data.length) { int count = in.read(data, offset, data.length - offset); if (count < 0) throw new EOFException("The TV closed its debugging connection."); if (count == 0) throw new IOException("Empty ADB read."); offset += count; }
    }
    @Override public void close() { cancelled = true; Socket current = socket; if (current != null) try { current.close(); } catch (IOException ignored) {} socket = null; }
}
