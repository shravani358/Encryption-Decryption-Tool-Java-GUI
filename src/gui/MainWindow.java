package gui;

import crypto.CryptoUtils;
import exception.CryptoOperationException;
import service.FileEncryptionService;
import utility.InputValidator;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.io.IOException;
import java.nio.file.Path;

/**
 * MainWindow is the single Swing JFrame for the whole application.
 *
 * Left side  : text encryption / decryption (plaintext in, Base64 ciphertext out, and back)
 * Right side : file encryption / decryption (pick a file, get a sibling .enc / .dec file)
 * Bottom     : a status bar for quick feedback, plus JOptionPane dialogs for warnings/errors
 *
 * All actual cryptography and file I/O is delegated to CryptoUtils /
 * FileEncryptionService — this class only handles layout and event wiring.
 * File jobs run on a SwingWorker background thread so the UI never freezes.
 */
public class MainWindow extends JFrame {

    private final JTextArea inputArea = new JTextArea(10, 46);
    private final JTextArea outputArea = new JTextArea(10, 46);
    private final JPasswordField passwordField = new JPasswordField(24);
    private final JCheckBox showPasswordBox = new JCheckBox("Show");
    private final JLabel statusLabel = new JLabel("Ready");

    private JButton encryptFileBtn;
    private JButton decryptFileBtn;

    public MainWindow() {
        super("Encryption Decryption Tool - Java GUI");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        add(buildMainPanel(), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(null);
    }

    // ---------------------------------------------------------------- layout

    private JPanel buildMainPanel() {
        JPanel root = new JPanel(new GridLayout(1, 2, 14, 14));
        root.setBorder(new EmptyBorder(12, 12, 12, 12));
        root.add(buildTextPanel());
        root.add(buildFilePanel());
        return root;
    }

    private JPanel buildTextPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        JPanel passRow = new JPanel(new BorderLayout(6, 0));
        passRow.add(new JLabel("Password / Key:"), BorderLayout.WEST);
        passRow.add(passwordField, BorderLayout.CENTER);
        passRow.add(showPasswordBox, BorderLayout.EAST);
        showPasswordBox.addActionListener(e ->
                passwordField.setEchoChar(showPasswordBox.isSelected() ? (char) 0 : '\u2022'));
        passwordField.setEchoChar('\u2022');
        panel.add(passRow);
        panel.add(Box.createVerticalStrut(8));

        inputArea.setLineWrap(true);
        inputArea.setWrapStyleWord(true);
        outputArea.setLineWrap(true);
        outputArea.setWrapStyleWord(true);
        outputArea.setEditable(false);

        panel.add(new JLabel("Plaintext Input:"));
        panel.add(new JScrollPane(inputArea));
        panel.add(Box.createVerticalStrut(8));
        panel.add(new JLabel("Ciphertext Output (Base64):"));
        panel.add(new JScrollPane(outputArea));
        panel.add(Box.createVerticalStrut(8));

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttonRow.add(makeButton("Encrypt Text", this::onEncryptText));
        buttonRow.add(makeButton("Decrypt Text", this::onDecryptText));
        buttonRow.add(makeButton("Copy Output", e -> copyToClipboard(outputArea.getText())));
        buttonRow.add(makeButton("Clear", e -> {
            inputArea.setText("");
            outputArea.setText("");
            setStatus("Cleared");
        }));
        panel.add(buttonRow);
        return panel;
    }

    private JPanel buildFilePanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.add(new JLabel("File Encryption / Decryption"));
        panel.add(Box.createVerticalStrut(10));

        encryptFileBtn = makeButton("Encrypt File...", this::onEncryptFile);
        decryptFileBtn = makeButton("Decrypt File...", this::onDecryptFile);
        panel.add(encryptFileBtn);
        panel.add(Box.createVerticalStrut(6));
        panel.add(decryptFileBtn);
        panel.add(Box.createVerticalStrut(16));

