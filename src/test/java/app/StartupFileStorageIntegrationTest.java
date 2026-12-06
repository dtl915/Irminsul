package app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import data_access.FileStorageSession;
import data_access.LockHolderMain;
import entity.Topic;
import interface_adapter.startup.StartupController;
import interface_adapter.startup.StartupPresenter;
import interface_adapter.view_model.startup.StartupViewModel;
import use_case.gateway.TopicRepository;
import use_case.gateway.TopicSummary;
import use_case.startup.StartupInteractor;

/**
 * Startup use case wired to the real {@link FileStorageSession} and a real lock file.
 * The topic repository is a fake because JdbcTopicRepository is not implemented yet.
 */
class StartupFileStorageIntegrationTest {

    /** The message shown when another instance holds the lock. */
    private static final String ALREADY_RUNNING = "Irminsul is already running";

    /** A folder for this test's lock file. */
    @TempDir
    private Path dir;

    /** The lock file the instances share. */
    private Path lockFile;
    /** The other process, while it holds the lock. */
    private Process holder;

    @BeforeEach
    void setUp() {
        lockFile = dir.resolve("data/irminsul.lock");
    }

    @AfterEach
    void tearDown() {
        if (holder != null) {
            holder.destroyForcibly();
        }
    }

    /** One complete startup stack over the shared lock file. */
    private final class App {
        /** The startup screen's view model. */
        private final StartupViewModel vm = new StartupViewModel();
        /** The topics this instance lists. */
        private final FakeRepo repo = new FakeRepo();
        /** Starts this instance. */
        private final StartupController controller = new StartupController(
                new StartupInteractor(new FileStorageSession(lockFile), new StartupPresenter(vm), repo));
    }

    @Test
    void startCreatesLockFileAndShowsTopics() {
        App app = new App();
        TopicSummary t = new TopicSummary("1", "Algebra", Instant.EPOCH);
        app.repo.topics = List.of(t);

        app.controller.start();

        assertTrue(Files.exists(lockFile));
        assertEquals(List.of(t), app.vm.getState().topics());
        assertNull(app.vm.getState().errorMessage());
        app.controller.shutdown();
    }

    @Test
    void secondInstanceInSameJvmIsRefusedAndReadsNoTopics() {
        App first = new App();
        App second = new App();
        first.controller.start();

        second.controller.start();

        assertEquals(ALREADY_RUNNING, second.vm.getState().errorMessage());
        assertEquals(0, second.repo.listCalls);
        assertNull(first.vm.getState().errorMessage());
        first.controller.shutdown();
    }

    @Test
    void newInstanceCanStartAfterFirstShutsDown() {
        App first = new App();
        first.controller.start();
        first.controller.shutdown();

        App second = new App();
        second.controller.start();

        assertNull(second.vm.getState().errorMessage());
        assertEquals(1, second.repo.listCalls);
        second.controller.shutdown();
    }

    @Test
    void shutdownWithoutStartIsSafe() {
        App app = new App();
        app.controller.shutdown();
        assertNull(app.vm.getState().errorMessage());
    }

    @Test
    void staleLockFileFromEarlierRunDoesNotBlockStartup() throws IOException {
        Files.createDirectories(lockFile.getParent());
        Files.writeString(lockFile, "left over from a previous run");

        App app = new App();
        app.controller.start();

        assertNull(app.vm.getState().errorMessage());
        assertEquals(1, app.repo.listCalls);
        app.controller.shutdown();
    }

    @Test
    void unusableLockLocationShowsDataFolderError() throws IOException {
        Path blocker = dir.resolve("not-a-folder");
        Files.createFile(blocker);
        lockFile = blocker.resolve("irminsul.lock");

        App app = new App();
        app.controller.start();

        assertEquals("Irminsul couldn't start: its data folder can't be opened",
                app.vm.getState().errorMessage());
        assertEquals(0, app.repo.listCalls);
    }

    @Test
    void instanceInAnotherProcessIsRefused() throws Exception {
        startHolderProcess();

        App app = new App();
        app.controller.start();

        assertEquals(ALREADY_RUNNING, app.vm.getState().errorMessage());
        assertEquals(0, app.repo.listCalls);
    }

    @Test
    void startupSucceedsAfterOtherProcessCrashes() throws Exception {
        startHolderProcess();
        holder.destroyForcibly().waitFor();

        App app = new App();
        app.controller.start();

        assertNull(app.vm.getState().errorMessage(), "the OS must drop a crashed process's lock");
        assertEquals(1, app.repo.listCalls);
        app.controller.shutdown();
    }

    @Test
    void startupSucceedsAfterOtherProcessExitsCleanly() throws Exception {
        startHolderProcess();
        holder.getOutputStream().close();
        assertEquals(0, holder.waitFor());

        App app = new App();
        app.controller.start();

        assertNull(app.vm.getState().errorMessage());
        app.controller.shutdown();
    }

    private void startHolderProcess() throws Exception {
        String classpath = codeSource(LockHolderMain.class) + java.io.File.pathSeparator
                + codeSource(FileStorageSession.class);
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        holder = new ProcessBuilder(java, "-cp", classpath, LockHolderMain.class.getName(), lockFile.toString())
                .redirectErrorStream(true)
                .start();
        String line = new BufferedReader(new InputStreamReader(holder.getInputStream())).readLine();
        assertEquals("LOCKED", line, "helper process must acquire the lock first");
        assertFalse(line == null);
    }

    private static String codeSource(Class<?> c) throws Exception {
        return Path.of(c.getProtectionDomain().getCodeSource().getLocation().toURI()).toString();
    }

    private static final class FakeRepo implements TopicRepository {
        /** The topics listTopics returns. */
        private List<TopicSummary> topics = List.of();
        /** How many times listTopics was called. */
        private int listCalls;

        @Override
        public List<TopicSummary> listTopics() {
            listCalls++;
            return topics;
        }

        @Override
        public Topic loadTopic(String topicId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Topic getCurrentTopic() {
            throw new UnsupportedOperationException();
        }

        @Override
        public void save(Topic topic) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void deleteNodes(Set<String> nodeIds) {
            throw new UnsupportedOperationException();
        }
    }
}
