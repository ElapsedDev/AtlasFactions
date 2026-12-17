package com.massivecraft.factions.storage.json;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.locks.Lock;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/** A primary document and its optional legacy sidecar share one writer revision. */
public final class JsonFilePair<A, B> {

    private static final Logger LOGGER = Logger.getLogger(JsonFilePair.class.getName());

    private final VersionedJsonFile<A> primary;
    private final VersionedJsonFile<B> sidecar;
    private final BiConsumer<A, B> validatePair;
    private final Replacement live;
    private final Replacement backup;
    private final Lock firstLock;
    private final Lock secondLock;

    public JsonFilePair(VersionedJsonFile<A> primary, VersionedJsonFile<B> sidecar,
                        BiConsumer<A, B> validatePair) {
        if (primary.fileLock == sidecar.fileLock) {
            throw new IllegalArgumentException("A JSON file pair requires two distinct paths");
        }
        this.primary = primary;
        this.sidecar = sidecar;
        this.validatePair = validatePair;
        live = new Replacement(primary.file, sidecar.file);
        backup = new Replacement(primary.backupFile, sidecar.backupFile);
        boolean inOrder = primary.file.toPath().normalize().compareTo(sidecar.file.toPath().normalize()) < 0;
        firstLock = inOrder ? primary.fileLock : sidecar.fileLock;
        secondLock = inOrder ? sidecar.fileLock : primary.fileLock;
    }

    public <R> R load(BiFunction<A, B, R> combine) {
        return withFiles(() -> {
            if (!sidecar.hasStoredData()) return combine.apply(primary.load(), sidecar.load());

            // Check both live formats before touching either file, even if one is corrupt.
            List<JsonStorageException> failures = new ArrayList<>(2);
            A left = loadLive(primary, failures);
            B right = loadLive(sidecar, failures);
            if (left != null && right != null) {
                validatePair.accept(left, right);
                return combine.apply(left, right);
            }

            byte[] leftBytes;
            byte[] rightBytes;
            A previousLeft;
            B previousRight;
            try {
                leftBytes = VersionedJsonFile.read(primary.backupFile);
                rightBytes = VersionedJsonFile.read(sidecar.backupFile);
                previousLeft = primary.decode(leftBytes, primary.backupFile);
                previousRight = sidecar.decode(rightBytes, sidecar.backupFile);
                validatePair.accept(previousLeft, previousRight);
            } catch (JsonStorageException ex) {
                JsonStorageException failure = new JsonStorageException(
                        "Cannot restore a complete JSON backup pair for " + primary.file, ex);
                failures.forEach(failure::addSuppressed);
                throw failure;
            }

            if (left == null && primary.file.exists()) primary.quarantineLiveFile();
            if (right == null && sidecar.file.exists()) sidecar.quarantineLiveFile();
            live.replace(leftBytes, rightBytes);
            LOGGER.log(Level.WARNING, "Restored both JSON backups for {0} and {1}",
                    new Object[] {primary.file, sidecar.file});
            return combine.apply(previousLeft, previousRight);
        });
    }

    private static <T> T loadLive(VersionedJsonFile<T> storage, List<JsonStorageException> failures) {
        if (!storage.file.exists()) return null;
        byte[] bytes = VersionedJsonFile.read(storage.file);
        try {
            return storage.decode(bytes, storage.file);
        } catch (UnsupportedJsonFormatException ex) {
            throw ex;
        } catch (JsonStorageException ex) {
            failures.add(ex);
            return null;
        }
    }

    public Runnable prepareSave(A firstValue, B secondValue) {
        validatePair.accept(firstValue, secondValue);
        byte[] left = primary.prepareSave(firstValue);
        byte[] right = sidecar.prepareSave(secondValue);
        return () -> withFiles(() -> {
            // Never rotate a damaged or incomplete pair into the last good backups.
            if (primary.file.exists()) {
                byte[] oldLeft = VersionedJsonFile.read(primary.file);
                A previous = primary.decode(oldLeft, primary.file);
                if (sidecar.file.exists()) {
                    byte[] oldRight = VersionedJsonFile.read(sidecar.file);
                    validatePair.accept(previous, sidecar.decode(oldRight, sidecar.file));
                    backup.replace(oldLeft, oldRight);
                } else {
                    backupLegacyPrimary(oldLeft);
                }
            } else if (primary.hasStoredData() || sidecar.hasStoredData()) {
                throw new JsonStorageException("Missing primary JSON file. Recover before saving " + primary.file);
            }
            live.replace(left, right);
            return null;
        });
    }

