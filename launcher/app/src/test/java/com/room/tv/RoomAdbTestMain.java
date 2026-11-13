package com.room.tv;

import java.io.*;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.*;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.RSAPrivateKeySpec;
import java.util.*;

/** Tests actual ADB framing, authentication bytes and the bounded read-only probe. */
public final class RoomAdbTestMain {
    private static int checks;
    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); checks++; System.out.println("PASS " + message); }
    private interface Attempt { void run() throws Exception; }
    private static void fails(Attempt attempt, String message) throws Exception { try { attempt.run(); } catch (Exception expected) { check(true, message); return; } throw new AssertionError(message); }
    private static byte[] packet(int command, int a, int b, byte[] data) throws Exception { ByteArrayOutputStream out = new ByteArrayOutputStream(); RoomAdbClient.send(out, command, a, b, data); return out.toByteArray(); }
    private static byte[] text(String text) { return text.getBytes(StandardCharsets.UTF_8); }
    private static byte[] input(byte[]... packets) throws Exception { ByteArrayOutputStream out = new ByteArrayOutputStream(); for (byte[] p : packets) out.write(p); return out.toByteArray(); }
    private static BigInteger little(byte[] value) { byte[] copy = value.clone(); for (int i = 0; i < copy.length / 2; i++) { byte b = copy[i]; copy[i] = copy[copy.length - 1 - i]; copy[copy.length - 1 - i] = b; } return new BigInteger(1, copy); }
    public static void main(String[] args) throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA"); generator.initialize(2048); KeyPair pair = generator.generateKeyPair();
        RoomAdbIdentity identity = new RoomAdbIdentity((RSAPrivateKey) pair.getPrivate(), (RSAPublicKey) pair.getPublic());
        byte[] message = text("independent signature verification"), token = MessageDigest.getInstance("SHA-1").digest(message);
        Signature verifier = Signature.getInstance("SHA1withRSA"); verifier.initVerify(pair.getPublic()); verifier.update(message);
        check(verifier.verify(identity.signToken(token)), "ADB token signature verifies with standard SHA1withRSA (no double hashing)");
        RSAPrivateKey privateKey = (RSAPrivateKey) pair.getPrivate();
        RSAPrivateKey withoutCrt = (RSAPrivateKey) KeyFactory.getInstance("RSA").generatePrivate(new RSAPrivateKeySpec(privateKey.getModulus(), privateKey.getPrivateExponent()));
        RoomAdbIdentity androidStyle = new RoomAdbIdentity(withoutCrt, (RSAPublicKey) pair.getPublic());
        verifier.initVerify(pair.getPublic()); verifier.update(message);
        check(verifier.verify(androidStyle.signToken(token)), "Android-style non-CRT private keys can sign without a provider-specific cast");
        fails(() -> identity.signToken(new byte[21]), "wrong-sized authentication tokens rejected");
        byte[] keyBlob = identity.publicKeyBytes(); ByteBuffer blob = ByteBuffer.wrap(keyBlob).order(ByteOrder.LITTLE_ENDIAN);
        int words = blob.getInt(), inverse = blob.getInt(); byte[] n = new byte[256], rr = new byte[256]; blob.get(n); blob.get(rr); int exponent = blob.getInt();
        BigInteger modulus = ((RSAPrivateCrtKey) pair.getPrivate()).getModulus();
        check(keyBlob.length == 524 && words == 64 && exponent == 65537 && little(n).equals(modulus), "Android public-key wire format contains the real RSA key");
        check(modulus.multiply(BigInteger.valueOf(inverse & 0xffffffffL)).add(BigInteger.ONE).mod(BigInteger.ONE.shiftLeft(32)).signum() == 0 && little(rr).equals(BigInteger.TWO.modPow(BigInteger.valueOf(4096), modulus)), "Android Montgomery parameters agree independently");
        String keyMessage = new String(identity.publicKeyMessage(), StandardCharsets.US_ASCII);
        check(keyMessage.endsWith(" room@android-tv\0") && Arrays.equals(Base64.getDecoder().decode(keyMessage.split(" ")[0]), keyBlob), "public authorization message is correctly encoded and NUL terminated");
        byte[] challenge = MessageDigest.getInstance("SHA-1").digest(text("new random challenge"));
        byte[] connected = packet(RoomAdbClient.CNXN, 0x01000000, 4096, text("device::dangal\0"));
        String output = "uid=2000(shell) gid=2000(shell)\nMiTV-AXSO0\n9\npackage:com.vendor.promotions\n";
        byte[] stream = input(packet(RoomAdbClient.OKAY, 34, 1, new byte[0]), packet(RoomAdbClient.WRTE, 34, 1, text(output)), packet(RoomAdbClient.CLSE, 34, 1, new byte[0]));
        byte[] auth = input(packet(RoomAdbClient.AUTH, 1, 0, token), packet(RoomAdbClient.AUTH, 1, 0, challenge), connected, stream);
        ByteArrayOutputStream sent = new ByteArrayOutputStream(); List<String> progress = new ArrayList<>();
        check(RoomAdbClient.perform(new ByteArrayInputStream(auth), sent, identity, progress::add).equals(output), "new Room identity completes authorization and reads shell diagnostics");
        ByteArrayInputStream packets = new ByteArrayInputStream(sent.toByteArray()); List<RoomAdbClient.Packet> outgoing = new ArrayList<>(); while (packets.available() > 0) outgoing.add(RoomAdbClient.read(packets));
        check(outgoing.size() == 6 && outgoing.get(0).command == RoomAdbClient.CNXN && outgoing.get(1).command == RoomAdbClient.AUTH && outgoing.get(1).arg0 == 2 && outgoing.get(2).arg0 == 3 && outgoing.get(3).command == RoomAdbClient.OPEN && outgoing.get(4).command == RoomAdbClient.OKAY, "authentication is completed before a diagnostic stream is opened");
        check(new String(outgoing.get(3).data, StandardCharsets.UTF_8).equals(RoomAdbClient.PROBE) && !RoomAdbClient.PROBE.contains("disable") && !RoomAdbClient.PROBE.contains("set-home") && !RoomAdbClient.PROBE.contains("settings put"), "the only command sent is the fixed read-only probe");
        String fingerprint = identity.fingerprint();
        check(progress.stream().anyMatch(p -> p.contains(fingerprint)) && progress.stream().anyMatch(p -> p.contains("authorized")), "authorization prompt guidance includes the real public-key fingerprint");
        check(RoomAdbClient.perform(new ByteArrayInputStream(input(connected, stream)), new ByteArrayOutputStream(), identity, p -> {}).equals(output), "previously trusted keys can reconnect without another public-key request");
        ByteArrayOutputStream fragmented=new ByteArrayOutputStream();fragmented.write(connected);fragmented.write(packet(RoomAdbClient.OKAY,34,1,new byte[0]));
        fragmented.write(packet(RoomAdbClient.WRTE,34,1,text("uid=2000(shell)\n")));for(int i=0;i<700;i++)fragmented.write(packet(RoomAdbClient.WRTE,34,1,text("package line "+i+"\n")));fragmented.write(packet(RoomAdbClient.CLSE,34,1,new byte[0]));
        check(RoomAdbClient.perform(new ByteArrayInputStream(fragmented.toByteArray()),new ByteArrayOutputStream(),identity,p->{}).contains("package line 699"),"large inventories with more than 256 small packets complete");
        fails(()->RoomAdbClient.perform(new ByteArrayInputStream(input(connected,packet(RoomAdbClient.OKAY,34,1,new byte[0]),packet(RoomAdbClient.OKAY,34,1,new byte[0]))),new ByteArrayOutputStream(),identity,p->{}),"repeated stream acknowledgements are rejected");
        ByteArrayOutputStream huge=new ByteArrayOutputStream();huge.write(connected);huge.write(packet(RoomAdbClient.OKAY,34,1,new byte[0]));for(int i=0;i<65;i++)huge.write(packet(RoomAdbClient.WRTE,34,1,new byte[4096]));
        fails(()->RoomAdbClient.perform(new ByteArrayInputStream(huge.toByteArray()),new ByteArrayOutputStream(),identity,p->{}),"fragmented output still respects its total byte limit");
        fails(() -> RoomAdbClient.perform(new ByteArrayInputStream(input(packet(RoomAdbClient.AUTH, 1, 0, token), packet(RoomAdbClient.AUTH, 1, 0, token), packet(RoomAdbClient.AUTH, 1, 0, token))), new ByteArrayOutputStream(), identity, p -> {}), "rejected authorization stops without executing a command");
        fails(() -> RoomAdbClient.perform(new ByteArrayInputStream(input(packet(RoomAdbClient.AUTH, 1, 0, new byte[40]))), new ByteArrayOutputStream(), identity, p -> {}), "malformed authorization response rejected");
        fails(() -> RoomAdbClient.perform(new ByteArrayInputStream(input(connected, packet(RoomAdbClient.CLSE, 0, 1, new byte[0]))), new ByteArrayOutputStream(), identity, p -> {}), "refused shell is not reported as success");
        fails(() -> RoomAdbClient.perform(new ByteArrayInputStream(input(connected, packet(RoomAdbClient.OKAY, 34, 2, new byte[0]))), new ByteArrayOutputStream(), identity, p -> {}), "mismatched stream IDs rejected");
        byte[] corrupt = packet(RoomAdbClient.AUTH, 1, 0, token); corrupt[24] ^= 1;
        fails(() -> RoomAdbClient.read(new ByteArrayInputStream(corrupt)), "corrupt packet checksum rejected");
        byte[] oversized = packet(RoomAdbClient.AUTH, 1, 0, token); ByteBuffer.wrap(oversized).order(ByteOrder.LITTLE_ENDIAN).putInt(12, 1000000);
        fails(() -> RoomAdbClient.read(new ByteArrayInputStream(oversized)), "oversized packet rejected before allocation");
        fails(() -> RoomAdbClient.read(new ByteArrayInputStream(new byte[15])), "truncated packet rejected");
        File directory = Files.createTempDirectory("room-adb-identity-test").toFile();
        try { RoomAdbIdentity first = RoomAdbIdentity.load(directory), second = RoomAdbIdentity.load(directory); check(first.fingerprint().equals(second.fingerprint()), "Room identity persists between connection attempts"); }
        finally { for (File f : Objects.requireNonNull(directory.listFiles())) Files.delete(f.toPath()); Files.delete(directory.toPath()); }
        System.out.println(checks + " embedded ADB checks passed.");
    }
}
