package data_access;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import data_access.InMemoryTopicRepository;
import entity.ConceptNode;
import entity.Topic;

import java.util.*;


class InMemoryTopicRepositoryTest {

    private InMemoryConversationRepository conversations;
    private InMemoryTopicRepository repo;
    private ConceptNode root, prereq, child, grandchild;

    @BeforeEach
    void setUp() {
        conversations = new InMemoryConversationRepository();
        repo = new InMemoryTopicRepository(conversations);
    }

    /** A small graph: root R, one prerequisite P, one child C. */
    private Topic sampleTopic(String name) {
        root = new ConceptNode(name);
        prereq = new ConceptNode("Prerequisite");
        child = new ConceptNode("Child");
        grandchild = new ConceptNode("Grandchild");
        Topic topic = new Topic(name, root);
        topic.addPrereq(root.getId(), prereq);
        topic.addChild(root.getId(), child);
        topic.addChild(child.getId(), grandchild);
        return topic;
    }



}