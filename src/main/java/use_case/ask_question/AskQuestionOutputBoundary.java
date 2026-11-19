package use_case.ask_question;

import use_case.share.LLMOutputBoundary;

/**
 * Output boundary of use case UC-10, "Ask a Follow-up Question", implemented by the presenter.
 * The use case asks the LLM a follow-up question about a node and appends the exchange to its conversation.
 */
public interface AskQuestionOutputBoundary extends LLMOutputBoundary {

    /**
     * Presents the result when the answer was received and saved.
     *
     * @param outputData the id of the node, the user's question and the answer to it
     */
    void prepareSuccessView(AskQuestionOutputData outputData);

    /**
     * Presents a failure.
     *
     * @param message a user-readable description of what went wrong
     */
    void prepareFailView(String message);
}
