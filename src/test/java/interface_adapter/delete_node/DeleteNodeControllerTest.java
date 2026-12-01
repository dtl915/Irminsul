package interface_adapter.delete_node;   // match your controller's package

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.delete_node.DeleteNodeInputBoundary;
import use_case.delete_node.DeleteNodeInputData;

class DeleteNodeControllerTest {

    private RecordingInteractor interactor;
    private DeleteNodeController controller;

    @BeforeEach
    void setUp() {
        interactor = new RecordingInteractor();
        controller = new DeleteNodeController(interactor);
    }

    @Test
    void passesARequestUnconfirmed() {
        controller.execute("c", false);

        assertEquals(List.of(new DeleteNodeInputData("c", false)), interactor.received);
    }

    @Test
    void passesAConfirmationConfirmed() {
        controller.execute("c", true);

        assertEquals(List.of(new DeleteNodeInputData("c", true)), interactor.received);
    }

    @Test
    void requestThenConfirmSendsTwoCallsInOrder() {
        controller.execute("c", false);
        controller.execute("c", true);

        assertEquals(List.of(new DeleteNodeInputData("c", false),
                             new DeleteNodeInputData("c", true)), interactor.received);
    }

    @Test
    void passesNullNodeIdUnchanged() {
        controller.execute(null, false);

        assertNull(interactor.received.get(0).nodeId());   // the interactor reports it, not the controller
    }

    private static final class RecordingInteractor implements DeleteNodeInputBoundary {
        final List<DeleteNodeInputData> received = new ArrayList<>();

        @Override
        public void execute(DeleteNodeInputData inputData) {
            received.add(inputData);
        }
    }
}