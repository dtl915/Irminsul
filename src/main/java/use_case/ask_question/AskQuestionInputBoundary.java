package use_case.ask_question;

/**
 * Input boundary of use case UC-10, "Ask a Follow-up Question", called by the
 * controller.
 * The use case asks the LLM a follow-up question about a node and appends the
 * Q&A to its conversation.
 */
public interface AskQuestionInputBoundary {

    /**
     * Runs the use case. The result is reported through the matching
     * output boundary, never returned.
     *
     * @param inputData the node and the user's question
     */
    void execute(AskQuestionInputData inputData);
}
