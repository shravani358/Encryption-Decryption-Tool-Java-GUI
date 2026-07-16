package exception;

/**
 * Thrown when an encryption or decryption operation fails.
 *
 * This covers cases such as:
 *  - wrong password (authentication tag mismatch under AES-GCM)
 *  - corrupted / tampered ciphertext
 *  - malformed package header
 *
 * Kept as a single checked exception so the GUI layer can show one
 * consistent, user-friendly error message without leaking internal
 * cryptographic details to the user.
 */
public class CryptoOperationException extends Exception {

    public CryptoOperationException(String message) {
        super(message);
    }

    public CryptoOperationException(String message, Throwable cause) {
        super(message, cause);
    }
}
