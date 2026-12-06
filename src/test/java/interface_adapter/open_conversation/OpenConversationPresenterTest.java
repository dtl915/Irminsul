package interface_adapter.open_conversation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import interface_adapter.view_model.conversation.ConversationViewModel;
import use_case.open_conversation.OpenConversationOutputData;
import use_case.share.ConversationDto;
import use_case.share.MessageDto;

class OpenConversationPresenterTest {

    /** The conversation panel's view model. */
    private ConversationViewModel vm;
    /** The presenter under test. */
    private OpenConversationPresenter presenter;
    /** How many change events the view model fired. */
    private int events;

    @BeforeEach
    void setUp() {
        vm = new ConversationViewModel();
        events = 0;
        vm.addPropertyChangeListener(e -> events++);
        presenter = new OpenConversationPresenter(vm);
    }

    @Test
    void successShowsConversationAndClearsError() {
        presenter.prepareFailView("old");
        ConversationDto dto = new ConversationDto("n1", List.of(new MessageDto("USER", "hi", Instant.EPOCH)));

        presenter.prepareSuccessView(new OpenConversationOutputData(dto));

        assertEquals(dto, vm.getState().conversation());
        assertNull(vm.getState().errorMessage());
        assertEquals(2, events);
    }

    @Test
    void failShowsErrorAndDiscardsPreviousConversation() {
        presenter.prepareSuccessView(new OpenConversationOutputData(new ConversationDto("n1", List.of())));

        presenter.prepareFailView("Couldn't load the conversation");

        assertNull(vm.getState().conversation());
        assertEquals("Couldn't load the conversation", vm.getState().errorMessage());
    }
}
