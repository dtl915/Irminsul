package interface_adapter.view_model;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/**
 * A view model holding one immutable state, which notifies its view of changes.
 *
 * @param <T> the type of the state
 */
public class ViewModel<T> {
    /** Name of the property-change event fired when the state changes. */
    public static final String STATE_PROPERTY = "state";

    /** The name of the view this model belongs to. */
    private final String viewName;
    /** Tells the listeners when the state changes. */
    private final PropertyChangeSupport support = new PropertyChangeSupport(this);
    /** Volatile: presenters set it on the use-case thread, views read it on the JavaFX thread. */
    private volatile T state;

    /**
     * Creates a view model.
     *
     * @param viewName     the name identifying the view this model belongs to
     * @param initialState the starting state of this view model
     */
    public ViewModel(String viewName, T initialState) {
        this.viewName = viewName;
        this.state = initialState;
    }

    /**
     * Returns the name of the view this model belongs to.
     *
     * @return the view name
     */
    public String getViewName() {
        return viewName;
    }

    /**
     * Returns the current state.
     *
     * @return the current state
     */
    public T getState() {
        return state;
    }

    /**
     * Replaces the state and notifies the listeners.
     *
     * @param state the new state
     */
    public void setState(T state) {
        this.state = state;
        firePropertyChanged();
    }

    /** Notifies the listeners that the state changed. */
    public void firePropertyChanged() {
        support.firePropertyChange(STATE_PROPERTY, null, state);
    }

    /**
     * Registers a listener to be told when the state changes.
     *
     * @param listener the listener to add
     */
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }
}
