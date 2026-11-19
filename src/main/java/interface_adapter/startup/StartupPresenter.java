package interface_adapter.startup;

import use_case.startup.StartupOutputBoundary;
import use_case.startup.StartupOutputData;

public class StartupPresenter implements StartupOutputBoundary {

    @Override
    public void prepareSuccessView(StartupOutputData outputData) {
    }

    @Override
    public void prepareFailView(String message) {
    }

    @Override
    public void prepareInstanceExistView() {
    }
}
