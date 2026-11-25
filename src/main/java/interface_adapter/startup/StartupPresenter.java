package interface_adapter.startup;

import java.util.List;

import interface_adapter.view_model.startup.StartupViewModel;
import use_case.startup.StartupOutputBoundary;
import use_case.startup.StartupOutputData;

public class StartupPresenter implements StartupOutputBoundary {

    private final StartupViewModel vm;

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
