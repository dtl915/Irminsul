package use_case.ask_question;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import entity.ConceptNode;
import entity.Edge;
import entity.Topic;
import use_case.gateway.ConceptContext;
import use_case.share.TitleOverviewContextBuilder;

/** Tests for {@link TitleOverviewContextBuilder}. */
class TitleOverviewContextBuilderTest {

    /** The context has the node's title and overview, and neither its prerequisites nor its children. */
    @Test
    void usesOnlyTitleAndOverview() {
        ConceptNode pre = new ConceptNode("pre", "Sets", "", ConceptNode.States.UNVISITED, false);
        ConceptNode n = new ConceptNode("n", "Groups", "ov", ConceptNode.States.VISITED, true);
        ConceptNode c = new ConceptNode("c", "Subgroups", "", ConceptNode.States.UNVISITED, false);
        Topic topic = new Topic("t1", "Groups", "n", List.of(pre, n, c),
                List.of(new Edge("pre", "n"), new Edge("n", "c")));

        ConceptContext context = new TitleOverviewContextBuilder().build(topic, "n");

        ConceptContext expected = new ConceptContext("Groups", "ov", List.of());
        assertEquals(expected, context);
    }

    /** A node that is not in the topic is rejected. */
    @Test
    void rejectsUnknownNode() {
        ConceptNode n = new ConceptNode("n", "Groups", "ov", ConceptNode.States.VISITED, true);
        Topic topic = new Topic("t1", "Groups", "n", List.of(n), List.of());
        TitleOverviewContextBuilder builder = new TitleOverviewContextBuilder();

        assertThrows(IllegalArgumentException.class, () -> builder.build(topic, "missing"));
    }
}
