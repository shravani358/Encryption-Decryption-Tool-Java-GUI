package service;

import crypto.CryptoUtils;
import exception.CryptoOperationException;
import utility.InputValidator;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Handles reading a file from disk, running it through CryptoUtils, and
 * writing the result back out. Kept separate from the GUI so file logic
 * can be reused, tested, or run on a background thread without touching
 * any Swing code.
 */
public final class FileEncryptionService {

    private FileEncryptionService() {
        // utility class - no instances
    }

    /**
     * Reads {@code inputFile}, encrypts its bytes with the given password,
     * and writes the packaged ciphertext to {@code outputFile}.
     *
     * @return the output path, for status/confirmation messages
     */
    public static Path encryptFile(Path inputFile, Path outputFile, char[] password)
            throws CryptoOperationException, IOException {

        String fileError = InputValidator.validateFileForEncryption(inputFile);
        if (fileError != null) {
            throw new CryptoOperationException(fileError);
        }
        String outError = InputValidator.validateOutputPath(outputFile);
        if (outError != null) {
            throw new CryptoOperationException(outError);
        }

        byte[] plainBytes = Files.readAllBytes(inputFile);
        byte[] packaged = CryptoUtils.encryptBytes(plainBytes, password);
        Files.write(outputFile, packaged);
        return outputFile;
    }

    /**
     * Reads {@code inputFile} (an encrypted package), decrypts it with the
     * given password, and writes the restored plaintext bytes to {@code outputFile}.
     *
     * @return the output path, for status/confirmation messages
     */
    public static Path decryptFile(Path inputFile, Path outputFile, char[] password)
            throws CryptoOperationException, IOException {

        String fileError = InputValidator.validateFileForEncryption(inputFile);
        if (fileError != null) {
            throw new CryptoOperationException(fileError);
        }
        String outError = InputValidator.validateOutputPath(outputFile);
        if (outError != null) {
            throw new CryptoOperationException(outError);
        }

        byte[] packaged = Files.readAllBytes(inputFile);
        byte[] plainBytes = CryptoUtils.decryptBytes(packaged, password);
        Files.write(outputFile, plainBytes);
        return outputFile;
    }

    /** Builds the default output path for an encryption job: same folder, ".enc" suffix appended. */
    public static Path defaultEncryptedOutputPath(Path inputFile) {
        return inputFile.resolveSibling(inputFile.getFileName().toString() + ".enc");
    }

    /**
     * Builds the default output path for a decryption job: strips a trailing
     * ".enc" if present, otherwise appends ".dec" so the restored file never
     * silently overwrites the original.
     */
    public static Path defaultDecryptedOutputPath(Path inputFile) {
        String name = inputFile.getFileName().toString();
        String outName = name.endsWith(".enc")
                ? name.substring(0, name.length() - 4) + ".dec"
                : name + ".dec";
        return inputFile.resolveSibling(outName);
    }
}
