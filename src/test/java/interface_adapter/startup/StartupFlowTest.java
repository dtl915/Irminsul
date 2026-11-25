package interface_adapter.startup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import entity.Topic;
import interface_adapter.view_model.startup.StartupViewModel;
import use_case.exceptions.RepositoryException;
import use_case.gateway.StorageSession;
import use_case.gateway.TopicRepository;
import use_case.gateway.TopicSummary;
import use_case.startup.StartupInteractor;

/** Controller -> interactor -> presenter -> view model, with in-memory gateways (no file storage). */
class StartupFlowTest {

    private final Session session = new Session();
    private final Repo repo = new Repo();
    private StartupViewModel vm;
    private StartupController controller;

    @BeforeEach
    void setUp() {
        vm = new StartupViewModel();
        controller = new StartupController(new StartupInteractor(session, new StartupPresenter(vm), repo));
    }

    @Test
    void startShowsSavedTopics() {
        TopicSummary t = new TopicSummary("1", "Algebra", Instant.EPOCH);
        repo.topics = List.of(t);

        controller.start();

        assertEquals(List.of(t), vm.getState().topics());
        assertNull(vm.getState().errorMessage());
    }

    @Test
    void startWhenAnotherInstanceRunningShowsError() {
        session.acquired = false;

        controller.start();

        assertEquals("Irminsul is already running", vm.getState().errorMessage());
    }

    @Test
    void startWhenRepositoryFailsShowsError() {
        repo.fail = true;

        controller.start();

        assertEquals("Irminsul couldn't read your saved topics", vm.getState().errorMessage());
    }

    @Test
    void shutdownReleasesLockAfterStart() {
        controller.start();
        controller.shutdown();

        assertEquals(1, session.releases);
    }

    private static final class Session implements StorageSession {
        private boolean acquired = true;
        private int releases;

        @Override
        public boolean acquireInstanceLock() {
            return acquired;
        }

        @Override
        public void releaseInstanceLock() {
            releases++;
        }
    }

    private static final class Repo implements TopicRepository {
        private List<TopicSummary> topics = List.of();
        private boolean fail;

        @Override
        public List<TopicSummary> listTopics() {
            if (fail) {
                throw new RepositoryException("x");
            }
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
