package interface_adapter.view_model.graph;

import interface_adapter.view_model.ViewModel;

/** The graph screen's view model. */
public class TopicViewModel extends ViewModel<TopicViewState> {

    public TopicViewModel() {
        super("topic view", TopicViewState.empty());
    }
}