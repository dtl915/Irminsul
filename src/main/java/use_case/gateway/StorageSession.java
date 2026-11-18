package use_case.gateway;

public interface StorageSession {

    /**
     * Tries to become the only running instance of the application.
     * 
     * @return true if no instance of the app is running, false otherwise
     */
    boolean acquireInstanceLock();

    /**
     * releases the instance lock when shutting down the app
     */
    void releaseInstanceLock();
}
