package data_access;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import use_case.exceptions.RepositoryException;

class FileStorageSessionTest {

    /** A folder for this test's files. */
    @TempDir
    private Path dir;

    @Test
    void acquireCreatesFileAndMissingParentDirectories() {
        Path lockFile = dir.resolve("a/b/irminsul.lock");
        FileStorageSession session = new FileStorageSession(lockFile);

        assertTrue(session.acquireInstanceLock());
        assertTrue(Files.exists(lockFile));
        session.releaseInstanceLock();
    }

    @Test
    void constructorDoesNotTouchTheFileSystem() {
        Path lockFile = dir.resolve("sub/irminsul.lock");
        new FileStorageSession(lockFile);
        assertFalse(Files.exists(lockFile.getParent()));
    }

    @Test
    void acquireWorksWhenLockFileAlreadyExists() throws IOException {
        Path lockFile = dir.resolve("irminsul.lock");
        Files.createFile(lockFile);
        FileStorageSession session = new FileStorageSession(lockFile);

        assertTrue(session.acquireInstanceLock());
        session.releaseInstanceLock();
    }

    @Test
    void secondAcquireWhileHeldReturnsFalse() {
        Path lockFile = dir.resolve("irminsul.lock");
        FileStorageSession first = new FileStorageSession(lockFile);
        FileStorageSession second = new FileStorageSession(lockFile);
        assertTrue(first.acquireInstanceLock());

        // Within one JVM the OS reports the overlap as an exception; it must map to false.
        assertFalse(second.acquireInstanceLock());
        first.releaseInstanceLock();
    }

    @Test
    void lockCanBeReacquiredAfterRelease() {
        Path lockFile = dir.resolve("irminsul.lock");
        FileStorageSession first = new FileStorageSession(lockFile);
        assertTrue(first.acquireInstanceLock());
        first.releaseInstanceLock();

        FileStorageSession second = new FileStorageSession(lockFile);
        assertTrue(second.acquireInstanceLock());
        second.releaseInstanceLock();
    }

    @Test
    void sameSessionCanReacquireAfterRelease() {
        FileStorageSession session = new FileStorageSession(dir.resolve("irminsul.lock"));
        assertTrue(session.acquireInstanceLock());
        session.releaseInstanceLock();
        assertTrue(session.acquireInstanceLock());
        session.releaseInstanceLock();
    }

    @Test
    void releaseWithoutAcquireDoesNothing() {
        FileStorageSession session = new FileStorageSession(dir.resolve("irminsul.lock"));
        assertDoesNotThrow(session::releaseInstanceLock);
    }

    @Test
    void releaseTwiceIsSafe() {
        FileStorageSession session = new FileStorageSession(dir.resolve("irminsul.lock"));
        session.acquireInstanceLock();
        session.releaseInstanceLock();
        assertDoesNotThrow(session::releaseInstanceLock);
    }

    @Test
    void acquireWrapsIoErrorInRepositoryException() throws IOException {
        Path blocker = dir.resolve("file");
        Files.createFile(blocker);
        // parent of the lock file is a regular file, so directories can't be created
        FileStorageSession session = new FileStorageSession(blocker.resolve("irminsul.lock"));

        RepositoryException e = assertThrows(RepositoryException.class, session::acquireInstanceLock);
        assertTrue(e.getCause() instanceof IOException);
    }
}
