package use_case.rename_node;

public interface RenameNodeOutputBoundary {
    void prepareSuccessView(RenameNodeOutputData outputData);

    void prepareFailView(String message);
}
