package interface_adapter.rename_node;

import use_case.rename_node.RenameNodeInputBoundary;
import use_case.rename_node.RenameNodeInputData;

public class RenameNodeController {
    /** The use case this controller runs. */
    private final RenameNodeInputBoundary interactor;

    /**
     * Creates the controller.
     *
     * @param interactor the use case to run
     */
    public RenameNodeController(RenameNodeInputBoundary interactor) {
        this.interactor = interactor;
    }

    /**
     * Asks to rename a concept.
     *
     * @param nodeId   the id of the concept
     * @param newTitle the new title
     */
    public void execute(String nodeId, String newTitle) {
        interactor.execute(new RenameNodeInputData(nodeId, newTitle));
    }
}
