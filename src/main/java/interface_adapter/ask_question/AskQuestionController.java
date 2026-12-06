package interface_adapter.ask_question;

import use_case.ask_question.AskQuestionInputBoundary;
import use_case.ask_question.AskQuestionInputData;

/** Controller of use case UC-10: asks a follow-up question about a node. */
public class AskQuestionController {
    /** The use case this controller runs. */
    private final AskQuestionInputBoundary interactor;

    /**
     * Creates the controller.
     *
     * @param interactor the input boundary of UC-10 to call
     */
    public AskQuestionController(AskQuestionInputBoundary interactor) {
        this.interactor = interactor;
    }

    /**
     * Asks a follow-up question.
     *
     * @param nodeId       the id of the node the question is about
     * @param questionText the question the user typed
     */
    public void execute(String nodeId, String questionText) {
        interactor.execute(new AskQuestionInputData(nodeId, questionText));
    }
}
