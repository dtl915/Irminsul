package use_case.share;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import entity.ConceptNode;
import entity.Edge;
import entity.Topic;
import use_case.gateway.ConceptContext;

/** Tests the context sent to the LLM when an overview is regenerated (UC-4, C15). */
class ChildTitlesContextBuilderTest {

    @Test
    void usesTitleAndChildTitlesButNotOverviewOrPrereqs() {
        ConceptNode pre = new ConceptNode("pre", "Sets", "", ConceptNode.States.UNVISITED, false);
        ConceptNode n = new ConceptNode("n", "Groups", "ov", ConceptNode.States.VISITED, true);
        ConceptNode c = new ConceptNode("c", "Subgroups", "", ConceptNode.States.UNVISITED, false);
        Topic topic = new Topic("t1", "Groups", "n", List.of(pre, n, c),
                List.of(new Edge("pre", "n"), new Edge("n", "c")));

        ConceptContext context = new ChildTitlesContextBuilder().build(topic, "n");

        assertEquals(new ConceptContext("Groups", "", List.of("Subgroups")), context);
    }

    @Test
    void leafHasNoRelatedTitles() {
        ConceptNode n = new ConceptNode("n", "Groups", "ov", ConceptNode.States.VISITED, true);
        Topic topic = new Topic("t1", "Groups", "n", List.of(n), List.of());

        assertEquals(List.of(), new ChildTitlesContextBuilder().build(topic, "n").relatedTitles());
    }
}
