package eu.siacs.conversations.persistance;

import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Versioned, authenticated, chunked storage for private attachment files.
 *
 * <p>This class is the cryptographic storage primitive. It is not yet a replacement for
 * FileBackend: callers must not write plaintext attachments to persistent storage while the
 * remaining transfer and media-reader integrations are being migrated.
 *
 * <p>Decryption is deliberately file-based and atomic. Plaintext is written only to a caller
 * supplied private working file and is made visible at the destination only after every chunk,
 * the authenticated end record, and the absence of trailing bytes have been verified.
 */
public final class EncryptedFileStore {
    private static final String KEY_ALIAS = "ekxn_attachment_master_key_v1";
    private static final byte[] MAGIC = new byte[] {'E', 'K', 'X', 'N', 'F', 'I', 'L', 'E'};
    private static final byte[] END_MARKER = new byte[] {'E', 'N', 'D', '1'};
    private static final int FORMAT_VERSION = 1;
    private static final int CHUNK_SIZE = 256 * 1024;
    private static final int NONCE_PREFIX_BYTES = 8;
    private static final int GCM_NONCE_BYTES = 12;
    private static final int GCM_TAG_BYTES = 16;
    private static final int WRAPPED_KEY_BYTES = GCM_NONCE_BYTES + 32 + GCM_TAG_BYTES;
    private static final int FOOTER_PLAINTEXT_BYTES = 16;
    private static final int FOOTER_CIPHERTEXT_BYTES = FOOTER_PLAINTEXT_BYTES + GCM_TAG_BYTES;
    private static final int MAX_CHUNKS = Integer.MAX_VALUE - 1;
    private static final SecureRandom RANDOM = new SecureRandom();

    private EncryptedFileStore() {}

    /** Returns whether a file starts with this store's container signature. */
    public static boolean isEncryptedContainer(final File file) throws IOException {
        if (file == null || !file.isFile() || file.length() < MAGIC.length) {
            return false;
        }
        final byte[] signature = new byte[MAGIC.length];
        try (InputStream input = new BufferedInputStream(new FileInputStream(file))) {
            int offset = 0;
            while (offset < signature.length) {
                final int count = input.read(signature, offset, signature.length - offset);
                if (count == -1) {
                    return false;
                }
                offset += count;
            }
        }
        return Arrays.equals(MAGIC, signature);
    }

    /**
     * Encrypts a source file into a versioned encrypted container.
     * The destination is replaced only after the complete container is synced successfully.
     */
    public static void encryptFile(final File source, final File destination)
            throws IOException, GeneralSecurityException {
        if (source == null || !source.isFile() || !source.canRead()) {
            throw new IOException("Attachment source is not a readable file");
        }
        try (InputStream input = new FileInputStream(source)) {
            encrypt(input, destination);
        }
    }

