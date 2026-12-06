package interface_adapter.add_child_node;   // match controller's package

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import use_case.add_child_node.AddChildNodeInputBoundary;
import use_case.add_child_node.AddChildNodeInputData;

import java.util.ArrayList;
import java.util.List;


class AddChildNodeControllerTest {

    /** Records what the controller passed on. */
    private RecordingInteractor interactor;
    /** The controller under test. */
    private AddChildNodeController controller;

    @BeforeEach
    void setUp() {
        interactor = new RecordingInteractor();
        controller = new AddChildNodeController(interactor);
    }

    @Test
    void passesParentIdAndTitleToTheInteractor() {
        controller.execute("r", "Tail recursion");

        assertEquals(List.of(new AddChildNodeInputData("r", "Tail recursion")), interactor.received);
    }

    @Test
    void passesBlankTitleUnchanged() {
        controller.execute("r", "   ");

        assertEquals("   ", interactor.received.get(0).childTitle());   // the interactor rejects it
    }

    @Test
    void passesNullTitleUnchanged() {
        controller.execute("r", null);

        assertNull(interactor.received.get(0).childTitle());
    }

    // Records every request the controller sends to the use case.
    private static final class RecordingInteractor implements AddChildNodeInputBoundary {
        /** What the controller passed to the interactor. */
        private final List<AddChildNodeInputData> received = new ArrayList<>();

        @Override
        public void execute(AddChildNodeInputData inputData) {
            received.add(inputData);
        }
    }
}
