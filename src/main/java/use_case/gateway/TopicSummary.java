package use_case.gateway;

import java.time.Instant;

/**
 * Information about a topic, provided for the startup view.
 *
 * @param id        the topic's id
 * @param name      the topic's name
 * @param updatedAt when it was last updated, in epoch milliseconds
 */
public record TopicSummary(String id, String name, Instant updatedAt) {
}
