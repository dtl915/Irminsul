package use_case.ask_question;

import use_case.share.MessageDto;

/**
 * Output of use case UC-10, "Ask a Follow-up Question": the result of the
 * answered question.
 *
 * @param nodeId   the id of the node asked about
 * @param question the user's question
 * @param answer   the answer from the LLM
 */
public record AskQuestionOutputData(String nodeId, MessageDto question, MessageDto answer) {

}
