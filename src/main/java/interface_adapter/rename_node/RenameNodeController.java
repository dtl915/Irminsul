package interface_adapter.rename_node;

import use_case.rename_node.RenameNodeInputBoundary;
import use_case.rename_node.RenameNodeInputData;

public class RenameNodeController {
    private final RenameNodeInputBoundary interactor;

    public RenameNodeController(RenameNodeInputBoundary interactor) {
        this.interactor = interactor;
    }

    public void execute(String nodeId, String newTitle) {
        interactor.execute(new RenameNodeInputData(nodeId, newTitle));
    }
}
