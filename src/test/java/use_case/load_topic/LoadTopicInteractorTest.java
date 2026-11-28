package use_case.load_topic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import entity.ConceptNode;
import entity.Topic;
import use_case.exceptions.RepositoryException;
import use_case.gateway.TopicRepository;
import use_case.gateway.TopicSummary;
import use_case.share.TopicDto;

class LoadTopicInteractorTest {

    private FakeRepo repo;
    private FakePresenter presenter;
    private LoadTopicInteractor interactor;

    @BeforeEach
    void setUp() {
        repo = new FakeRepo();
        presenter = new FakePresenter();
        interactor = new LoadTopicInteractor(presenter, repo);
    }

    @Test
    void presentsLoadedTopicAsDto() {
        Topic topic = new Topic("Algebra", new ConceptNode("Group"));
        repo.topic = topic;

        interactor.execute(new LoadTopicInputData(topic.getId()));

        assertEquals(new LoadTopicOutputData(TopicDto.from(topic)), presenter.success);
        assertEquals(List.of("success"), presenter.calls);
        assertNull(presenter.failMessage);
    }

    @Test
    void loadsTheRequestedTopic() {
        repo.topic = new Topic("Algebra", new ConceptNode("Group"));

        interactor.execute(new LoadTopicInputData("t7"));

        assertEquals("t7", repo.requestedId);
    }

    @Test
    void failsWhenRepositoryThrows() {
        repo.failure = new RepositoryException("gone");

        interactor.execute(new LoadTopicInputData("t1"));

        assertEquals("This topic couldn't be opened", presenter.failMessage);
        assertNull(presenter.success);
        assertEquals(List.of("fail"), presenter.calls);
    }

    private static final class FakeRepo implements TopicRepository {
        private Topic topic;
        private RepositoryException failure;
        private String requestedId;

        @Override
        public Topic loadTopic(String topicId) {
            requestedId = topicId;
            if (failure != null) {
                throw failure;
            }
            return topic;
        }

        @Override
        public List<TopicSummary> listTopics() {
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

    private static final class FakePresenter implements LoadTopicOutputBoundary {
        private final List<String> calls = new ArrayList<>();
        private LoadTopicOutputData success;
        private String failMessage;

        @Override
        public void prepareSuccessView(LoadTopicOutputData outputData) {
            calls.add("success");
            success = outputData;
        }

        @Override
        public void prepareFailView(String message) {
            calls.add("fail");
            failMessage = message;
        }
    }
}
