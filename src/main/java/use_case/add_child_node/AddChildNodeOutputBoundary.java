package use_case.add_child_node;

/**
 * Output boundary of use case UC-6, "Manually Add a Child Concept", implemented
 * by the presenter.
 * The use case adds a new child node under an existing node of the current
 * topic.
 */
public interface AddChildNodeOutputBoundary {

    /**
     * Presents the result when the new child node was added.
     *
     * @param outputData the new child node and the edge connecting it to its parent
     */
    void prepareSuccessView(AddChildNodeOutputData outputData);

    /**
     * Presents a failure.
     *
     * @param message a user-readable description of what went wrong
     */
    void prepareFailView(String message);
}
