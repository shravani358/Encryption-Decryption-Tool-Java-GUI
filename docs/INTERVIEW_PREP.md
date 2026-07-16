# Interview Preparation — Encryption Decryption Tool (Java GUI)

10 predicted questions with strong, concise answers you can use directly.

### 1. Explain your project.
I built a Java Swing desktop application that lets a user encrypt and decrypt
both free-form text and files using a password. The GUI has a text area for
plaintext/ciphertext, a password field, and buttons for text and file
operations. Internally it uses PBKDF2WithHmacSHA256 to turn the user's
password into an AES-256 key, then AES/GCM for authenticated encryption, so
the app can also detect a wrong password or tampered data instead of
silently producing garbage output. Encrypted text is Base64-encoded so it's
easy to copy, paste, or share; encrypted files are written next to the
original with a `.enc` suffix.

### 2. What problem does this project solve?
It gives a simple, local way to protect sensitive text snippets or files
(credentials, notes, small documents) without relying on a cloud service,
while demonstrating that the encryption is done correctly — with random
salts/IVs per operation and authenticated encryption that rejects tampering.

### 3. Which Java concepts did you use?
Classes and objects, encapsulation, constructors, Swing components
(`JFrame`, `JTextArea`, `JPasswordField`, `JButton`, `JFileChooser`),
`ActionListener`/lambda event handlers, exception handling (custom
`CryptoOperationException`), `java.nio.file` for file I/O, `Base64`
encoding, and the `javax.crypto` package (`Cipher`, `SecretKey`,
`SecretKeyFactory`, `GCMParameterSpec`, `PBEKeySpec`).

### 4. What is the difference between encryption and decryption?
Encryption transforms readable plaintext into unreadable ciphertext using an
algorithm and a key. Decryption reverses that transformation, turning
ciphertext back into the original plaintext, but only if the correct key is
supplied.

### 5. Which encryption algorithm did you use, and why?
AES in GCM mode (AES-GCM). AES is a fast, well-vetted symmetric block
cipher, and GCM turns it into an *authenticated* encryption mode — it
produces a tag that lets the app detect if the ciphertext or password is
wrong, instead of returning corrupted plaintext silently.

### 6. How is the encryption key derived from a password?
Directly using a password as an AES key is unsafe because passwords aren't
uniformly random. Instead I use PBKDF2 with HmacSHA256, a random 16-byte
salt, and 120,000 iterations to stretch the password into a proper 256-bit
AES key. The salt is stored alongside the ciphertext (not secret) so the
same key can be re-derived during decryption.

### 7. Why did you use Base64 encoding?
Encrypted output is raw binary, which doesn't display or copy/paste cleanly
as text. Base64 converts those bytes into a safe printable string. It's
important to note Base64 is *not* encryption — it's just an encoding, so it
provides no security on its own.

### 8. How does the app handle a wrong password or corrupted data?
AES-GCM decryption verifies an authentication tag before returning any
plaintext. If the password is wrong or the data was tampered with, that
verification fails and the `Cipher` throws a security exception, which the
app catches and reports as "Wrong password or corrupted/tampered data" —
never partial or garbage plaintext.

### 9. What challenges did you face building this?
Getting the binary package format right (salt/IV lengths, versioning),
making sure a fresh salt and IV are generated for every encryption call,
keeping file operations off the Event Dispatch Thread (using
`SwingWorker`) so the GUI doesn't freeze on large files, and designing clear
validation messages for empty input, empty passwords, and missing files.

### 10. How could this project be extended?
Add a password-strength meter, drag-and-drop file selection, a
recent-activity list that never stores secrets, a JavaFX version with
theming, and packaging the app as an executable JAR (or native installer via
`jpackage`) for easier distribution.
