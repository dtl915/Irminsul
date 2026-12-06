package data_access;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import use_case.exceptions.RepositoryException;
import use_case.gateway.StorageSession;

// Opens a small lock file next to the database (e.g. ~/.irminsul/irminsul.lock)
// and asks the operating system for an exclusive lock on it. Returns true if
// it got the lock, false if another running Irminsul already holds it.
public class FileStorageSession implements StorageSession {
    /** The lock held on the lock file, or null when none is held. */
    private FileLock lock;
    /** The lock file. */
    private final Path path;

    /**
     * Creates a session that locks the given file.
     * Nothing is created or locked until {@link #acquireInstanceLock()} is called.
     *
     * @param path the lock file, e.g. ~/.irminsul/irminsul.lock
     */
    public FileStorageSession(Path path) {
        this.path = path;
    }

    /**
     * Creates the lock file's parent directories and the file if needed, then
     * tries to take an exclusive OS lock on it without waiting.
     *
     * @return true if the lock was acquired; false if another process holds it
     * @throws RepositoryException if the directories or file can't be created or
     *                             opened
     */
    @Override
    public boolean acquireInstanceLock() {
        try {
            Files.createDirectories(path.getParent());
            FileChannel channel = FileChannel.open(path, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            lock = channel.tryLock();
            if (lock == null) {
                channel.close();
                return false;
            }
            return true;
        } catch (IOException e) {
            throw new RepositoryException("Couldn't lock the instance lock file", e);
        } catch (OverlappingFileLockException e) {
            return false;
        }
    }

    /**
     * Releases the lock by closing its channel. Does nothing if no lock is
     * held, so it is safe to call repeatedly.
     *
     * @throws RepositoryException if the channel can't be closed
     */
    @Override
    public void releaseInstanceLock() {
        try {
            if (lock != null) {
                lock.channel().close();
                lock = null;
            }

        } catch (IOException e) {
            throw new RepositoryException("failed to release file lock", e);
        }
    }

}
