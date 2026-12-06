package use_case.open_node;

/**
 * Output boundary of use case UC-3, "Open an Expanded Concept Node (View &amp; Mark Visited)", implemented by the
 * presenter.
 * The use case opens a node of the current topic to show its details.
 */
public interface OpenNodeOutputBoundary {

    /**
     * Presents the result when the node was opened.
     *
     * @param outputData the opened node, its prerequisite nodes and its child nodes
     */
    void prepareSuccessView(OpenNodeOutputData outputData);

    /**
     * Presents a failure.
     *
     * @param message a user-readable description of what went wrong
     */
    void prepareFailView(String message);
}
