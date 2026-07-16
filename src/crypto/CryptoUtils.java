package crypto;

import exception.CryptoOperationException;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * CryptoUtils centralizes every cryptographic operation used by the app:
 *
 *  - Password-based key derivation      : PBKDF2WithHmacSHA256
 *  - Authenticated symmetric encryption : AES/GCM/NoPadding
 *  - Random salt / IV generation        : SecureRandom
 *  - Base64 encoding for text payloads
 *
 * Design (matches the project's cryptography spec exactly):
 *   Key derivation : PBKDF2 + HmacSHA256, 120,000 iterations, 16-byte salt, 256-bit key
 *   Cipher         : AES-GCM, 128-bit authentication tag, 12-byte IV
 *   Package format : MAGIC(4) | VERSION(1) | saltLen(1) | ivLen(1) | salt | iv | ciphertext+tag
 *
 * A fresh random salt and IV are generated for every single encryption call,
 * so the same plaintext + password never produces the same ciphertext twice.
 * Nothing here ever hardcodes a key or password, and no plaintext password
 * is ever written to disk or logged.
 */
public final class CryptoUtils {

    private static final int SALT_LEN = 16;          // bytes
    private static final int IV_LEN = 12;             // bytes (recommended size for GCM)
    private static final int TAG_BITS = 128;           // GCM authentication tag size
    private static final int PBKDF2_ITERATIONS = 120_000;
    private static final int KEY_BITS = 256;           // AES-256

    private static final byte[] MAGIC = {'E', 'N', 'C', 'R'};
    private static final byte VERSION = 1;

    private static final SecureRandom RNG = new SecureRandom();

    private CryptoUtils() {
        // utility class - no instances
    }

    /** Derives a 256-bit AES SecretKey from a password and salt using PBKDF2WithHmacSHA256. */
    public static SecretKey deriveKey(char[] password, byte[] salt) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(password, salt, PBKDF2_ITERATIONS, KEY_BITS);
        SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        byte[] keyBytes = factory.generateSecret(spec).getEncoded();
        return new SecretKeySpec(keyBytes, "AES");
    }

    /**
     * Encrypts raw bytes with AES-GCM using a key derived from the given password.
     * Returns the packaged binary format: magic | version | saltLen | ivLen | salt | iv | ciphertext.
     */
    public static byte[] encryptBytes(byte[] plaintext, char[] password) throws CryptoOperationException {
        try {
            byte[] salt = new byte[SALT_LEN];
            byte[] iv = new byte[IV_LEN];
            RNG.nextBytes(salt);
            RNG.nextBytes(iv);

            SecretKey key = deriveKey(password, salt);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] cipherBytes = cipher.doFinal(plaintext);

            ByteBuffer buffer = ByteBuffer.allocate(4 + 1 + 1 + 1 + salt.length + iv.length + cipherBytes.length);
            buffer.put(MAGIC);
            buffer.put(VERSION);
            buffer.put((byte) salt.length);
            buffer.put((byte) iv.length);
            buffer.put(salt);
            buffer.put(iv);
            buffer.put(cipherBytes);
            return buffer.array();
        } catch (GeneralSecurityException e) {
            throw new CryptoOperationException("Encryption failed: " + e.getMessage(), e);
        }
    }

    /**
     * Decrypts a packaged byte array produced by {@link #encryptBytes}.
     * Throws CryptoOperationException on wrong password, corrupted data, or a bad header
     * (AES-GCM authentication failure surfaces here as an integrity/auth error).
     */
    public static byte[] decryptBytes(byte[] packaged, char[] password) throws CryptoOperationException {
        try {
            ByteBuffer buffer = ByteBuffer.wrap(packaged);

            if (buffer.remaining() < 7) {
                throw new IOException("Encrypted data is too short or corrupted");
            }

            byte[] magic = new byte[4];
            buffer.get(magic);
            if (magic[0] != 'E' || magic[1] != 'N' || magic[2] != 'C' || magic[3] != 'R') {
                throw new IOException("Unrecognized file header (not a valid encrypted package)");
            }

            byte version = buffer.get();
            if (version != VERSION) {
                throw new IOException("Unsupported package version: " + version);
            }

            int saltLen = Byte.toUnsignedInt(buffer.get());
            int ivLen = Byte.toUnsignedInt(buffer.get());
            if (saltLen <= 0 || ivLen <= 0 || buffer.remaining() < saltLen + ivLen) {
                throw new IOException("Corrupted encrypted data (bad salt/IV length)");
            }

            byte[] salt = new byte[saltLen];
            buffer.get(salt);
            byte[] iv = new byte[ivLen];
            buffer.get(iv);
            byte[] cipherBytes = new byte[buffer.remaining()];
            buffer.get(cipherBytes);

            SecretKey key = deriveKey(password, salt);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            return cipher.doFinal(cipherBytes);
        } catch (GeneralSecurityException e) {
            // AES-GCM throws AEADBadTagException here on wrong password or tampered ciphertext
            throw new CryptoOperationException("Wrong password or corrupted/tampered data", e);
        } catch (IOException e) {
            throw new CryptoOperationException(e.getMessage(), e);
        }
    }

    /** Convenience: encrypts a UTF-8 string and returns a Base64 string, safe to copy/paste/share. */
    public static String encryptText(String plaintext, char[] password) throws CryptoOperationException {
        byte[] plainBytes = plaintext.getBytes(StandardCharsets.UTF_8);
        byte[] packaged = encryptBytes(plainBytes, password);
        return Base64.getEncoder().encodeToString(packaged);
    }

    /** Convenience: decodes a Base64 payload and decrypts it back into the original UTF-8 string. */
    public static String decryptText(String base64Payload, char[] password) throws CryptoOperationException {
        byte[] packaged;
        try {
            packaged = Base64.getDecoder().decode(base64Payload.trim());
        } catch (IllegalArgumentException e) {
            throw new CryptoOperationException("Input is not valid Base64 text", e);
        }
        byte[] plainBytes = decryptBytes(packaged, password);
        return new String(plainBytes, StandardCharsets.UTF_8);
    }
}
