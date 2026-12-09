# Encrypted attachment storage

## Security objective

Attachments received by the app must remain encrypted at rest in the app's private storage. The app must not place received attachments in public Downloads, Pictures, DCIM, Movies, Documents, or other shared collections automatically. A user-initiated export is the only operation that may create a plaintext copy outside the private store; the destination app or storage provider then controls that copy.

This is separate from SQLCipher and OMEMO:
- SQLCipher protects the message database, not attachment bytes.
- OMEMO protects message/file content in transit and during protocol-level encryption, not a downloaded plaintext file after decryption.

## Audit findings on the current branch

The audit was performed against `security/encrypted-local-database` at commit `e06fbbb956e415a00fe4cf5c7fde1aa5ab834988`.

### Persistent attachment paths

- `FileBackend.getStorageLocation()` consults `AppSettings.isUseSharedStorage()`. When enabled, it places files in public media directories (Downloads, Pictures, DCIM, Movies, Documents, AudioBooks, or Recordings). Otherwise it uses `filesDir/attachments`.
- `FileBackend.copyFileToPrivateStorage()` copies selected files directly to the destination with `FileOutputStream`.
- `FileBackend.copyImageToPrivateStorage()` decodes and recompresses images, then writes the result directly to the destination with `FileOutputStream`.
- `HttpDownloadConnection` writes HTTP response bytes directly to a file and supports range-resume by appending to that file.
- OMEMO HTTP downloads are first stored in `cacheDir` as protocol ciphertext; `decryptFile()` currently writes the resulting plaintext directly to the attachment destination.
- `HttpUploadConnection` expects a `File` and supplies it to the upload-slot request and HTTP request body.
- `JingleFileTransferConnection` also uses file-backed streams for transfer.
- PGP encryption/decryption paths use separate input and output `File` objects and must be adapted without weakening their existing semantics.

### Readers and derived data

- `AudioPlayer` passes the attachment path directly to Android MediaPlayer.
- `FileBackend` uses file paths for image decoding, video metadata, PDF rendering, and media metadata.
- `file_paths.xml` grants the app's `FileProvider` an `external-path` rooted at `/`; this broad exposure must be removed or narrowed when attachment sharing is redesigned.
- Camera captures and voice recordings initially use plaintext cache paths before being copied into the message attachment store. These staging paths need explicit lifecycle and cleanup treatment; they are not encrypted by the current attachment copy routines.
- `MediaAdapter` stores generated preview bitmaps in an in-memory LRU cache.
- Avatar downloads use cache files under `cacheDir/avatars`; these are not currently encrypted at rest.
- Sharing uses `FileProvider` and currently exposes the attachment file path to other apps.
- Message deletion currently deletes the file returned by `FileBackend.getFile()`; encrypted storage must also remove metadata, temporary plaintext, and derived on-disk artifacts.

A repository-wide caller audit also identified message-file access in notifications, conversation UI, message adapters, PGP services, HTTP upload/download, Jingle transfer, and attachment selection. These call sites need to be migrated deliberately; changing the meaning of `getFile()` alone would break existing readers and writers.

## Required storage design

1. Use a random 256-bit data-encryption key per stored file.
2. Wrap each file key with a separate AES-256-GCM key held by Android Keystore. If the Keystore key is missing or invalid, fail closed; do not silently generate a replacement and lose access to existing files.
3. Use a versioned container format with authenticated metadata and independently authenticated chunks. Use unique per-file nonce material and a monotonically increasing chunk counter; authenticate chunk index, length, and header as associated data.
4. Authenticate an explicit end-of-file record so truncation, missing chunks, reordering, and appended data are detected. Readers must verify the complete stream before treating it as valid.
5. Stream data in bounded memory. Do not read entire videos, audio files, or documents into RAM.
6. Write encrypted staging data and atomically replace the destination only after the final authentication record has been written and synced. Failed/cancelled writes must not leave a valid-looking partial attachment.
7. Keep received attachments in app-private storage. Remove the shared-storage preference from the default receive path; exports must use an explicit user action and Android's document/media picker APIs.
8. Adapt image, video, PDF, audio, upload, download, PGP, OMEMO, and Jingle paths to consume encrypted streams. Where an Android API requires a seekable `File`, create a short-lived plaintext working copy in private cache with restrictive lifecycle cleanup, never in public storage; prefer descriptor/stream-based APIs where supported.
9. Encrypt avatar/cache files that persist to disk, or keep only non-sensitive derived data in memory. Avoid writing attachment contents, keys, or sensitive paths to logs.
10. Delete encrypted originals, temporary working files, and on-disk previews when their owning message/avatar is deleted or replaced.

## Implementation order

- **Foundation:** implement and test the versioned chunked AES-GCM container, Keystore-wrapped per-file keys, atomic writes, corruption/truncation detection, and bounded-memory streaming.
- **FileBackend:** make the encrypted store the only persistent destination for attachments; adapt copy, image conversion, metadata, preview, deletion, and migration behavior.
- **Transfers:** adapt HTTP download/resume, OMEMO decrypt, HTTP upload, PGP, and Jingle to stream through the encrypted store. A plaintext staging file must never be the persistent download target.
- **Readers and sharing:** adapt audio/video/PDF/image viewing and sharing. Any unavoidable plaintext working copy must be private, short-lived, and cleaned up on success, cancellation, exception, process restart, and message deletion.
- **Avatars and caches:** encrypt persisted avatar/cache content or avoid persistent plaintext caches. Also remove/narrow the broad FileProvider external root and audit plaintext camera/recording staging.
- **Export and settings:** make external export explicit and user-initiated; remove automatic shared-storage writes.
- **Validation:** run unit/instrumentation tests and CI, then verify on a device.

## Acceptance tests

- Round-trip empty, small, exact-chunk, multi-chunk, and large files.
- Reject modified header, modified ciphertext/tag, reordered chunks, truncated final chunk, missing footer, invalid chunk length, and trailing bytes.
- Verify that a failed or cancelled write does not replace a previously valid attachment.
- Verify that a missing/invalid Keystore key fails closed and never silently creates a new file key for existing data.
- Verify that normal receive, auto-accept, range-resume, OMEMO, PGP, HTTP upload, Jingle, audio playback, image/video/PDF preview, share/export, and deletion all work.
- Inspect app files/cache and public media collections after each workflow: persistent attachment bytes must be ciphertext; plaintext working copies must be private and removed after use.
- Test app force-stop/restart during transfers, low storage, and process death during cleanup.
