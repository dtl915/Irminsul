package interface_adapter.add_child_node;

import use_case.add_child_node.AddChildNodeInputBoundary;
import use_case.add_child_node.AddChildNodeInputData;

public class AddChildNodeController {
    private final AddChildNodeInputBoundary interactor;

    public AddChildNodeController(AddChildNodeInputBoundary interactor) {
        this.interactor = interactor;
    }

    public void execute(String parentId, String childTitle) {
        interactor.execute(new AddChildNodeInputData(parentId, childTitle));
    }
}
