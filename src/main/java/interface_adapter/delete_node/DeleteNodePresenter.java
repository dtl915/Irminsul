package interface_adapter.delete_node;

import java.util.List;

import use_case.delete_node.DeleteConfirmationData;
import use_case.delete_node.DeleteNodeOutputBoundary;
import use_case.delete_node.DeleteNodeOutputData;

public class DeleteNodePresenter implements DeleteNodeOutputBoundary {

    @Override
    public void prepareSuccessView(DeleteNodeOutputData outputData) {
    }

    @Override
    public void prepareFailView(String message) {
    }

    @Override
    public void prepareConfirmationView(String targetNodeId, List<DeleteConfirmationData> titlesToRemove) {
    }
}
