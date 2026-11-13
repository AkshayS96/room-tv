package com.room.tv;

import java.io.File;
import java.io.FileOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.*;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.security.spec.RSAKeyGenParameterSpec;
import java.util.Base64;
import java.util.Locale;

/** A Room-only RSA identity, stored under Android's private no-backup directory. */
final class RoomAdbIdentity {
    private final RSAPrivateKey key;
    private final RSAPublicKey publicKey;
    RoomAdbIdentity(RSAPrivateKey key, RSAPublicKey publicKey) {
        if (publicKey.getModulus().bitLength() != 2048 || !key.getModulus().equals(publicKey.getModulus()) || !publicKey.getPublicExponent().equals(BigInteger.valueOf(65537))) throw new IllegalArgumentException("Use a matching RSA-2048/F4 key pair");
        this.key = key; this.publicKey = publicKey;
    }
    static synchronized RoomAdbIdentity load(File directory) throws Exception {
        if (!directory.isDirectory() && !directory.mkdirs()) throw new Exception("Private key storage is unavailable.");
        File file = new File(directory, "room-adb-identity.bin");
        if (!file.exists()) {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(new RSAKeyGenParameterSpec(2048, RSAKeyGenParameterSpec.F4), new SecureRandom());
            KeyPair pair = generator.generateKeyPair();
            byte[] privateBytes = pair.getPrivate().getEncoded(), publicBytes = pair.getPublic().getEncoded();
            // Keep the complete pair in one atomic file. Android 9's private-key provider
            // need not expose the CRT/public parameters through RSAPrivateCrtKey.
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream encoded = new DataOutputStream(bytes);
            encoded.writeInt(0x524d4131); encoded.writeInt(privateBytes.length); encoded.write(privateBytes);
            encoded.writeInt(publicBytes.length); encoded.write(publicBytes); encoded.flush();
            File temporary = new File(directory, "room-adb-identity.tmp");
            try (FileOutputStream out = new FileOutputStream(temporary)) { out.write(bytes.toByteArray()); out.getFD().sync(); }
            temporary.setReadable(false, false); temporary.setWritable(false, false);
            if (!temporary.setReadable(true, true) || !temporary.setWritable(true, true) || !temporary.renameTo(file)) throw new Exception("Could not keep Room's private key.");
        }
        if (file.length() < 512 || file.length() > 8192) throw new Exception("Room's saved identity is invalid.");
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(Files.readAllBytes(file.toPath())));
        if (in.readInt() != 0x524d4131) throw new Exception("Room's saved identity is invalid.");
        int privateSize = in.readInt(); if (privateSize < 256 || privateSize > 4096) throw new Exception("Invalid private identity size.");
        byte[] privateBytes = new byte[privateSize]; in.readFully(privateBytes);
        int publicSize = in.readInt(); if (publicSize < 32 || publicSize > 1024) throw new Exception("Invalid public identity size.");
        byte[] publicBytes = new byte[publicSize]; in.readFully(publicBytes); if (in.available() != 0) throw new Exception("Invalid identity data.");
        KeyFactory factory = KeyFactory.getInstance("RSA");
        return new RoomAdbIdentity((RSAPrivateKey) factory.generatePrivate(new PKCS8EncodedKeySpec(privateBytes)), (RSAPublicKey) factory.generatePublic(new X509EncodedKeySpec(publicBytes)));
    }
    byte[] signToken(byte[] token) throws Exception {
        if (token.length != 20) throw new IllegalArgumentException("Invalid ADB token");
        // ADB's token is already a SHA-1 digest: prefix DigestInfo, then raw PKCS#1 signing.
        byte[] prefix = {0x30,0x21,0x30,0x09,0x06,0x05,0x2b,0x0e,0x03,0x02,0x1a,0x05,0x00,0x04,0x14};
        Signature signature = Signature.getInstance("NONEwithRSA"); signature.initSign(key); signature.update(prefix); signature.update(token); return signature.sign();
    }
    byte[] publicKeyBytes() {
        BigInteger n = publicKey.getModulus(), word = BigInteger.ONE.shiftLeft(32);
        ByteBuffer blob = ByteBuffer.allocate(524).order(ByteOrder.LITTLE_ENDIAN);
        blob.putInt(64).putInt(word.subtract(n.mod(word).modInverse(word)).intValue());
        blob.put(littleEndian(n, 256)); blob.put(littleEndian(BigInteger.ONE.shiftLeft(4096).mod(n), 256)); blob.putInt(publicKey.getPublicExponent().intValue()); return blob.array();
    }
    private static byte[] littleEndian(BigInteger number, int size) {
        byte[] big = number.toByteArray(), little = new byte[size];
        for (int i = 0; i < Math.min(size, big.length); i++) little[i] = big[big.length - 1 - i]; return little;
    }
    byte[] publicKeyMessage() { return (Base64.getEncoder().encodeToString(publicKeyBytes()) + " room@android-tv\0").getBytes(StandardCharsets.US_ASCII); }
    String fingerprint() throws Exception {
        byte[] hash = MessageDigest.getInstance("MD5").digest(publicKeyBytes());
        StringBuilder out = new StringBuilder(); for (byte b : hash) { if (out.length() > 0) out.append(':'); out.append(String.format(Locale.ROOT, "%02X", b & 255)); } return out.toString();
    }
}
