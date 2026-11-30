package interface_adapter.rename_node;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

import java.util.*;
import use_case.rename_node.RenameNodeInputBoundary;
import use_case.rename_node.RenameNodeInputData;

class RenameNodeControllerTest {

    private RecordingInteractor interactor;
    private RenameNodeController controller;

    @BeforeEach
    void setUp() {
        interactor = new RecordingInteractor();
        controller = new RenameNodeController(interactor);
    }

    @Test
    void passesNodeIdAndTitleToTheInteractor() {
        controller.execute("c", "Stopping condition");

        assertEquals(List.of(new RenameNodeInputData("c", "Stopping condition")), interactor.received);
    }

    @Test
    void passesBlankTitleUnchanged() {
        controller.execute("c", "   ");

        assertEquals("   ", interactor.received.get(0).newTitle());   // the interactor rejects it, not the controller
    }

    @Test
    void passesNullTitleUnchanged() {
        controller.execute("c", null);

        assertNull(interactor.received.get(0).newTitle());
    }

    /** Records every request the controller sends to the use case. */
    private static final class RecordingInteractor implements RenameNodeInputBoundary {
        final List<RenameNodeInputData> received = new ArrayList<>();

        @Override
        public void execute(RenameNodeInputData inputData) {
            received.add(inputData);
        }
    }
}