        JTextArea tips = new JTextArea(
                "Tips:\n" +
                "1. Use the same password to decrypt that you used to encrypt.\n" +
                "2. A wrong password or tampered file will show a clear error,\n" +
                "   never fake/garbage plaintext.\n" +
                "3. Encrypted files get a .enc suffix; decrypted files get\n" +
                "   a .dec suffix so originals are never overwritten.\n" +
                "4. Text output is Base64, so it is safe to copy/paste anywhere."
        );
        tips.setEditable(false);
        tips.setFocusable(false);
        tips.setOpaque(false);
        panel.add(tips);
        return panel;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBorder(new EmptyBorder(6, 12, 6, 12));
        bar.add(statusLabel, BorderLayout.WEST);
        return bar;
    }

    private JButton makeButton(String label, java.util.function.Consumer<ActionEvent> handler) {
        JButton button = new JButton(label);
        button.addActionListener(handler::accept);
        return button;
    }

    // --------------------------------------------------------------- actions

    private void onEncryptText(ActionEvent e) {
        String text = inputArea.getText();
        char[] password = passwordField.getPassword();

        String error = firstError(
                InputValidator.validateText(text),
                InputValidator.validatePassword(password)
        );
        if (error != null) {
            warn(error);
            return;
        }

        try {
            String base64 = CryptoUtils.encryptText(text, password);
            outputArea.setText(base64);
            setStatus("Text encrypted successfully.");
        } catch (CryptoOperationException ex) {
            showError("Encryption failed: " + ex.getMessage());
        }
    }

    private void onDecryptText(ActionEvent e) {
        String cipherText = inputArea.getText();
        char[] password = passwordField.getPassword();

        String error = firstError(
                InputValidator.validateText(cipherText),
                InputValidator.validatePassword(password)
        );
        if (error != null) {
            warn(error);
            return;
        }

        try {
            String plain = CryptoUtils.decryptText(cipherText, password);
            outputArea.setText(plain);
            setStatus("Text decrypted successfully.");
        } catch (CryptoOperationException ex) {
            showError(ex.getMessage());
        }
    }

    private void onEncryptFile(ActionEvent e) {
        char[] password = passwordField.getPassword();
        String passError = InputValidator.validatePassword(password);
        if (passError != null) {
            warn(passError);
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select a file to encrypt");
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path input = chooser.getSelectedFile().toPath();
        Path output = FileEncryptionService.defaultEncryptedOutputPath(input);

        runFileJob("Encrypting file...", () -> {
            Path result = FileEncryptionService.encryptFile(input, output, password);
            return "File encrypted -> " + result.getFileName();
        });
    }

    private void onDecryptFile(ActionEvent e) {
        char[] password = passwordField.getPassword();
        String passError = InputValidator.validatePassword(password);
        if (passError != null) {
            warn(passError);
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select an encrypted file to decrypt");
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path input = chooser.getSelectedFile().toPath();
        Path output = FileEncryptionService.defaultDecryptedOutputPath(input);

        runFileJob("Decrypting file...", () -> {
            Path result = FileEncryptionService.decryptFile(input, output, password);
            return "File decrypted -> " + result.getFileName();
        });
    }

    // ------------------------------------------------------------- plumbing

    @FunctionalInterface
    private interface FileJob {
        String run() throws CryptoOperationException, IOException;
    }

    private void runFileJob(String startMessage, FileJob job) {
        setStatus(startMessage);
        setFileButtonsEnabled(false);

        SwingWorker<String, Void> worker = new SwingWorker<>() {
            private Exception failure;

            @Override
            protected String doInBackground() {
                try {
                    return job.run();
                } catch (Exception ex) {
                    failure = ex;
                    return null;
                }
            }

            @Override
            protected void done() {
                setFileButtonsEnabled(true);
                if (failure != null) {
                    showError("File operation failed: " + failure.getMessage());
                } else {
                    try {
                        setStatus(get());
                    } catch (Exception ignored) {
                        setStatus("Done.");
                    }
                }
            }
        };
        worker.execute();
    }

    private void setFileButtonsEnabled(boolean enabled) {
        encryptFileBtn.setEnabled(enabled);
        decryptFileBtn.setEnabled(enabled);
    }

    private void copyToClipboard(String text) {
        Toolkit.getDefaultToolkit().getSystemClipboard()
                .setContents(new StringSelection(text), null);
        setStatus("Output copied to clipboard.");
    }

    private String firstError(String... errors) {
        for (String err : errors) {
            if (err != null) return err;
        }
        return null;
    }

    private void setStatus(String message) {
        statusLabel.setText(message);
    }

    private void warn(String message) {
        setStatus(message);
        JOptionPane.showMessageDialog(this, message, "Notice", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showError(String message) {
        setStatus(message);
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
