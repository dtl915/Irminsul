package use_case.open_conversation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import entity.Conversation;
import entity.Message;
import use_case.exceptions.RepositoryException;
import use_case.gateway.ConversationRepository;
import use_case.share.ConversationDto;
import use_case.share.MessageDto;

class OpenConversationInteractorTest {

    /** The time of the first message. */
    private static final Instant T1 = Instant.parse("2026-01-01T00:00:00Z");
    /** The time of the second message. */
    private static final Instant T2 = Instant.parse("2026-01-01T00:01:00Z");

    /** The topic repository the use case uses. */
    private FakeRepo repo;
    /** Records what the interactor reported. */
    private FakePresenter presenter;
    /** The interactor under test. */
    private OpenConversationInteractor interactor;

    @BeforeEach
    void setUp() {
        repo = new FakeRepo();
        presenter = new FakePresenter();
        interactor = new OpenConversationInteractor(repo, presenter);
    }

    @Test
    void presentsMessagesInOrderAsDtos() {
        Conversation c = new Conversation("n1");
        c.addMessage(Message.Role.USER, "What is a group?", T1);
        c.addMessage(Message.Role.ASSISTANT, "A set with an operation.", T2);
        repo.conversation = c;

        interactor.execute(new OpenConversationInputData("n1"));

        ConversationDto expected = new ConversationDto("n1", List.of(
                new MessageDto("USER", "What is a group?", T1),
                new MessageDto("ASSISTANT", "A set with an operation.", T2)));
        assertEquals(new OpenConversationOutputData(expected), presenter.success);
        assertEquals(List.of("success"), presenter.calls);
    }

    @Test
    void presentsEmptyConversationWhenNoMessages() {
        repo.conversation = new Conversation("n1");

        interactor.execute(new OpenConversationInputData("n1"));

        assertEquals(new ConversationDto("n1", List.of()), presenter.success.conversation());
    }

    @Test
    void loadsTheRequestedNode() {
        repo.conversation = new Conversation("n7");

        interactor.execute(new OpenConversationInputData("n7"));

        assertEquals("n7", repo.requestedNodeId);
    }

    @Test
    void failsWhenRepositoryThrows() {
        repo.failure = new RepositoryException("db down");

        interactor.execute(new OpenConversationInputData("n1"));

        assertEquals("Couldn't load the conversation", presenter.failMessage);
        assertNull(presenter.success);
        assertEquals(List.of("fail"), presenter.calls);
    }

    private static final class FakeRepo implements ConversationRepository {
        /** The conversation the repository returns. */
        private Conversation conversation;
        /** Thrown by the fake, if set. */
        private RepositoryException failure;
        /** The id of the node asked for. */
        private String requestedNodeId;

        @Override
        public Conversation loadConversation(String nodeId) {
            requestedNodeId = nodeId;
            if (failure != null) {
                throw failure;
            }
            return conversation;
        }

        @Override
        public void appendMessage(String nodeId, Message message) {
            throw new UnsupportedOperationException();
        }
    }

    private static final class FakePresenter implements OpenConversationOutputBoundary {
        /** The calls made to the fakes, in order. */
        private final List<String> calls = new ArrayList<>();
        /** The success output reported, or null. */
        private OpenConversationOutputData success;
        /** The failure message reported, or null. */
        private String failMessage;

        @Override
        public void prepareSuccessView(OpenConversationOutputData outputData) {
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
