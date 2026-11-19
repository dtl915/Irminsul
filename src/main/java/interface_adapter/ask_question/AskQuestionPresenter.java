package interface_adapter.ask_question;

import use_case.ask_question.AskQuestionOutputBoundary;
import use_case.ask_question.AskQuestionOutputData;

public class AskQuestionPresenter implements AskQuestionOutputBoundary {

    @Override
    public void prepareSuccessView(AskQuestionOutputData outputData) {
    }

    @Override
    public void prepareFailView(String message) {
    }

    @Override
    public void prepareMissingSettingsView() {
    }
}
