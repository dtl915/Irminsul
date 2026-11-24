package data_access;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import use_case.exceptions.RepositoryException;
import use_case.gateway.StorageSession;

// Opens a small lock file next to the database (e.g. ~/.irminsul/irminsul.lock) 
// and asks the operating system for an exclusive lock on it. Returns true if 
// it got the lock, false if another running Irminsul already holds it.
public class FileStorageSession implements StorageSession {
    private FileLock lock;
    private final Path path;

    public FileStorageSession(Path path) {
        this.path = path;
    }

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
        }
    }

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
