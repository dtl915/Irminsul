package interface_adapter.view_model.startup;

import java.util.List;

import use_case.gateway.TopicSummary;

/**
 * What the startup screen shows.
 *
 * @param summary      id, name, updatedAt of the saved topics
 * @param errorMessage the error to show, or null if there is none
 */
public record StartupViewState(List<TopicSummary> summary, String errorMessage) {

    /**
     * Returns the state with no topics and no error.
     *
     * @return the empty state
     */
    public static StartupViewState empty() {

        return new StartupViewState(List.of(), null);
    }

    /**
     * Returns the state listing the given topics and no error.
     *
     * @param newSummaries the new topic summaries
     * @return the new state
     */
    public StartupViewState withSummary(List<TopicSummary> newSummaries) {
        return new StartupViewState(List.copyOf(newSummaries), null);
    }

    /**
     * Returns this state with an error.
     *
     * @param message the error to show
     * @return the new state
     */
    public StartupViewState withError(String message) {
        return new StartupViewState(summary, message);
    }

}