    /**
     * Encrypts an input stream into an encrypted container using bounded memory.
     * The input stream is consumed but is not closed by this method.
     */
    public static void encrypt(final InputStream input, final File destination)
            throws IOException, GeneralSecurityException {
        if (input == null) {
            throw new IllegalArgumentException("Input stream is required");
        }
        final File parent = destination == null ? null : destination.getAbsoluteFile().getParentFile();
        if (parent == null || (!parent.isDirectory() && !parent.mkdirs())) {
            throw new IOException("Encrypted attachment directory is unavailable");
        }

        final File temporary = File.createTempFile(tempPrefix(destination), ".enc.tmp", parent);
        boolean committed = false;
        try {
            final byte[] noncePrefix = new byte[NONCE_PREFIX_BYTES];
            RANDOM.nextBytes(noncePrefix);
            final byte[] headerCore = buildHeaderCore(noncePrefix);
            final SecretKey masterKey = getOrCreateMasterKey();
            final byte[] fileKeyBytes = new byte[32];
            RANDOM.nextBytes(fileKeyBytes);
            final byte[] wrappedKey = wrapFileKey(masterKey, fileKeyBytes, headerCore);
            final byte[] headerHash = sha256(concat(headerCore, wrappedKey));
            final SecretKey fileKey = new javax.crypto.spec.SecretKeySpec(fileKeyBytes, "AES");

            try (FileOutputStream fileOutput = new FileOutputStream(temporary);
                    DataOutputStream output =
                            new DataOutputStream(new BufferedOutputStream(fileOutput))) {
                output.write(headerCore);
                output.writeInt(wrappedKey.length);
                output.write(wrappedKey);

                final byte[] buffer = new byte[CHUNK_SIZE];
                long totalBytes = 0;
                int chunkIndex = 0;
                while (true) {
                    final int length = readChunk(input, buffer);
                    if (length == 0) {
                        break;
                    }
                    if (chunkIndex >= MAX_CHUNKS) {
                        throw new IOException("Attachment exceeds the supported chunk count");
                    }
                    final byte[] nonce = nonce(noncePrefix, chunkIndex);
                    final byte[] aad = chunkAad(headerHash, chunkIndex, length);
                    final byte[] encrypted = encryptGcm(fileKey, nonce, aad, buffer, length);
                    output.writeInt(length);
                    output.write(encrypted);
                    totalBytes = Math.addExact(totalBytes, length);
                    chunkIndex++;
                }

                output.writeInt(0);
                final byte[] footer = ByteBuffer.allocate(FOOTER_PLAINTEXT_BYTES)
                        .order(ByteOrder.BIG_ENDIAN)
                        .putLong(chunkIndex)
                        .putLong(totalBytes)
                        .array();
                output.write(encryptGcm(
                        fileKey, nonce(noncePrefix, chunkIndex),
                        footerAad(headerHash, chunkIndex), footer, footer.length));
                output.flush();
                fileOutput.getFD().sync();
            } finally {
                Arrays.fill(fileKeyBytes, (byte) 0);
            }

            replaceAtomically(temporary, destination);
            committed = true;
        } catch (final ArithmeticException e) {
            throw new IOException("Attachment is too large", e);
        } finally {
            if (!committed && temporary.exists() && !temporary.delete()) {
                temporary.deleteOnExit();
            }
        }
    }

    /**
     * Decrypts and verifies a complete encrypted container into a private working file.
     * Do not pass a public/shared-storage destination. The destination is replaced only after
     * successful authentication of the footer and verification that no trailing bytes exist.
     */
    public static void decryptToPrivateFile(final File encryptedSource, final File destination)
            throws IOException, GeneralSecurityException {
        if (encryptedSource == null || !encryptedSource.isFile() || !encryptedSource.canRead()) {
            throw new IOException("Encrypted attachment is not readable");
        }
        final File parent = destination == null ? null : destination.getAbsoluteFile().getParentFile();
        if (parent == null || (!parent.isDirectory() && !parent.mkdirs())) {
            throw new IOException("Private working directory is unavailable");
        }

        final File temporary = File.createTempFile(tempPrefix(destination), ".plain.tmp", parent);
        boolean committed = false;
        try (DataInputStream input =
                        new DataInputStream(new BufferedInputStream(new FileInputStream(encryptedSource)));
                FileOutputStream fileOutput = new FileOutputStream(temporary);
                OutputStream output = new BufferedOutputStream(fileOutput)) {
            final byte[] magic = new byte[MAGIC.length];
            input.readFully(magic);
            if (!Arrays.equals(MAGIC, magic)) {
                throw new GeneralSecurityException("Invalid encrypted attachment signature");
            }
            final int version = input.readInt();
            final int chunkSize = input.readInt();
            final byte[] noncePrefix = new byte[NONCE_PREFIX_BYTES];
            input.readFully(noncePrefix);
            if (version != FORMAT_VERSION || chunkSize != CHUNK_SIZE) {
                throw new GeneralSecurityException("Unsupported encrypted attachment format");
            }

            final byte[] headerCore = buildHeaderCore(noncePrefix);
            final int wrappedLength = input.readInt();
            if (wrappedLength != WRAPPED_KEY_BYTES) {
                throw new GeneralSecurityException("Invalid encrypted attachment key header");
            }
            final byte[] wrappedKey = new byte[wrappedLength];
            input.readFully(wrappedKey);
            final byte[] headerHash = sha256(concat(headerCore, wrappedKey));
            final SecretKey masterKey = getExistingMasterKey();
            final byte[] fileKeyBytes = unwrapFileKey(masterKey, wrappedKey, headerCore);
            final SecretKey fileKey = new javax.crypto.spec.SecretKeySpec(fileKeyBytes, "AES");

            try {
                long totalBytes = 0;
                int chunkIndex = 0;
                boolean shortChunkSeen = false;
                while (true) {
                    final int length = input.readInt();
                    if (length == 0) {
                        final byte[] encryptedFooter = new byte[FOOTER_CIPHERTEXT_BYTES];
                        input.readFully(encryptedFooter);
                        final byte[] footer = decryptGcm(
                                fileKey, nonce(noncePrefix, chunkIndex),
                                footerAad(headerHash, chunkIndex), encryptedFooter);
                        if (footer.length != FOOTER_PLAINTEXT_BYTES) {
                            throw new GeneralSecurityException("Invalid attachment footer");
                        }
                        final ByteBuffer values = ByteBuffer.wrap(footer).order(ByteOrder.BIG_ENDIAN);
                        final long recordedChunks = values.getLong();
                        final long recordedBytes = values.getLong();
                        if (recordedChunks != chunkIndex || recordedBytes != totalBytes) {
                            throw new GeneralSecurityException("Attachment is truncated or inconsistent");
                        }
                        if (input.read() != -1) {
                            throw new GeneralSecurityException("Unexpected data after attachment footer");
                        }
                        break;
                    }
                    if (shortChunkSeen || length < 0 || length > CHUNK_SIZE || chunkIndex >= MAX_CHUNKS) {
                        throw new GeneralSecurityException("Invalid attachment chunk sequence");
                    }
                    final byte[] encrypted = new byte[length + GCM_TAG_BYTES];
                    input.readFully(encrypted);
                    final byte[] plaintext = decryptGcm(
                            fileKey, nonce(noncePrefix, chunkIndex),
                            chunkAad(headerHash, chunkIndex, length), encrypted);
                    if (plaintext.length != length) {
                        throw new GeneralSecurityException("Invalid attachment chunk length");
                    }
                    output.write(plaintext);
                    totalBytes = Math.addExact(totalBytes, plaintext.length);
                    shortChunkSeen = length < CHUNK_SIZE;
                    chunkIndex++;
                }
                output.flush();
                fileOutput.getFD().sync();
            } catch (final ArithmeticException e) {
                throw new IOException("Attachment size overflow", e);
            } finally {
                Arrays.fill(fileKeyBytes, (byte) 0);
            }

            replaceAtomically(temporary, destination);
            committed = true;
        } finally {
            if (!committed && temporary.exists() && !temporary.delete()) {
                temporary.deleteOnExit();
            }
        }
    }

