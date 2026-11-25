package use_case.startup;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import entity.Topic;
import use_case.exceptions.RepositoryException;
import use_case.gateway.StorageSession;
import use_case.gateway.TopicRepository;
import use_case.gateway.TopicSummary;

class StartupInteractorTest {

    private FakeSession session;
    private FakeRepo repo;
    private FakePresenter presenter;
    private StartupInteractor interactor;

    @BeforeEach
    void setUp() {
        session = new FakeSession();
        repo = new FakeRepo();
        presenter = new FakePresenter();
        interactor = new StartupInteractor(session, presenter, repo);
    }

    @Test
    void executeListsTopicsOnSuccess() {
        List<TopicSummary> topics = List.of(new TopicSummary("1", "Algebra", Instant.EPOCH));
        repo.topics = topics;

        interactor.execute(new StartupInputData());

        assertEquals(new StartupOutputData(topics), presenter.success);
        assertEquals(List.of("success"), presenter.calls);
    }

    @Test
    void executeWithNoTopicsStillSucceeds() {
        interactor.execute(new StartupInputData());

        assertEquals(new StartupOutputData(List.of()), presenter.success);
    }

    @Test
    void executeReportsInstanceExistsWhenLockHeldElsewhere() {
        session.acquired = false;

        interactor.execute(new StartupInputData());

        assertEquals(List.of("instanceExists"), presenter.calls);
        assertEquals(0, repo.listCalls, "topics must not be read without the lock");
    }

    @Test
    void executeFailsWhenLockCannotBeOpened() {
        session.acquireFailure = new RepositoryException("no access");

        interactor.execute(new StartupInputData());

        assertEquals("Irminsul couldn't start: its data folder can't be opened", presenter.failMessage);
        assertEquals(List.of("fail"), presenter.calls);
        assertEquals(0, repo.listCalls);
    }

    @Test
    void executeFailsWhenTopicsCannotBeRead() {
        repo.failure = new RepositoryException("corrupt");

        interactor.execute(new StartupInputData());

        assertEquals("Irminsul couldn't read your saved topics", presenter.failMessage);
        assertNull(presenter.success);
        assertEquals(List.of("fail"), presenter.calls);
    }

    @Test
    void shutdownReleasesLock() {
        interactor.shutdown();
        assertEquals(1, session.releaseCalls);
    }

    @Test
    void shutdownSwallowsReleaseFailure() {
        session.releaseFailure = new RepositoryException("x");

        assertDoesNotThrow(interactor::shutdown);
        assertEquals(1, session.releaseCalls);
        assertEquals(List.of(), presenter.calls);
    }

    private static final class FakeSession implements StorageSession {
        private boolean acquired = true;
        private RepositoryException acquireFailure;
        private RepositoryException releaseFailure;
        private int releaseCalls;

        @Override
        public boolean acquireInstanceLock() {
            if (acquireFailure != null) {
                throw acquireFailure;
            }
            return acquired;
        }

        @Override
        public void releaseInstanceLock() {
            releaseCalls++;
            if (releaseFailure != null) {
                throw releaseFailure;
            }
        }
    }

    private static final class FakeRepo implements TopicRepository {
        private List<TopicSummary> topics = List.of();
        private RepositoryException failure;
        private int listCalls;

        @Override
        public List<TopicSummary> listTopics() {
            listCalls++;
            if (failure != null) {
                throw failure;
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

    private static final class FakePresenter implements StartupOutputBoundary {
        private final List<String> calls = new ArrayList<>();
        private StartupOutputData success;
        private String failMessage;

        @Override
        public void prepareSuccessView(StartupOutputData outputData) {
            calls.add("success");
            success = outputData;
        }

        @Override
        public void prepareFailView(String message) {
            calls.add("fail");
            failMessage = message;
        }

        @Override
        public void prepareInstanceExistView() {
            calls.add("instanceExists");
        }
    }
}
