package interface_adapter.node_detail;

import interface_adapter.ViewModel;

public class NodeDetailViewModel extends ViewModel<NodeDetailViewState> {

    public NodeDetailViewModel() {
        super("node_detail", NodeDetailViewState.empty());
    }

}
