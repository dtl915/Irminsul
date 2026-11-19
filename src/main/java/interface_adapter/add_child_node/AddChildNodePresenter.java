package interface_adapter.add_child_node;

import use_case.add_child_node.AddChildNodeOutputBoundary;
import use_case.add_child_node.AddChildNodeOutputData;

public class AddChildNodePresenter implements AddChildNodeOutputBoundary {

    @Override
    public void prepareSuccessView(AddChildNodeOutputData outputData) {
    }

    @Override
    public void prepareFailView(String message) {
    }
}
