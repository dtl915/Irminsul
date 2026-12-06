package interface_adapter.startup;

import interface_adapter.view_model.startup.StartupViewModel;
import use_case.startup.StartupOutputBoundary;
import use_case.startup.StartupOutputData;

public final class StartupPresenter implements StartupOutputBoundary {

    /** The startup screen's view model. */
    private final StartupViewModel vm;

    /**
     * Creates the presenter.
     *
     * @param vm the startup's view model
     */
    public StartupPresenter(StartupViewModel vm) {
        this.vm = vm;
    }

    @Override
    public void prepareSuccessView(StartupOutputData outputData) {
        vm.setState(vm.getState().withTopics(outputData.summaries()));
    }

    @Override
    public void prepareFailView(String message) {
        vm.setState(vm.getState().withError(message));
    }

    @Override
    public void prepareInstanceExistView() {
        vm.setState(vm.getState().withError("Irminsul is already running"));
    }
}
