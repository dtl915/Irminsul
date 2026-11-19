package use_case.gateway;

import use_case.exceptions.RepositoryException;

public interface StorageSession {

    /**
     * Tries to become the only running instance of the application.
     *
     * @return true if this instance acquired the lock;
     *         false if another running instance already holds it
     * @throws RepositoryException if the lock file cannot be created or opened
     */
    boolean acquireInstanceLock();

    /**
     * Releases the instance lock when the application shuts down.
     * Safe to call more than once, or when the lock was never acquired.
     */
    void releaseInstanceLock();
}