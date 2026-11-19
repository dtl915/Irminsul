package interface_adapter.regenerate_overview;

import use_case.regenerate_overview.RegenerateOverviewOutputBoundary;
import use_case.regenerate_overview.RegenerateOverviewOutputData;

public class RegenerateOverviewPresenter implements RegenerateOverviewOutputBoundary {

    @Override
    public void prepareSuccessView(RegenerateOverviewOutputData outputData) {
    }

    @Override
    public void prepareFailView(String message) {
    }

    @Override
    public void prepareMissingSettingsView() {
    }
}
