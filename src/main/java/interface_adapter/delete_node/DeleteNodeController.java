package interface_adapter.delete_node;

import use_case.delete_node.DeleteNodeInputBoundary;
import use_case.delete_node.DeleteNodeInputData;

public class DeleteNodeController {
    private final DeleteNodeInputBoundary interactor;

    public DeleteNodeController (DeleteNodeInputBoundary interactor) {
        this.interactor = interactor;
    }

    public void execute(String nodeId, Boolean confirmed) {
        interactor.execute(new DeleteNodeInputData(nodeId, confirmed));
    }
}
