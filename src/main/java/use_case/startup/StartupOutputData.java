package use_case.startup;

import java.util.List;

import use_case.gateway.TopicSummary;

/**
 * Output of use case UC-14, "Initialize Application Workspace &amp; Manage Storage Locks": the result of the startup.
 *
 * @param summaries the saved topics
 */
public record StartupOutputData(List<TopicSummary> summaries) {

}
