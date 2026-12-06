package interface_adapter.add_child_node;

import use_case.add_child_node.AddChildNodeInputBoundary;
import use_case.add_child_node.AddChildNodeInputData;

public class AddChildNodeController {
    /** The use case this controller runs. */
    private final AddChildNodeInputBoundary interactor;

    /**
     * Creates the controller.
     *
     * @param interactor the use case to run
     */
    public AddChildNodeController(AddChildNodeInputBoundary interactor) {
        this.interactor = interactor;
    }

    /**
     * Asks to add a child under a concept.
     *
     * @param parentId   the id of the concept to add under
     * @param childTitle the new concept's title
     */
    public void execute(String parentId, String childTitle) {
        interactor.execute(new AddChildNodeInputData(parentId, childTitle));
    }
}
