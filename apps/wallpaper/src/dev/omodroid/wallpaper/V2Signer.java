package dev.omodroid.wallpaper;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.PKCS8EncodedKeySpec;

/**
 * Signs an APK with APK Signature Scheme v2, which is all Android 10 asks of an APK with minSdk 29.
 * The device has no apksigner, and v2 needs only a digest and an RSA signature, no PKCS#7.
 */
final class V2Signer {
    private static final int RSA_PKCS1_SHA256 = 0x0103;
    private static final int V2_BLOCK_ID = 0x7109871a;
    private static final int CHUNK = 1024 * 1024;
    private static final byte[] MAGIC = "APK Sig Block 42".getBytes(StandardCharsets.US_ASCII);

    private V2Signer() {
    }

    static PrivateKey key(byte[] pkcs8) throws GeneralSecurityException {
        return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(pkcs8));
    }

    static X509Certificate certificate(byte[] der) throws GeneralSecurityException {
        return (X509Certificate) CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(der));
    }

    static byte[] sign(byte[] apk, PrivateKey key, X509Certificate cert) throws GeneralSecurityException, IOException {
        int end = findEnd(apk);
        ByteBuffer zip = ByteBuffer.wrap(apk).order(ByteOrder.LITTLE_ENDIAN);
        int centralOffset = zip.getInt(end + 16);

        byte[] digest = digest(apk, centralOffset, end);
        byte[] signedData = concat(
                prefixed(prefixed(concat(u32(RSA_PKCS1_SHA256), prefixed(digest)))),
                prefixed(prefixed(cert.getEncoded())),
                prefixed(new byte[0]));
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(key);
        signature.update(signedData);
        byte[] signer = concat(
                prefixed(signedData),
                prefixed(prefixed(concat(u32(RSA_PKCS1_SHA256), prefixed(signature.sign())))),
                prefixed(cert.getPublicKey().getEncoded()));
        byte[] value = prefixed(prefixed(signer));

        long pairLength = 4 + value.length;
        long blockSize = 8 + pairLength + 8 + MAGIC.length;
        ByteBuffer block = ByteBuffer.allocate((int) (8 + blockSize)).order(ByteOrder.LITTLE_ENDIAN);
        block.putLong(blockSize).putLong(pairLength).putInt(V2_BLOCK_ID).put(value).putLong(blockSize).put(MAGIC);

        ByteArrayOutputStream out = new ByteArrayOutputStream(apk.length + block.capacity());
        out.write(apk, 0, centralOffset);
        out.write(block.array());
        out.write(apk, centralOffset, end - centralOffset);
        byte[] tail = new byte[apk.length - end];
        System.arraycopy(apk, end, tail, 0, tail.length);
        ByteBuffer.wrap(tail).order(ByteOrder.LITTLE_ENDIAN).putInt(16, centralOffset + block.capacity());
        out.write(tail);
        return out.toByteArray();
    }

    /** The end record's central directory offset already names where the signing block will start, so it is hashed as is. */
    private static byte[] digest(byte[] apk, int centralOffset, int end) throws GeneralSecurityException {
        int[][] sections = {{0, centralOffset}, {centralOffset, end}, {end, apk.length}};
        int chunks = 0;
        for (int[] section : sections) {
            chunks += (section[1] - section[0] + CHUNK - 1) / CHUNK;
        }
        MessageDigest top = MessageDigest.getInstance("SHA-256");
        top.update((byte) 0x5a);
        top.update(u32(chunks));
        MessageDigest chunk = MessageDigest.getInstance("SHA-256");
        for (int[] section : sections) {
            for (int start = section[0]; start < section[1]; start += CHUNK) {
                int length = Math.min(CHUNK, section[1] - start);
                chunk.update((byte) 0xa5);
                chunk.update(u32(length));
                chunk.update(apk, start, length);
                top.update(chunk.digest());
            }
        }
        return top.digest();
    }

    private static int findEnd(byte[] apk) throws IOException {
        ByteBuffer zip = ByteBuffer.wrap(apk).order(ByteOrder.LITTLE_ENDIAN);
        for (int i = apk.length - 22; i >= Math.max(0, apk.length - 22 - 0xffff); i--) {
            if (zip.getInt(i) == 0x06054b50 && (zip.getShort(i + 20) & 0xffff) == apk.length - i - 22) {
                return i;
            }
        }
        throw new IOException("no zip end record");
    }

    private static byte[] u32(int value) {
        return ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(value).array();
    }

    private static byte[] prefixed(byte[] data) {
        return concat(u32(data.length), data);
    }

    private static byte[] concat(byte[]... parts) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (byte[] part : parts) {
            out.write(part, 0, part.length);
        }
        return out.toByteArray();
    }
}
