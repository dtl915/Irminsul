package use_case.ask_question;

/**
 * Input of use case UC-10, "Ask a Follow-up Question": what is needed when it asks a follow-up question.
 *
 * @param nodeId the id of the node the question is about
 * @param questionText the user's question
 */
public record AskQuestionInputData(String nodeId, String questionText) {

}
