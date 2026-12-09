package eu.siacs.conversations.persistance;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.SecureRandom;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import net.zetetic.database.sqlcipher.SQLiteDatabase;

/** Protects the SQLCipher passphrase with an AES key held by Android Keystore. */
final class DatabaseKeyManager {
    private static final String PREFERENCES = "ekxn_secure_database_key";
    private static final String WRAPPED_KEY = "wrapped_passphrase";
    private static final String KEY_ALIAS = "ekxn_history_database_wrapping_key_v1";
    private static final int PASSPHRASE_BYTES = 32;
    private static final int GCM_NONCE_BYTES = 12;
    private static final int GCM_TAG_BITS = 128;
    private static final byte[] SQLITE_HEADER =
            new byte[] {'S', 'Q', 'L', 'i', 't', 'e', ' ', 'f', 'o', 'r', 'm', 'a', 't', ' ', '3', 0};

    private DatabaseKeyManager() {}

    static synchronized byte[] getDatabasePassphrase(final Context context) {
        try {
            System.loadLibrary("sqlcipher");
            final Context app = context.getApplicationContext();
            final SharedPreferences prefs = app.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
            final String wrapped = prefs.getString(WRAPPED_KEY, null);
            final byte[] passphrase;
            if (wrapped != null) {
                passphrase = unwrapPassphrase(getWrappingKey(), wrapped);
            } else {
                final File database = app.getDatabasePath("history");
                final File migrationBackup = new File(database.getPath() + ".plaintext-migration");
                final File existing = database.exists() ? database : migrationBackup;
                if (existing.exists() && existing.length() > 0 && !isPlaintextSQLite(existing)) {
                    throw new GeneralSecurityException(
                            "Encrypted database exists but its Keystore-wrapped key is missing");
                }
                final byte[] generated = new byte[PASSPHRASE_BYTES];
                new SecureRandom().nextBytes(generated);
                final String encrypted = wrapPassphrase(getWrappingKey(), generated);
                if (!prefs.edit().putString(WRAPPED_KEY, encrypted).commit()) {
                    throw new GeneralSecurityException("Could not persist wrapped database key");
                }
                passphrase = generated;
            }
            migratePlaintextDatabaseIfNeeded(app, passphrase);
            return passphrase;
        } catch (final Exception e) {
            throw new IllegalStateException(
                    "Unable to unlock encrypted message database. Existing data was not deleted.", e);
        }
    }

    private static SecretKey getWrappingKey() throws GeneralSecurityException, IOException {
        final KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        if (!store.containsAlias(KEY_ALIAS)) {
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
        return (SecretKey) store.getKey(KEY_ALIAS, null);
    }

    private static String wrapPassphrase(final SecretKey key, final byte[] passphrase)
            throws GeneralSecurityException {
        final Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key);
        final byte[] nonce = cipher.getIV();
        final byte[] ciphertext = cipher.doFinal(passphrase);
        final byte[] combined = new byte[nonce.length + ciphertext.length];
        System.arraycopy(nonce, 0, combined, 0, nonce.length);
        System.arraycopy(ciphertext, 0, combined, nonce.length, ciphertext.length);
        return Base64.encodeToString(combined, Base64.NO_WRAP);
    }

