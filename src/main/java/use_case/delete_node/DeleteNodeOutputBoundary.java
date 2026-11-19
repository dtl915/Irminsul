package use_case.delete_node;

import java.util.List;

public interface DeleteNodeOutputBoundary {
    void prepareSuccessView(DeleteNodeOutputData outputData);

    void prepareFailView(String message);

    void prepareConfirmationView(List<DeleteConfirmationData> titlesToRemove);
}
