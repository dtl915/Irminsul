package interface_adapter.view_model.startup;

import java.util.List;

import use_case.gateway.TopicSummary;

/**
 * What the startup screen shows.
 *
 * <p>There are two kinds of error. A fatal error ({@code errorMessage}) means
 * the app can't run, such as another instance holding the lock; the app shows
 * it and exits. A non-fatal error ({@code nonFatalErrorMessage}) is one the app
 * survives, such as a topic that couldn't be created or opened; the app shows
 * it and stays usable.
 *
 * @param topics               id, name, updatedAt of each saved topic
 * @param errorMessage         the fatal startup error to show, or null if there is none
 * @param nonFatalErrorMessage the error the app survives, or null if there is none
 */
public record StartupViewState(List<TopicSummary> topics, String errorMessage, String nonFatalErrorMessage) {

    /**
     * Returns the state with no topics and no error.
     *
     * @return the empty state
     */
    public static StartupViewState empty() {

        return new StartupViewState(List.of(), null, null);
    }

    /**
     * Returns the state listing the given topics and no error.
     *
     * @param newTopics the topic summaries to show
     * @return the new state
     */
    public StartupViewState withTopics(List<TopicSummary> newTopics) {
        return new StartupViewState(List.copyOf(newTopics), null, null);
    }

    /**
     * Returns this state with a fatal error, after which the app exits. Keeps
     * the topics and the non-fatal error.
     *
     * @param message the error to show
     * @return the new state
     */
    public StartupViewState withError(String message) {
        return new StartupViewState(topics, message, nonFatalErrorMessage);
    }

    /**
     * Returns this state with a non-fatal error, one the app survives, such as
     * a topic that could not be created or opened. Keeps the topics and the
     * fatal error.
     *
     * @param message the error to show, or null to clear it
     * @return the new state
     */
    public StartupViewState withNonFatalErrorMessage(String message) {
        return new StartupViewState(topics, errorMessage, message);
    }

}
