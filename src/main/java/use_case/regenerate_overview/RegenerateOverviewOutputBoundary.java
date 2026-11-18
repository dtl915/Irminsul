package use_case.regenerate_overview;

import use_case.share.LLMOutputBoundary;

public interface RegenerateOverviewOutputBoundary extends LLMOutputBoundary {
    void prepareSuccessView(RegenerateOverviewOutputData outputData);

    void prepareFailView(String message);
}
