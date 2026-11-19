package interface_adapter.rename_node;

import use_case.rename_node.RenameNodeOutputBoundary;
import use_case.rename_node.RenameNodeOutputData;

public class RenameNodePresenter implements RenameNodeOutputBoundary {

    @Override
    public void prepareSuccessView(RenameNodeOutputData outputData) {
    }

    @Override
    public void prepareFailView(String message) {
    }
}
