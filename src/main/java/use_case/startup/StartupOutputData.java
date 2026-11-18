package use_case.startup;

import java.util.List;

import use_case.gateway.TopicSummary;

public record StartupOutputData(List<TopicSummary> summaries) {

}
