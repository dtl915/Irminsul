package interface_adapter.open_node;

import use_case.open_node.OpenNodeOutputBoundary;
import use_case.open_node.OpenNodeOutputData;

public class OpenNodePresenter implements OpenNodeOutputBoundary {

    @Override
    public void prepareSuccessView(OpenNodeOutputData outputData) {
    }

    @Override
    public void prepareFailView(String message) {
    }
}
