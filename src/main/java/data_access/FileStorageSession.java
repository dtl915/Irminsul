package data_access;

import use_case.gateway.StorageSession;

// Opens a small lock file next to the database (e.g. ~/.irminsul/irminsul.lock) 
// and asks the operating system for an exclusive lock on it. Returns true if 
// it got the lock, false if another running Irminsul already holds it.
public class FileStorageSession implements StorageSession {

    @Override
    public boolean acquireInstanceLock() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public void releaseInstanceLock() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

}