    private static byte[] unwrapPassphrase(final SecretKey key, final String wrapped)
            throws GeneralSecurityException {
        final byte[] combined = Base64.decode(wrapped, Base64.NO_WRAP);
        if (combined.length <= GCM_NONCE_BYTES) {
            throw new GeneralSecurityException("Invalid wrapped database key");
        }
        final byte[] nonce = new byte[GCM_NONCE_BYTES];
        final byte[] ciphertext = new byte[combined.length - GCM_NONCE_BYTES];
        System.arraycopy(combined, 0, nonce, 0, nonce.length);
        System.arraycopy(combined, nonce.length, ciphertext, 0, ciphertext.length);
        final Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, nonce));
        return cipher.doFinal(ciphertext);
    }

    private static void migratePlaintextDatabaseIfNeeded(
            final Context context, final byte[] passphrase) throws Exception {
        final File database = context.getDatabasePath("history");
        final File backup = new File(database.getPath() + ".plaintext-migration");
        final File temporary = new File(database.getPath() + ".encrypted-new");
        final File source = database.exists() ? database : backup;
        if (!source.exists() || source.length() == 0) {
            if (backup.exists() && !backup.delete()) {
                throw new IOException("Could not remove stale migration backup");
            }
            return;
        }
        if (!isPlaintextSQLite(source)) {
            verifyEncryptedDatabase(source, passphrase);
            if (backup.exists() && !backup.delete()) {
                throw new IOException("Could not remove completed migration backup");
            }
            return;
        }
        if (temporary.exists() && !temporary.delete()) {
            throw new IOException("Could not clear incomplete encrypted migration");
        }

        SQLiteDatabase legacy = null;
        try {
            legacy = SQLiteDatabase.openDatabase(
                    source.getAbsolutePath(), new byte[0], null,
                    SQLiteDatabase.OPEN_READWRITE, null, null);
            executeQuery(legacy, "PRAGMA wal_checkpoint(TRUNCATE)");
            executeQuery(legacy, "PRAGMA journal_mode=DELETE");
            final int oldVersion = legacy.getVersion();
            final String target = temporary.getAbsolutePath().replace("'", "''");
            legacy.rawExecSQL(
                    "ATTACH DATABASE '" + target + "' AS encrypted KEY \"x'"
                            + toHex(passphrase) + "'\"");
            executeQuery(legacy, "SELECT sqlcipher_export('encrypted')");
            legacy.rawExecSQL("DETACH DATABASE encrypted");
            legacy.close();
            legacy = null;

            final SQLiteDatabase encrypted = SQLiteDatabase.openDatabase(
                    temporary.getAbsolutePath(), passphrase, null,
                    SQLiteDatabase.OPEN_READWRITE, null, null);
            try {
                encrypted.setVersion(oldVersion);
                verifyDatabaseHandle(encrypted);
            } finally {
                encrypted.close();
            }

            deleteSidecars(database);
            if (database.exists() && !database.renameTo(backup)) {
                throw new IOException("Could not preserve original database during migration");
            }
            if (!temporary.renameTo(database)) {
                if (backup.exists()) backup.renameTo(database);
                throw new IOException("Could not activate encrypted database");
            }
            deleteSidecars(backup);
            if (backup.exists() && !backup.delete()) {
                throw new IOException("Encrypted database active, but plaintext cleanup failed");
            }
        } finally {
            if (legacy != null) legacy.close();
            if (temporary.exists()) temporary.delete();
        }
    }

    private static void verifyEncryptedDatabase(final File file, final byte[] passphrase)
            throws Exception {
        final SQLiteDatabase database = SQLiteDatabase.openDatabase(
                file.getAbsolutePath(), passphrase, null,
                SQLiteDatabase.OPEN_READONLY, null, null);
        try {
            verifyDatabaseHandle(database);
        } finally {
            database.close();
        }
    }

    private static void verifyDatabaseHandle(final SQLiteDatabase database) throws Exception {
        try (final android.database.Cursor cursor =
                database.rawQuery("PRAGMA integrity_check", null)) {
            if (!cursor.moveToFirst() || !"ok".equalsIgnoreCase(cursor.getString(0))) {
                throw new GeneralSecurityException("Encrypted database integrity check failed");
            }
        }
    }

    private static boolean isPlaintextSQLite(final File file) throws IOException {
        final byte[] header = new byte[SQLITE_HEADER.length];
        try (final FileInputStream input = new FileInputStream(file)) {
            int offset = 0;
            while (offset < header.length) {
                final int read = input.read(header, offset, header.length - offset);
                if (read < 0) return false;
                offset += read;
            }
        }
        return java.util.Arrays.equals(header, SQLITE_HEADER);
    }

    private static void deleteSidecars(final File database) {
        for (final String suffix : new String[] {"-wal", "-shm", "-journal"}) {
            final File sidecar = new File(database.getPath() + suffix);
            if (sidecar.exists()) sidecar.delete();
        }
    }

    private static void executeQuery(final SQLiteDatabase database, final String sql) {
        try (final android.database.Cursor cursor = database.rawQuery(sql, null)) {
            // SQLite cursors are lazy; advance to force PRAGMA/export execution.
            if (cursor.moveToFirst()) {
                cursor.getString(0);
            }
        }
    }

    private static String toHex(final byte[] bytes) {
        final char[] digits = "0123456789abcdef".toCharArray();
        final char[] result = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            final int value = bytes[i] & 0xff;
            result[i * 2] = digits[value >>> 4];
            result[i * 2 + 1] = digits[value & 0x0f];
        }
        return new String(result);
    }
}
