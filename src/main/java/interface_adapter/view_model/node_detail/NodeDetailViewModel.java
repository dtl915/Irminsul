package interface_adapter.view_model.node_detail;

import interface_adapter.view_model.ViewModel;

public class NodeDetailViewModel extends ViewModel<NodeDetailViewState> {

    public NodeDetailViewModel() {
        super("node_detail", NodeDetailViewState.empty());
    }

}
