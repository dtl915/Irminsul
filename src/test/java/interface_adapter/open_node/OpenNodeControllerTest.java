package interface_adapter.open_node;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import use_case.open_node.OpenNodeInputData;

/** Tests for {@link OpenNodeController}. */
class OpenNodeControllerTest {

    /** The controller wraps the node id in input data and passes it to the interactor. */
    @Test
    void executePassesNodeIdToInteractor() {
        List<OpenNodeInputData> received = new ArrayList<>();
        OpenNodeController controller = new OpenNodeController(received::add);

        controller.execute("n1");

        assertEquals(List.of(new OpenNodeInputData("n1")), received);
    }
}
