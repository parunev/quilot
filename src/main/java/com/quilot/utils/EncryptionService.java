package com.quilot.utils;

import com.quilot.exceptions.EncryptionException;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.spec.KeySpec;
import java.util.Base64;

/**
 * A utility class to handle AES encryption and decryption for storing sensitive data.
 * This class encapsulates all cryptographic logic, keeping it separate from other concerns.
 */
public class EncryptionService {

    private static final String ALGORITHM = "AES";
    private static final String SECRET_KEY_FACTORY_ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final byte[] SALT = "quilot-interview-salt".getBytes();
    private static final int ITERATION_COUNT = 65536;
    private static final int KEY_LENGTH = 256;

    private EncryptionService() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    /**
     * Derives a secret key from a static password and salt.
     * @return A SecretKey for encryption/decryption.
     * @throws Exception if key generation fails.
     */
    private static SecretKey getSecretKey() throws Exception {
        SecretKeyFactory factory = SecretKeyFactory.getInstance(SECRET_KEY_FACTORY_ALGORITHM);
        KeySpec spec = new PBEKeySpec("quilot-secret-key".toCharArray(), SALT, ITERATION_COUNT, KEY_LENGTH);
        SecretKey tmp = factory.generateSecret(spec);
        return new SecretKeySpec(tmp.getEncoded(), ALGORITHM);
    }

    /**
     * Encrypts a string using AES.
     * @param strToEncrypt The plaintext string to encrypt.
     * @return The Base64 encoded encrypted string.
     * @throws EncryptionException if encryption fails.
     */
    public static String encrypt(String strToEncrypt) {
        if (strToEncrypt == null) return null; // It's okay to return null for null input
        try {
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, getSecretKey());
            return Base64.getEncoder().encodeToString(cipher.doFinal(strToEncrypt.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            Logger.error("Error during password encryption", e);
            throw new EncryptionException("Failed to encrypt data", e);
        }
    }

    /**
     * Decrypts a string using AES.
     * @param strToDecrypt The Base64 encoded string to decrypt.
     * @return The decrypted plaintext string.
     * @throws EncryptionException if decryption fails.
     */
    public static String decrypt(String strToDecrypt) {
        if (strToDecrypt == null) return null;
        try {
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, getSecretKey());
            return new String(cipher.doFinal(Base64.getDecoder().decode(strToDecrypt)));
        } catch (Exception e) {
            Logger.error("Error during password decryption. The stored password may be corrupt.", e);
            throw new EncryptionException("Failed to decrypt data. It may be corrupt or invalid.", e);
        }
    }
}