    /**
     * Verifies a complete container by decrypting it to a temporary file in a caller-supplied
     * private directory. The temporary plaintext is deleted before returning.
     */
    public static boolean verify(final File encryptedSource, final File privateDirectory)
            throws IOException, GeneralSecurityException {
        if (privateDirectory == null
                || (!privateDirectory.isDirectory() && !privateDirectory.mkdirs())) {
            throw new IOException("Private verification directory is unavailable");
        }
        final File temporary = File.createTempFile("ekxn-verify-", ".tmp", privateDirectory);
        try {
            decryptToPrivateFile(encryptedSource, temporary);
            return true;
        } finally {
            if (temporary.exists() && !temporary.delete()) {
                temporary.deleteOnExit();
            }
        }
    }

    private static String tempPrefix(final File destination) {
        final String name = destination.getName();
        final String prefix = name.length() >= 3 ? name : (name + "___");
        return prefix.length() > 48 ? prefix.substring(0, 48) : prefix;
    }

    private static byte[] buildHeaderCore(final byte[] noncePrefix) {
        return ByteBuffer.allocate(MAGIC.length + 4 + 4 + NONCE_PREFIX_BYTES)
                .order(ByteOrder.BIG_ENDIAN)
                .put(MAGIC)
                .putInt(FORMAT_VERSION)
                .putInt(CHUNK_SIZE)
                .put(noncePrefix)
                .array();
    }

