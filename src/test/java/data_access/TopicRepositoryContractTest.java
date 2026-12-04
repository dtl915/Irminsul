package data_access;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

import entity.Message;
import entity.Topic;
import use_case.exceptions.RepositoryException;
import use_case.gateway.TopicSummary; 

import java.time.Instant;
import java.util.*;
           

/** Behaviour every TopicRepository must have. */
abstract class TopicRepositoryContractTest extends RepositoryContract {

    private static Message message(String content, long millis) {
        return new Message(Message.Role.USER, content, Instant.ofEpochMilli(millis));
    }

    // ---------- empty repository ----------

    @Test
    void listTopicsIsEmptyAtFirst() {
        assertTrue(topics.listTopics().isEmpty());
    }

    @Test
    void loadingAnUnknownTopicThrows() {
        assertThrows(RepositoryException.class, () -> topics.loadTopic("no-such-topic"));
    }

    @Test
    void getCurrentTopicBeforeAnyLoadOrSaveThrows() {
        assertThrows(IllegalStateException.class, () -> topics.getCurrentTopic());
    }

    @Test
    void savingNullThrows() {
        assertThrows(RepositoryException.class, () -> topics.save(null));
    }


}