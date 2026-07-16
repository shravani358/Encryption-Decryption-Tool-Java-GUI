package utility;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Centralized input validation for the GUI layer.
 *
 * Every method returns null when the input is valid, and a short,
 * user-friendly error message when it is not. Keeping validation here
 * (rather than scattered across the GUI) makes it easy to unit test
 * and keeps EncryptorApp/MainWindow focused on layout and events.
 */
public final class InputValidator {

    private InputValidator() {
        // utility class - no instances
    }

    /** Validates free-form text input (used for both plaintext and ciphertext fields). */
    public static String validateText(String text) {
        if (text == null || text.isEmpty()) {
            return "Input text is empty. Please enter some text first.";
        }
        return null;
    }

    /** Validates the password/key field. Requires a non-empty password. */
    public static String validatePassword(char[] password) {
        if (password == null || password.length == 0) {
            return "Password is empty. Please enter a password.";
        }
        if (password.length < 4) {
            return "Password is too short. Use at least 4 characters.";
        }
        return null;
    }

    /** Validates that a file was actually selected and is readable. */
    public static String validateFileForEncryption(Path path) {
        if (path == null) {
            return "No file selected.";
        }
        if (!Files.exists(path)) {
            return "Selected file does not exist: " + path;
        }
        if (!Files.isReadable(path)) {
            return "Selected file cannot be read (check permissions): " + path;
        }
        if (!Files.isRegularFile(path)) {
            return "Selected path is not a regular file: " + path;
        }
        return null;
    }

    /** Validates that an output path is safe to write to (parent directory exists). */
    public static String validateOutputPath(Path path) {
        if (path == null) {
            return "Output path could not be determined.";
        }
        Path parent = path.toAbsolutePath().getParent();
        if (parent == null || !Files.isDirectory(parent)) {
            return "Output directory does not exist: " + parent;
        }
        return null;
    }
}
