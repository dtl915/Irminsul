package interface_adapter.graph;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

public class TopicViewModel {

    public static final String STATE_PROPERTY = "state";

    private final PropertyChangeSupport support = new PropertyChangeSupport(this);
    private TopicViewState state = TopicViewState.empty();

    public TopicViewState getState() {
        return state;
    }

    /** Replaces the whole state. Call firePropertyChanged() afterwards. */
    public void setState(TopicViewState newState) {
        this.state = newState;
    }

    /** Notifies the view that the state changed. */
    public void firePropertyChanged() {
        support.firePropertyChange(STATE_PROPERTY, null, state);
    }

    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }
}