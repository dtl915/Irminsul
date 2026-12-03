package interface_adapter.expand_node;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import use_case.expand_node.ExpandNodeInputData;

/** Tests for {@link ExpandNodeController}. */
class ExpandNodeControllerTest {

    /** The controller wraps the node id in input data and passes it to the interactor. */
    @Test
    void executePassesNodeIdToInteractor() {
        List<ExpandNodeInputData> received = new ArrayList<>();
        ExpandNodeController controller = new ExpandNodeController(received::add);

        controller.execute("node-1");

        ExpandNodeInputData expected = new ExpandNodeInputData("node-1");
        assertEquals(List.of(expected), received);
    }
}
