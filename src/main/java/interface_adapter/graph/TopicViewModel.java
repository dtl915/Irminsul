package interface_adapter.graph;

import interface_adapter.ViewModel;

/** The graph screen's view model. */
public class TopicViewModel extends ViewModel<TopicViewState> {

    public TopicViewModel() {
        super("topic view", TopicViewState.empty());
    }
}