    private static SecretKey getOrCreateMasterKey() throws GeneralSecurityException {
        synchronized (EncryptedFileStore.class) {
            final KeyStore keyStore = loadKeyStore();
            if (!keyStore.containsAlias(KEY_ALIAS)) {
                final KeyGenerator generator =
                        KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
                generator.init(
                        new KeyGenParameterSpec.Builder(
                                        KEY_ALIAS,
                                        KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                                .setKeySize(256)
                                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                                .build());
                generator.generateKey();
            }
            return (SecretKey) keyStore.getKey(KEY_ALIAS, null);
        }
    }

    private static SecretKey getExistingMasterKey() throws GeneralSecurityException {
        final KeyStore keyStore = loadKeyStore();
        if (!keyStore.containsAlias(KEY_ALIAS)) {
            throw new GeneralSecurityException(
                    "Attachment Keystore key is missing; refusing to generate a replacement");
        }
        return (SecretKey) keyStore.getKey(KEY_ALIAS, null);
    }

    private static KeyStore loadKeyStore() throws GeneralSecurityException {
        try {
            final KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
            keyStore.load(null);
            return keyStore;
        } catch (final IOException e) {
            throw new GeneralSecurityException("Unable to access Android Keystore", e);
        }
    }

    private static byte[] wrapFileKey(
            final SecretKey masterKey, final byte[] fileKey, final byte[] headerCore)
            throws GeneralSecurityException {
        final Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, masterKey);
        cipher.updateAAD(headerCore);
        return concat(cipher.getIV(), cipher.doFinal(fileKey));
    }

    private static byte[] unwrapFileKey(
            final SecretKey masterKey, final byte[] wrapped, final byte[] headerCore)
            throws GeneralSecurityException {
        final byte[] nonce = Arrays.copyOfRange(wrapped, 0, GCM_NONCE_BYTES);
        final byte[] ciphertext = Arrays.copyOfRange(wrapped, GCM_NONCE_BYTES, wrapped.length);
        final Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, masterKey, new GCMParameterSpec(128, nonce));
        cipher.updateAAD(headerCore);
        return cipher.doFinal(ciphertext);
    }

    private static byte[] encryptGcm(
            final SecretKey key, final byte[] nonce, final byte[] aad,
            final byte[] plaintext, final int length) throws GeneralSecurityException {
        final Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, nonce));
        cipher.updateAAD(aad);
        return cipher.doFinal(plaintext, 0, length);
    }

    private static byte[] decryptGcm(
            final SecretKey key, final byte[] nonce, final byte[] aad, final byte[] ciphertext)
            throws GeneralSecurityException {
        final Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, nonce));
        cipher.updateAAD(aad);
        return cipher.doFinal(ciphertext);
    }

    private static byte[] nonce(final byte[] prefix, final int index) {
        return ByteBuffer.allocate(GCM_NONCE_BYTES)
                .order(ByteOrder.BIG_ENDIAN)
                .put(prefix)
                .putInt(index)
                .array();
    }

    private static byte[] chunkAad(final byte[] headerHash, final int index, final int length) {
        return ByteBuffer.allocate(headerHash.length + 8)
                .order(ByteOrder.BIG_ENDIAN)
                .put(headerHash)
                .putInt(index)
                .putInt(length)
                .array();
    }

    private static byte[] footerAad(final byte[] headerHash, final int chunkCount) {
        return concat(headerHash, END_MARKER, ByteBuffer.allocate(4).putInt(chunkCount).array());
    }

    private static byte[] sha256(final byte[] value) throws GeneralSecurityException {
        return MessageDigest.getInstance("SHA-256").digest(value);
    }

    private static byte[] concat(final byte[]... values) {
        int length = 0;
        for (final byte[] value : values) {
            length += value.length;
        }
        final byte[] result = new byte[length];
        int offset = 0;
        for (final byte[] value : values) {
            System.arraycopy(value, 0, result, offset, value.length);
            offset += value.length;
        }
        return result;
    }

    private static int readChunk(final InputStream input, final byte[] buffer) throws IOException {
        int offset = 0;
        while (offset < buffer.length) {
            final int read = input.read(buffer, offset, buffer.length - offset);
            if (read == -1) {
                break;
            }
            if (read == 0) {
                final int single = input.read();
                if (single == -1) {
                    break;
                }
                buffer[offset++] = (byte) single;
            } else {
                offset += read;
            }
        }
        return offset;
    }

    private static void replaceAtomically(final File temporary, final File destination)
            throws IOException {
        try {
            // Both files are created in the destination directory, so this is a same-filesystem
            // POSIX rename. Unlike delete-then-rename, replacement is atomic for readers.
            Os.rename(temporary.getAbsolutePath(), destination.getAbsolutePath());
            final java.io.FileDescriptor directory =
                    Os.open(destination.getAbsoluteFile().getParent(),
                            OsConstants.O_RDONLY, 0);
            try {
                Os.fsync(directory);
            } finally {
                Os.close(directory);
            }
        } catch (final ErrnoException e) {
            throw new IOException("Could not atomically activate completed attachment", e);
        }
    }
}
