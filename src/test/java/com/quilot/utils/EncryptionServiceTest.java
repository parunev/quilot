package com.quilot.utils;

import com.quilot.exceptions.EncryptionException; // Import the new exception
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the {@link EncryptionService} class.
 * These tests validate the encryption and decryption logic.
 */
class EncryptionServiceTest {

    @Test
    @DisplayName("Should encrypt and then decrypt a password successfully")
    void encryptAndDecrypt_Success() {
        String originalPassword = "MySecurePassword123!@#";

        String encryptedPassword = EncryptionService.encrypt(originalPassword);
        String decryptedPassword = EncryptionService.decrypt(encryptedPassword);

        assertNotNull(encryptedPassword, "Encrypted password should not be null.");
        assertNotEquals(originalPassword, encryptedPassword, "Encrypted password should not be the same as the original.");
        assertEquals(originalPassword, decryptedPassword, "Decrypted password should match the original.");
    }

    @Test
    @DisplayName("Should return null when encrypting a null string")
    void encrypt_NullInput_ReturnsNull() {
        assertNull(EncryptionService.encrypt(null), "Encrypting a null value should return null.");
    }

    @Test
    @DisplayName("Should return null when decrypting a null string")
    void decrypt_NullInput_ReturnsNull() {
        assertNull(EncryptionService.decrypt(null), "Decrypting a null value should return null.");
    }

    @Test
    @DisplayName("Should handle empty strings correctly")
    void encryptAndDecrypt_EmptyString_Success() {
        String original = "";
        String encrypted = EncryptionService.encrypt(original);
        String decrypted = EncryptionService.decrypt(encrypted);

        assertNotNull(encrypted, "Encrypted empty string should not be null.");
        assertNotEquals(original, encrypted, "Encrypted empty string should not be empty.");
        assertEquals(original, decrypted, "Decrypting an encrypted empty string should result in an empty string.");
    }

    @Test
    @DisplayName("Should throw EncryptionException when decrypting invalid input")
    void decrypt_InvalidInput_ThrowsException() {
        String invalidData = "this-is-not-encrypted";

        assertThrows(EncryptionException.class, () -> EncryptionService.decrypt(invalidData), "Decrypting invalid data should throw an EncryptionException.");
    }
}