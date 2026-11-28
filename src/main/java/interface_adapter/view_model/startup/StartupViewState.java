package interface_adapter.view_model.startup;

import java.util.List;

import use_case.gateway.TopicSummary;

/**
 * What the startup screen shows.
 *
 * @param topics       id, name, updatedAt of each saved topic
 * @param errorMessage the startup error to show, or null if there is none
 * @param nonFatalErrorMessage the error of loading a topic, or null if there is none;
 *                     the screen stays usable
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
     * Returns this state with an error.
     *
     * @param message the error to show
     * @return the new state
     */
    public StartupViewState withError(String message) {
        return new StartupViewState(topics, message, nonFatalErrorMessage);
    }

    /**
     * Returns this state with a non-fatal error, such as a topic that could not
     * be opened. Keeps the topics and the startup error.
     *
     * @param message the error to show, or null to clear it
     * @return the new state
     */
    public StartupViewState withLoadError(String message) {
        return new StartupViewState(topics, errorMessage, message);
    }

}
