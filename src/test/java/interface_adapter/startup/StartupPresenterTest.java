package interface_adapter.startup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import interface_adapter.view_model.startup.StartupViewModel;
import use_case.gateway.TopicSummary;
import use_case.startup.StartupOutputData;

class StartupPresenterTest {

    /** The startup screen's view model. */
    private StartupViewModel vm;
    /** The presenter under test. */
    private StartupPresenter presenter;
    /** How many change events the view model fired. */
    private int events;

    @BeforeEach
    void setUp() {
        vm = new StartupViewModel();
        events = 0;
        vm.addPropertyChangeListener(e -> events++);
        presenter = new StartupPresenter(vm);
    }

    @Test
    void successShowsTopicsAndNoError() {
        List<TopicSummary> topics = List.of(new TopicSummary("1", "A", Instant.EPOCH));

        presenter.prepareSuccessView(new StartupOutputData(topics));

        assertEquals(topics, vm.getState().topics());
        assertNull(vm.getState().errorMessage());
        assertEquals(1, events);
    }

    @Test
    void failShowsMessage() {
        presenter.prepareFailView("bad");

        assertEquals("bad", vm.getState().errorMessage());
        assertEquals(1, events);
    }

    @Test
    void instanceExistShowsAlreadyRunning() {
        presenter.prepareInstanceExistView();

        assertEquals("Irminsul is already running", vm.getState().errorMessage());
        assertEquals(new ArrayList<>(), vm.getState().topics());
    }

    @Test
    void failKeepsPreviouslyShownTopics() {
        List<TopicSummary> topics = List.of(new TopicSummary("1", "A", Instant.EPOCH));
        presenter.prepareSuccessView(new StartupOutputData(topics));

        presenter.prepareFailView("bad");

        assertEquals(topics, vm.getState().topics());
    }
}
