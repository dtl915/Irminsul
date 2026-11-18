package use_case.add_child_node;

public interface AddChildNodeOutputBoundary {
    void prepareSuccessView(AddChildNodeOutputData outputData);

    void prepareFailView(String message);
}
