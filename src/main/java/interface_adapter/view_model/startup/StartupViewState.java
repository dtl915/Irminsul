package interface_adapter.view_model.startup;

import java.util.List;

import use_case.gateway.TopicSummary;

public record StartupViewState(List<TopicSummary> summary, String errorMessage) {

    public static StartupViewState empty() {

        return new StartupViewState(List.of(), null);
    }

    public StartupViewState withSummary(List<TopicSummary> newSummaries) {
        return new StartupViewState(List.copyOf(newSummaries), null);
    }

    public StartupViewState withError(String message) {
        return new StartupViewState(summary, message);
    }

}
