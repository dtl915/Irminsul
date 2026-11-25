package data_access;

import java.nio.file.Path;

/** Test helper: runs in a separate JVM, holds the instance lock until stdin closes or the process is killed. */
public final class LockHolderMain {

    private LockHolderMain() {
    }

    public static void main(String[] args) throws Exception {
        FileStorageSession session = new FileStorageSession(Path.of(args[0]));
        System.out.println(session.acquireInstanceLock() ? "LOCKED" : "DENIED");
        System.out.flush();
        System.in.read();
        session.releaseInstanceLock();
    }
}
