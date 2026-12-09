package eu.siacs.conversations.persistance;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.content.Context;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.Random;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Device tests for the Android Keystore-backed encrypted attachment container. */
@RunWith(AndroidJUnit4.class)
public class EncryptedFileStoreTest {
    private File directory;
    private File source;
    private File encrypted;
    private File restored;

    @Before
    public void setUp() throws IOException {
        final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        directory = new File(context.getCacheDir(), "encrypted-file-store-tests");
        if (!directory.exists() && !directory.mkdirs()) {
            throw new IOException("Could not create test directory");
        }
        source = new File(directory, "source.bin");
        encrypted = new File(directory, "source.ekx");
        restored = new File(directory, "restored.bin");
    }

    @After
    public void tearDown() {
        delete(source);
        delete(encrypted);
        delete(restored);
        final File[] leftovers = directory.listFiles();
        if (leftovers != null) {
            for (final File file : leftovers) {
                delete(file);
            }
        }
    }

    @Test
    public void roundTripsEmptyFile() throws Exception {
        roundTrip(new byte[0]);
    }

    @Test
    public void roundTripsSmallFile() throws Exception {
        roundTrip(bytes(8193));
    }

    @Test
    public void roundTripsExactChunkBoundary() throws Exception {
        roundTrip(bytes(256 * 1024));
    }

    @Test
    public void roundTripsMultipleChunksAndShortFinalChunk() throws Exception {
        roundTrip(bytes(256 * 1024 * 2 + 37));
    }

    @Test
    public void rejectsModifiedCiphertextWithoutReplacingExistingDestination() throws Exception {
        final byte[] original = bytes(256 * 1024 + 19);
        write(source, original);
        EncryptedFileStore.encryptFile(source, encrypted);
        final byte[] damaged = read(encrypted);
        damaged[damaged.length / 2] ^= 0x40;
        write(encrypted, damaged);

        final byte[] sentinel = "keep-existing-destination".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        write(restored, sentinel);
        try {
            EncryptedFileStore.decryptToPrivateFile(encrypted, restored);
            fail("Modified ciphertext must be rejected");
        } catch (final GeneralSecurityException | IOException expected) {
            assertArrayEquals(sentinel, read(restored));
        }
    }

    @Test
    public void rejectsTruncatedContainer() throws Exception {
        write(source, bytes(300 * 1024));
        EncryptedFileStore.encryptFile(source, encrypted);
        final byte[] complete = read(encrypted);
        write(encrypted, Arrays.copyOf(complete, complete.length - 7));
        try {
            EncryptedFileStore.verify(encrypted, directory);
            fail("Truncated container must be rejected");
        } catch (final GeneralSecurityException | IOException expected) {
            assertTrue(encrypted.length() > 0);
        }
    }

    private void roundTrip(final byte[] content) throws Exception {
        write(source, content);
        EncryptedFileStore.encryptFile(source, encrypted);
        assertTrue(encrypted.isFile());
        assertTrue(encrypted.length() > 0);
        assertTrue(EncryptedFileStore.verify(encrypted, directory));
        EncryptedFileStore.decryptToPrivateFile(encrypted, restored);
        assertArrayEquals(content, read(restored));
    }

    private static byte[] bytes(final int size) {
        final byte[] content = new byte[size];
        new Random(0x454b584eL + size).nextBytes(content);
        return content;
    }

    private static void write(final File file, final byte[] data) throws IOException {
        try (FileOutputStream output = new FileOutputStream(file)) {
            output.write(data);
            output.getFD().sync();
        }
    }

    private static byte[] read(final File file) throws IOException {
        final byte[] result = new byte[(int) file.length()];
        try (FileInputStream input = new FileInputStream(file)) {
            int offset = 0;
            while (offset < result.length) {
                final int count = input.read(result, offset, result.length - offset);
                if (count < 0) {
                    throw new IOException("Unexpected end of test file");
                }
                offset += count;
            }
        }
        return result;
    }

    private static void delete(final File file) {
        if (file != null && file.exists()) {
            file.delete();
        }
    }
}
