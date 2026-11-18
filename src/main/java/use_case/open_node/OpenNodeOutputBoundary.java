package use_case.open_node;

public interface OpenNodeOutputBoundary {
    void prepareSuccessView(OpenNodeOutputData outputData);

    void prepareFailView(String message);
}
