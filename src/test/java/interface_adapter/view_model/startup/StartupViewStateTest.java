package interface_adapter.view_model.startup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import use_case.gateway.TopicSummary;

class StartupViewStateTest {

    /** A saved topic. */
    private static final TopicSummary T = new TopicSummary("1", "A", Instant.EPOCH);

    @Test
    void emptyHasNoTopicsOrError() {
        StartupViewState s = StartupViewState.empty();
        assertEquals(List.of(), s.topics());
        assertNull(s.errorMessage());
    }

    @Test
    void withTopicsClearsErrorAndCopiesList() {
        List<TopicSummary> source = new ArrayList<>(List.of(T));
        StartupViewState s = StartupViewState.empty().withError("x").withTopics(source);

        source.clear();

        assertEquals(List.of(T), s.topics());
        assertNull(s.errorMessage());
        assertThrows(UnsupportedOperationException.class, () -> s.topics().add(T));
    }

    @Test
    void withErrorKeepsTopics() {
        StartupViewState s = StartupViewState.empty().withTopics(List.of(T)).withError("bad");
        assertEquals(List.of(T), s.topics());
        assertEquals("bad", s.errorMessage());
    }

    @Test
    void withNonFatalErrorMessageKeepsTopicsAndStartupError() {
        StartupViewState withError = StartupViewState.empty().withTopics(List.of(T)).withError("fatal");
        StartupViewState s = withError.withNonFatalErrorMessage("soft");
        assertEquals(List.of(T), s.topics());
        assertEquals("fatal", s.errorMessage());
        assertEquals("soft", s.nonFatalErrorMessage());
    }

    @Test
    void withErrorKeepsNonFatalErrorMessage() {
        StartupViewState s = StartupViewState.empty().withNonFatalErrorMessage("soft").withError("fatal");
        assertEquals("soft", s.nonFatalErrorMessage());
    }

    @Test
    void withTopicsClearsNonFatalErrorMessage() {
        StartupViewState s = StartupViewState.empty().withNonFatalErrorMessage("soft").withTopics(List.of(T));
        assertNull(s.nonFatalErrorMessage());
    }

    @Test
    void viewModelStartsEmptyWithViewName() {
        StartupViewModel vm = new StartupViewModel();
        assertEquals("startup", vm.getViewName());
        assertEquals(StartupViewState.empty(), vm.getState());
    }
}
