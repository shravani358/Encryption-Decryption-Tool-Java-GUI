# Encryption Decryption Tool — Java GUI

A desktop Java application (Swing GUI) that lets a user encrypt and decrypt
**text** and **files** using a password, built on AES-GCM authenticated
encryption with PBKDF2 password-based key derivation.

> Educational / defensive-use project. No password cracking, no
> unauthorized-access tooling, no ransomware-style behavior. It only
> protects data the user already owns, with a password the user already knows.

---

## Table of Contents
- [Project Overview](#project-overview)
- [Problem Statement](#problem-statement)
- [Industry Relevance](#industry-relevance)
- [Java & Security Concepts Used](#java--security-concepts-used)
- [Features](#features)
- [Architecture](#architecture)
- [Folder Structure](#folder-structure)
- [Encryption Approach](#encryption-approach)
- [How to Run](#how-to-run)
- [Sample GUI Workflow](#sample-gui-workflow)
- [Sample Output](#sample-output)
- [Testing](#testing)
- [Security Limitations](#security-limitations)
- [Educational-Use Disclaimer](#educational-use-disclaimer)
- [Future Improvements](#future-improvements)
- [Learning Outcomes](#learning-outcomes)
- [Author](#author)

---

## Project Overview

This tool provides a single-window GUI where a user can:
- Type or paste plaintext, encrypt it with a password, and get a copy-paste
  friendly Base64 ciphertext — and reverse the process to decrypt it.
- Pick any file, encrypt it into a sibling `.enc` file, and decrypt an
  `.enc` file back into a `.dec` file, using the same password.

## Problem Statement

Sensitive text and files (credentials, notes, small documents) are often
shared or stored without any protection. This project solves that with a
simple, local, no-cloud-dependency tool that encrypts data with modern,
authenticated cryptography — so a wrong password or tampered file is
detected and rejected rather than silently producing corrupted output.

## Industry Relevance

The same building blocks — password-based key derivation, authenticated
symmetric encryption, secure random IVs/salts — appear across:
secure messaging apps, banking software, password managers, cloud storage
providers, file-protection systems, healthcare systems, enterprise
applications, secure data transmission, and general cybersecurity tooling.

Java remains widely used in enterprise and financial systems; it ships with
a mature, standards-based cryptography API (`javax.crypto`), and integrates
well with cloud services, databases, and APIs — including the secure
data-handling that AI-driven applications still depend on.

## Java & Security Concepts Used

| Concept | Purpose |
|---|---|
| Classes & objects, encapsulation | Clean separation between GUI, crypto, file I/O, and validation |
| Constructors / methods | Structuring `MainWindow`, `CryptoUtils`, etc. |
| Swing (`JFrame`, `JTextArea`, `JPasswordField`, `JButton`, `JFileChooser`) | The GUI itself |
| `ActionListener` / lambda event handlers | Wiring buttons to logic |
| Exception handling (`CryptoOperationException`) | Turning crypto/file failures into clear user messages |
| File handling (`java.nio.file`) | Reading/writing files safely |
| Character encoding (UTF-8) | Correct handling of text, including Unicode |
| Base64 | Making binary ciphertext safe to copy/paste as text |
| `SecretKey`, `Cipher`, AES | The actual encryption primitive |
| Initialization Vector (IV) | Ensures identical plaintexts don't produce identical ciphertexts |
| `SecureRandom` | Cryptographically strong salt/IV generation |
| PBKDF2 (password-based key derivation) | Turning a password into a proper AES key safely |
| Input validation | Rejecting empty text/password/file before touching crypto code |

## Features

**Mandatory**
- Graphical user interface
- Plaintext input area / ciphertext output area
- Password / key input
- Encrypt button, Decrypt button
- Copy output button, Clear button
- Success / error messages
- Safe application exit

**Recommended (implemented)**
- AES-GCM encryption (AES + authentication)
- Base64-encoded encrypted text
- File selection via `JFileChooser`
- Encrypt / decrypt selected file
- Save encrypted / decrypted output automatically (`.enc` / `.dec`)
- Show/hide password toggle
- Prevents empty input
- Wrong-key / tampered-data error handling

## Architecture

```
Input Module            Processing Module              Output Module
------------            ------------------              -------------
plaintext          ->   validate input             ->   encrypted text
ciphertext         ->   derive key (PBKDF2)         ->   decrypted text
password/key       ->   generate salt + IV          ->   encrypted file
selected file       ->   encrypt / decrypt (AES-GCM) ->   restored file
encryption method  ->   encode/decode (Base64)      ->   success/error message
                        handle file I/O
```

**Encryption flow:** text/file bytes → validate → derive key from
password + random salt → AES-GCM encrypt with random IV → package
`magic | version | salt | iv | ciphertext` → Base64 (text) or write file (`.enc`).

**Decryption flow:** Base64 decode / read file → parse package → derive key
from password + stored salt → AES-GCM decrypt with stored IV → verify
authentication tag → plaintext, or a clear error if the password is wrong
or the data was tampered with.

**GUI event flow:** button click → `MainWindow` reads inputs → validates via
`InputValidator` → calls `CryptoUtils` / `FileEncryptionService` (file jobs
run on a `SwingWorker` background thread) → updates output area / status
bar, or shows an error dialog.

**Class relationship:**
`Main` → starts → `MainWindow` (GUI) → calls → `CryptoUtils` (crypto) and
`FileEncryptionService` (file I/O) → both use → `InputValidator` (utility)
and throw → `CryptoOperationException` (exception).

## Folder Structure

```
Encryption-Decryption-Tool-Java-GUI/
│
├── src/
│   ├── gui/            MainWindow.java        - Swing GUI, all layout and event wiring
│   ├── crypto/         CryptoUtils.java        - AES-GCM + PBKDF2 encryption/decryption
│   ├── service/        FileEncryptionService.java - file read/encrypt/decrypt/write
│   ├── utility/        InputValidator.java     - validates text/password/file input
│   ├── exception/       CryptoOperationException.java - custom checked exception
│   └── main/            Main.java               - application entry point
├── sample_files/         sample.txt to test file encryption (no real data)
├── encrypted_files/       generated .enc output lands here during testing
├── decrypted_files/       generated .dec output lands here during testing
├── outputs/               generic output/proof-of-run artifacts
├── screenshots/           GUI screenshots for the README / GitHub proof
├── docs/                  INTERVIEW_PREP.md and other supporting docs
├── README.md
└── .gitignore
```

## Encryption Approach

- **Key derivation:** PBKDF2WithHmacSHA256, 16-byte random salt, 120,000
  iterations → 256-bit AES key.
- **Cipher:** AES/GCM/NoPadding, 12-byte random IV, 128-bit authentication tag.
- **Package format (binary):**
  `MAGIC("ENCR", 4 bytes) | VERSION(1 byte) | saltLen(1) | ivLen(1) | salt | iv | ciphertext+tag`
- **Text mode:** the package above, Base64-encoded, so it's safe to copy/paste/share.
- **File mode:** the package written directly as the output file's bytes.
- A **new random salt and IV are generated on every encryption**, so
  encrypting the same input twice never produces the same ciphertext.
- No password or key is ever hardcoded, logged, or written to disk in plaintext.

## How to Run

### A. Command line
```bash
cd Encryption-Decryption-Tool-Java-GUI
mkdir -p out
javac -d out $(find src -name "*.java")
java -cp out main.Main
```

### B. IntelliJ IDEA
1. `File -> New -> Project from Existing Sources...` and select this folder.
2. Mark `src` as the **Sources Root** (right-click `src` → *Mark Directory as* → *Sources Root*).
3. Set the Project SDK to Java 17+ (`File -> Project Structure -> Project`).
4. Open `src/main/Main.java` and click the green **Run** arrow.

### C. Eclipse
1. `File -> New -> Java Project`, uncheck "Use default location" if needed, point it at this folder (or create the project then drag the `src` contents in).
2. Right-click the project → *Properties* → *Java Build Path* → make sure `src` is a source folder.
3. Set the Java compiler compliance to 17+.
4. Right-click `src/main/Main.java` → *Run As* → *Java Application*.

### Packaging as a runnable JAR (optional)
```bash
javac -d out $(find src -name "*.java")
cd out
jar --create --file ../EncryptorApp.jar --main-class main.Main .
cd ..
java -jar EncryptorApp.jar
```

## Sample GUI Workflow

1. Launch the app — a window opens with a text panel (left) and file panel (right).
2. Type plaintext, e.g. `The quarterly report is attached.`
3. Enter a password, e.g. `Str0ng-Pass!`
4. Click **Encrypt Text** → a Base64 string appears in the output area.
5. Click **Copy Output**, clear the input, paste the ciphertext back in, keep the same password, click **Decrypt Text** → the original text reappears.
6. To test the file side: click **Encrypt File...**, pick `sample_files/sample.txt`, enter a password → `sample.txt.enc` appears next to it. Click **Decrypt File...**, pick that `.enc` file, same password → `sample.txt.dec` appears, matching the original.

## Sample Output

Plaintext: `Hello World`
Password: `TestPass123`
Example Base64 ciphertext (yours will differ every time, because the salt and IV are random):
```
RU5DUgEQDK3f7... (truncated) ...Xy9==
```
Decrypting that same string with `TestPass123` returns exactly `Hello World`.
Decrypting it with any other password returns:
```
Wrong password or corrupted/tampered data
```

## Testing

See `docs/` and the manual test matrix below. Run this quick self-check any
time after building: encrypt → decrypt with the same password (must match
original), then decrypt with a different password (must show an error, never
garbage text).

| Case | Steps | Expected Result |
|---|---|---|
| Valid text round trip | Encrypt then decrypt with same password | Original text restored exactly |
| Wrong password | Encrypt, then decrypt with different password | Clear error, no plaintext shown |
| Empty plaintext | Click Encrypt with empty input | Validation message, no crash |
| Empty password | Click Encrypt/Decrypt with empty password | Validation message, no crash |
| Unicode / special characters | Encrypt text with emoji/accents/symbols | Round trip preserves characters exactly |
| Long text | Encrypt a large paragraph | Completes without truncation |
| Valid file round trip | Encrypt then decrypt `sample.txt` | Restored file byte-identical to original |
| Missing file | Cancel the file chooser | No action, no crash |
| Corrupted ciphertext | Flip a byte in a `.enc` file, then decrypt | Clear "wrong password or corrupted data" error |
| App restart | Close and reopen the app | No leftover state; behaves the same |

## Security Limitations

- This is an educational implementation, not a security-audited product —
  don't use it to protect anything you can't afford to lose.
- Password strength is the weak point: a short/common password is
  brute-forceable regardless of AES's strength.
- The password lives in memory (as a `char[]`) while the app runs; this is
  standard practice but memory is not literally unrecoverable.
- No key storage, key rotation, or multi-user access-control model — it's a
  single-user local tool.

## Educational-Use Disclaimer

Built for learning applied cryptography, Java GUI development, and secure
coding practices. Not intended, and not verified, for production or
regulated (e.g. HIPAA/PCI) use. Do not use it to encrypt data you don't have
the right to encrypt, and do not use it to build tools that lock other
people out of their own data.

## Future Improvements

- Drag-and-drop file selection
- Password-strength indicator
- Recent-activity list that never stores secrets
- JavaFX version with theming
- Packaged executable JAR / native installer (`jpackage`)
- Optional Caesar Cipher "learning mode" to visually contrast weak vs. strong encryption

## Learning Outcomes

Practical experience with: Java Swing GUI development, event-driven
programming, the `javax.crypto` API, password-based key derivation,
authenticated encryption, safe file I/O, input validation, exception design,
and structuring a multi-package Java project for readability and testing.

## Author

**Name:** *Shravani Margal*
**Course:** *Electronic & Telecommunication engineering*
**GitHub:** https://github.com/shravani358/To-Do-List-Manager-Local-Storage
**LinkedIn:** *https://www.linkedin.com/in/shravani-margal-80a520316?utm_source=share_via&utm_content=profile&utm_medium=member_android*

Project submitted as a Java course project and portfolio proof of work.

