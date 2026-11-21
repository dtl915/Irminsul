package data_access.dao;

import java.time.Instant;

public record TopicRow(String id, String name, String rootNodeId, Instant updatedAt) {

}
