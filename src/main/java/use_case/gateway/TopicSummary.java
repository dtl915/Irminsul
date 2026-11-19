package use_case.gateway;

/**
 * Information about a topic provide for the startup view
 *
 * @param id        the topic's id
 * @param name      the topic's name
 * @param updatedAt when it was last updated, in epoch milliseconds
 */
public record TopicSummary(String id, String name, long updatedAt) {
}
