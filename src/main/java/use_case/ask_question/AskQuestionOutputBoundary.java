package use_case.ask_question;

import use_case.share.LLMOutputBoundary;

public interface AskQuestionOutputBoundary extends LLMOutputBoundary {
    void prepareSuccessView(AskQuestionOutputData outputData);

    void prepareFailView(String message);
}
