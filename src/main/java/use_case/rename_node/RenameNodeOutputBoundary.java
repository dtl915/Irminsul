package use_case.rename_node;

/**
 * Output boundary of use case UC-5, "Rename a Concept Node", implemented by the presenter.
 * The use case renames a node of the current topic.
 */
public interface RenameNodeOutputBoundary {

    /**
     * Presents the result when the node was renamed.
     *
     * @param outputData the id of the renamed node and its new title
     */
    void prepareSuccessView(RenameNodeOutputData outputData);

    /**
     * Presents a failure.
     *
     * @param message a user-readable description of what went wrong
     */
    void prepareFailView(String message);
}
