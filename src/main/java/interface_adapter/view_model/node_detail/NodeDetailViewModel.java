package interface_adapter.view_model.node_detail;

import interface_adapter.view_model.ViewModel;

/** The node detail panel's view model. */
public class NodeDetailViewModel extends ViewModel<NodeDetailViewState> {

    /** Creates the view model with an empty state. */
    public NodeDetailViewModel() {
        super("node_detail", NodeDetailViewState.empty());
    }

}