    private void backupLegacyPrimary(byte[] oldLeft) {
        byte[] empty = sidecar.prepareSave(sidecar.defaultValue());
        if (!sidecar.hasStoredData()) {
            backup.replace(oldLeft, empty);
            return;
        }

        // A first save can finish backup rotation and then fail before the live marker.
        // Only that exact backup pair proves the missing sidecar was originally empty.
        if (!Arrays.equals(oldLeft, VersionedJsonFile.read(primary.backupFile))
                || !Arrays.equals(empty, VersionedJsonFile.read(sidecar.backupFile))) {
            throw new JsonStorageException("Missing live metadata. Recover a matching pair before saving " + primary.file);
        }
    }

    private <R> R withFiles(Supplier<R> operation) {
        firstLock.lock();
        secondLock.lock();
        try {
            primary.checkStoragePaths();
            sidecar.checkStoragePaths();
            backup.recover();
            live.recover();
            return operation.get();
        } finally {
            secondLock.unlock();
            firstLock.unlock();
        }
    }

    // Rotate backups with the same protocol. A crash between backup moves must not mix revisions.
    private final class Replacement {
        private final File left;
        private final File right;
        private final File stagedLeft;
        private final File stagedRight;
        private final File marker;

        Replacement(File left, File right) {
            this.left = left;
            this.right = right;
            stagedLeft = new File(left.getPath() + ".tmp");
            stagedRight = new File(right.getPath() + ".tmp");
            marker = new File(left.getPath() + ".pending");
        }

        void replace(byte[] leftBytes, byte[] rightBytes) {
            try {
                VersionedJsonFile.writeTemporary(stagedLeft, leftBytes);
                VersionedJsonFile.writeTemporary(stagedRight, rightBytes);
                VersionedJsonFile.writeReplacement(marker, fingerprint(leftBytes, rightBytes));
                publish(stagedLeft, stagedRight);
            } finally {
                if (!marker.exists()) {
                    VersionedJsonFile.discardTemporary(stagedLeft);
                    VersionedJsonFile.discardTemporary(stagedRight);
                }
            }
        }

        void recover() {
            if (!marker.exists()) return;
            File leftSource = stagedLeft.exists() ? stagedLeft : left;
            File rightSource = stagedRight.exists() ? stagedRight : right;
            byte[] a = VersionedJsonFile.read(leftSource);
            byte[] b = VersionedJsonFile.read(rightSource);
            if (!MessageDigest.isEqual(VersionedJsonFile.read(marker), fingerprint(a, b))) {
                throw new JsonStorageException("Cannot verify interrupted JSON save. Inspect " + marker);
            }
            validatePair.accept(primary.decode(a, leftSource), sidecar.decode(b, rightSource));
            if (leftSource.equals(stagedLeft) && left.exists()) primary.decode(VersionedJsonFile.read(left), left);
            if (rightSource.equals(stagedRight) && right.exists()) sidecar.decode(VersionedJsonFile.read(right), right);
            publish(leftSource, rightSource);
            LOGGER.log(Level.WARNING, "Completed interrupted JSON save for {0} and {1}", new Object[] {left, right});
        }

        private void publish(File leftSource, File rightSource) {
            if (!leftSource.equals(left)) VersionedJsonFile.publish(leftSource, left);
            if (!rightSource.equals(right)) VersionedJsonFile.publish(rightSource, right);
            try {
                Files.delete(marker.toPath());
            } catch (IOException ex) {
                throw new JsonStorageException("Failed to remove JSON recovery marker: " + marker, ex);
            }
        }
    }

    private static byte[] fingerprint(byte[] left, byte[] right) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(left);
            digest.update((byte) 0);
            return digest.digest(right);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable", ex);
        }
    }
}
