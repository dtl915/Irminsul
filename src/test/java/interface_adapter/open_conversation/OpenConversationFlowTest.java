package interface_adapter.open_conversation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import entity.Conversation;
import entity.Message;
import interface_adapter.view_model.conversation.ConversationViewModel;
import use_case.exceptions.RepositoryException;
import use_case.gateway.ConversationRepository;
import use_case.open_conversation.OpenConversationInteractor;
import use_case.share.MessageDto;

/** Controller -> interactor -> presenter -> view model, with an in-memory repository. */
class OpenConversationFlowTest {

    /** The conversation repository the use case reads. */
    private Repo repo;
    /** The conversation panel's view model. */
    private ConversationViewModel vm;
    /** Starts the use case, as the view would. */
    private OpenConversationController controller;

    @BeforeEach
    void setUp() {
        repo = new Repo();
        vm = new ConversationViewModel();
        controller = new OpenConversationController(
                new OpenConversationInteractor(repo, new OpenConversationPresenter(vm)));
    }

    @Test
    void opensSavedConversation() {
        Conversation c = new Conversation("n1");
        c.addMessage(Message.Role.USER, "hi", Instant.EPOCH);
        repo.conversation = c;

        controller.execute("n1");

        assertEquals(List.of(new MessageDto("USER", "hi", Instant.EPOCH)), vm.getState().conversation().messages());
        assertNull(vm.getState().errorMessage());
    }

    @Test
    void opensEmptyConversation() {
        repo.conversation = new Conversation("n1");

        controller.execute("n1");

        assertEquals(true, vm.getState().isEmpty());
        assertNull(vm.getState().errorMessage());
    }

    @Test
    void repositoryFailureShowsError() {
        repo.fail = true;

        controller.execute("n1");

        assertEquals("Couldn't load the conversation", vm.getState().errorMessage());
        assertNull(vm.getState().conversation());
    }

    private static final class Repo implements ConversationRepository {
        /** The conversation the repository returns. */
        private Conversation conversation;
        /** Whether the repository fails. */
        private boolean fail;

        @Override
        public Conversation loadConversation(String nodeId) {
            if (fail) {
                throw new RepositoryException("x");
            }
            return conversation;
        }

        @Override
        public void appendMessage(String nodeId, Message message) {
            throw new UnsupportedOperationException();
        }
    }
}
