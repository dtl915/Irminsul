package interface_adapter.add_child_node;   // match controller's package

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;

import use_case.add_child_node.AddChildNodeInputBoundary;
import use_case.add_child_node.AddChildNodeInputData;

import java.util.*;


class AddChildNodeControllerTest {

    private RecordingInteractor interactor;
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
        final List<AddChildNodeInputData> received = new ArrayList<>();

        @Override
        public void execute(AddChildNodeInputData inputData) {
            received.add(inputData);
        }
    }
}