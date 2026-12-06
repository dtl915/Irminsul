package interface_adapter.expand_node;

import use_case.expand_node.ExpandNodeInputBoundary;
import use_case.expand_node.ExpandNodeInputData;

/** Controller of use case UC-2: expands an unexpanded node by one level. */
public class ExpandNodeController {
    /** The use case this controller runs. */
    private final ExpandNodeInputBoundary interactor;

    /**
     * Creates the controller.
     *
     * @param interactor the input boundary of UC-2 to call
     */
    public ExpandNodeController(ExpandNodeInputBoundary interactor) {
        this.interactor = interactor;
    }

    /**
     * Expands a node.
     *
     * @param nodeId the id of the node the user clicked
     */
    public void execute(String nodeId) {
        interactor.execute(new ExpandNodeInputData(nodeId));
    }
}
