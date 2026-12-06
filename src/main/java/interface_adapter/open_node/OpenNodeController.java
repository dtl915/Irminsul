package interface_adapter.open_node;

import use_case.open_node.OpenNodeInputBoundary;
import use_case.open_node.OpenNodeInputData;

/** Controller of use case UC-3: opens an expanded node. */
public class OpenNodeController {
    /** The use case this controller runs. */
    private final OpenNodeInputBoundary interactor;

    /**
     * Creates the controller.
     *
     * @param interactor the input boundary of UC-3 to call
     */
    public OpenNodeController(OpenNodeInputBoundary interactor) {
        this.interactor = interactor;
    }

    /**
     * Opens a node.
     *
     * @param nodeId the id of the node to open
     */
    public void execute(String nodeId) {
        interactor.execute(new OpenNodeInputData(nodeId));
    }
}
