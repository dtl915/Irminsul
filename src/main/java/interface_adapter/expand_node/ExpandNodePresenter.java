package interface_adapter.expand_node;

import use_case.expand_node.ExpandNodeOutputBoundary;
import use_case.expand_node.ExpandNodeOutputData;

public class ExpandNodePresenter implements ExpandNodeOutputBoundary {

    @Override
    public void prepareSuccessView(ExpandNodeOutputData outputData) {
    }

    @Override
    public void prepareFailView(String message) {
    }

    @Override
    public void prepareMissingSettingsView() {
    }
}
