package data_access;

import java.nio.file.Path;

/** Test helper: runs in a separate JVM, holds the instance lock until stdin closes or the process is killed. */
public final class LockHolderMain {

    private LockHolderMain() {
    }

    /**
     * Takes the lock and holds it until stdin closes.
     *
     * @param args the storage directory, as the only argument
     * @throws Exception if the lock can't be taken
     */
    public static void main(String[] args) throws Exception {
        FileStorageSession session = new FileStorageSession(Path.of(args[0]));
        System.out.println(session.acquireInstanceLock() ? "LOCKED" : "DENIED");
        System.out.flush();
        System.in.read();
        session.releaseInstanceLock();
    }
}
