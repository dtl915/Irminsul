package interface_adapter.delete_node;

import use_case.delete_node.DeleteNodeInputBoundary;
import use_case.delete_node.DeleteNodeInputData;

public class DeleteNodeController {
    /** The use case this controller runs. */
    private final DeleteNodeInputBoundary interactor;

    /**
     * Creates the controller.
     *
     * @param interactor the use case to run
     */
    public DeleteNodeController(DeleteNodeInputBoundary interactor) {
        this.interactor = interactor;
    }

    /**
     * Asks to delete a concept. Without confirmation the use case only reports what
     * would be removed.
     *
     * @param nodeId    the id of the concept to delete
     * @param confirmed true once the user has agreed to the deletion
     */
    public void execute(String nodeId, Boolean confirmed) {
        interactor.execute(new DeleteNodeInputData(nodeId, confirmed));
    }
}
