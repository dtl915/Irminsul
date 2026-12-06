package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import entity.ConceptNode;
import entity.Topic;
import use_case.exceptions.LLMException;
import use_case.exceptions.MissingSettingsException;
import use_case.gateway.ExpansionResult;

/**
 * Tests for the expansion steps of {@link OpenAiLlmGateway}: the context it
 * builds (C3), asking again when an expansion is too long (UC-1 4a), and cleaning
 * up titles. The requests to the model are replaced by canned answers.
 */
class OpenAiLlmGatewayTest {

    /** The overview in the canned answers. */
    private static final String OVERVIEW = "A group is a set with an associative operation.";

    /** The gateway under test, with canned expansions. */
    private CannedGateway gateway;
    /** The topic used in the test. */
    private Topic topic;
    /** The root's id. */
    private String rootId;

    /** Creates a topic with a single root, "Groups", and a gateway with no canned answers yet. */
    @BeforeEach
    void setUp() {
        gateway = new CannedGateway();
        ConceptNode root = new ConceptNode("Groups");
        topic = new Topic("Groups", root);
        rootId = root.getId();
    }

    /**
     * Queues the model's next answer, with {@link #OVERVIEW} as its overview.
     *
     * @param prereqs  titles of the prerequisites
     * @param children titles of the children
     */
    private void answerWith(List<String> prereqs, List<String> children) {
        ExpansionResult result = new ExpansionResult(OVERVIEW, prereqs, children);
        gateway.answers.add(result);
    }

    /**
     * Makes a list of numbered titles.
     *
     * @param prefix the start of each title
     * @param count  how many titles
     * @return the titles prefix 1, prefix 2, ...
     */
    private static List<String> titles(String prefix, int count) {
        List<String> result = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            result.add(prefix + " " + i);
        }
        return result;
    }

    /** The model is told the topic and the root's title; a root has no prerequisites or children yet (C3). */
    @Test
    void buildsTheContextOfTheRoot() {
        answerWith(List.of(), List.of());

        gateway.expand(topic, rootId);

        ExpansionContext expected = new ExpansionContext("Groups", "Groups", List.of(), List.of(), List.of());
        assertEquals(List.of(expected), gateway.contexts);
    }

    /** For another node, the model is also told its prerequisites and existing children (C3). */
    @Test
    void buildsTheContextFromTheNodesNeighbours() {
        ConceptNode subgroups = new ConceptNode("Subgroups");
        ConceptNode cosets = new ConceptNode("Cosets");
        topic.addChild(rootId, subgroups);
        topic.addChild(subgroups.getId(), cosets);
        answerWith(List.of(), List.of());

        gateway.expand(topic, subgroups.getId());

        ExpansionContext expected = new ExpansionContext("Groups", "Subgroups", List.of("Groups"), List.of("Cosets"),
                List.of());
        assertEquals(List.of(expected), gateway.contexts);
    }

    /** Exactly 5 of each is within the limit, so the model isn't asked again. */
    @Test
    void doesNotAskAgainForExactlyFive() {
        answerWith(titles("Prereq", 5), titles("Child", 5));

        ExpansionResult result = gateway.expand(topic, rootId);

        assertEquals(List.of("expand"), gateway.calls);
        assertEquals(titles("Child", 5), result.children());
    }

    /** More than 5 children makes the gateway ask once more, and the revised result is used (4a). */
    @Test
    void asksOnceMoreWhenTooManyChildren() {
        answerWith(List.of("Sets"), titles("Child", 7));
        answerWith(List.of("Sets"), titles("Child", 4));

        ExpansionResult result = gateway.expand(topic, rootId);

        assertEquals(List.of("expand", "reExpand"), gateway.calls);
        assertEquals(titles("Child", 4), result.children());
    }

    /** More than 5 prerequisites also makes the gateway ask once more (4a). */
    @Test
    void asksOnceMoreWhenTooManyPrereqs() {
        answerWith(titles("Prereq", 6), List.of());
        answerWith(titles("Prereq", 3), List.of());

        ExpansionResult result = gateway.expand(topic, rootId);

        assertEquals(List.of("expand", "reExpand"), gateway.calls);
        assertEquals(titles("Prereq", 3), result.prereqs());
    }

    /** If the revised result is still too long, it is accepted as is and the model isn't asked a third time (4a). */
    @Test
    void acceptsRevisedResultEvenIfStillTooLong() {
        answerWith(List.of(), titles("Child", 8));
        answerWith(List.of(), titles("Child", 6));

        ExpansionResult result = gateway.expand(topic, rootId);

        assertEquals(List.of("expand", "reExpand"), gateway.calls);
        assertEquals(titles("Child", 6), result.children());
    }

    /** If the revised result has no overview, the first result is used. */
    @Test
    void usesFirstResultWhenRevisedHasNoOverview() {
        answerWith(List.of(), titles("Child", 6));
        gateway.answers.add(new ExpansionResult("  ", List.of(), List.of()));

        ExpansionResult result = gateway.expand(topic, rootId);

        assertEquals(titles("Child", 6), result.children());
    }

    /** If asking again fails, the first result is used. */
    @Test
    void usesFirstResultWhenAskingAgainFails() {
        answerWith(List.of(), titles("Child", 6));
        gateway.reExpandFailure = new LLMException("timeout", null);

        ExpansionResult result = gateway.expand(topic, rootId);

        assertEquals(List.of("expand", "reExpand"), gateway.calls);
        assertEquals(titles("Child", 6), result.children());
    }

    /** Missing prerequisite or child lists become empty lists. */
    @Test
    void treatsMissingListsAsEmpty() {
        answerWith(null, null);

        ExpansionResult result = gateway.expand(topic, rootId);

        assertEquals(List.of(), result.prereqs());
        assertEquals(List.of(), result.children());
    }

    /** Blank titles from the model are dropped, and the others are stripped. */
    @Test
    void dropsBlankTitlesAndStripsTheRest() {
        List<String> children = new ArrayList<>(List.of(" Subgroups ", "", "  "));
        children.add(null);
        answerWith(List.of(), children);

        ExpansionResult result = gateway.expand(topic, rootId);

        assertEquals(List.of("Subgroups"), result.children());
    }

    /** The titles of other nodes, such as siblings, are sent once each so the model can avoid them. */
    @Test
    void sendsTheOtherTitlesOfTheTopic() {
        ConceptNode subgroups = new ConceptNode("Subgroups");
        topic.addChild(rootId, subgroups);
        topic.addChild(rootId, new ConceptNode("Cosets"));
        topic.addChild(rootId, new ConceptNode("Rings"));
        topic.addChild(subgroups.getId(), new ConceptNode("Rings"));
        answerWith(List.of(), List.of());

        gateway.expand(topic, subgroups.getId());

        assertEquals(List.of("Cosets"), gateway.contexts.get(0).otherTitles());
    }

    /** The node's own title and its parent are dropped, ignoring case, so no duplicate node is made. */
    @Test
    void dropsTheNodeAndItsParent() {
        ConceptNode subgroups = new ConceptNode("Subgroups");
        topic.addChild(rootId, subgroups);
        answerWith(List.of("groups", "Sets"), List.of("SUBGROUPS", "Cosets"));

        ExpansionResult result = gateway.expand(topic, subgroups.getId());

        assertEquals(List.of("Sets"), result.prereqs());
        assertEquals(List.of("Cosets"), result.children());
    }

    /** A title already used elsewhere in the topic, such as the root's prerequisite, isn't added again. */
    @Test
    void dropsTitlesFromElsewhereInTheTopic() {
        topic.addPrereq(rootId, new ConceptNode("Sets"));
        ConceptNode subgroups = new ConceptNode("Subgroups");
        topic.addChild(rootId, subgroups);
        topic.addChild(rootId, new ConceptNode("Cosets"));
        answerWith(List.of("sets", "Binary operations"), List.of("Cosets", "Normal subgroups"));

        ExpansionResult result = gateway.expand(topic, subgroups.getId());

        assertEquals(List.of("Binary operations"), result.prereqs());
        assertEquals(List.of("Normal subgroups"), result.children());
    }

    /** The overview is cleaned up too, so its math uses the view's delimiters. */
    @Test
    void cleansUpTheOverview() {
        gateway.answers.add(new ExpansionResult("Here \\(x\\) holds.", List.of(), List.of()));

        ExpansionResult result = gateway.expand(topic, rootId);

        assertEquals("Here $x$ holds.", result.overview());
    }

    /** A child the node already has isn't added again. */
    @Test
    void dropsExistingChildren() {
        topic.addChild(rootId, new ConceptNode("Subgroups"));
        answerWith(List.of(), List.of("Subgroups", "Cosets"));

        ExpansionResult result = gateway.expand(topic, rootId);

        assertEquals(List.of("Cosets"), result.children());
    }

    /** A title repeated in the same list, or in both lists, is kept once, as a prerequisite. */
    @Test
    void keepsEachNewTitleOnce() {
        answerWith(List.of("Sets", " sets "), List.of("Sets", "Cosets", "Cosets"));

        ExpansionResult result = gateway.expand(topic, rootId);

        assertEquals(List.of("Sets"), result.prereqs());
        assertEquals(List.of("Cosets"), result.children());
    }

    /** Dropped titles don't count toward the limit, so the model isn't asked again for them. */
    @Test
    void droppedTitlesDoNotCountTowardTheLimit() {
        List<String> children = new ArrayList<>(titles("Child", 5));
        children.add("Groups");
        answerWith(List.of(), children);

        ExpansionResult result = gateway.expand(topic, rootId);

        assertEquals(List.of("expand"), gateway.calls);
        assertEquals(titles("Child", 5), result.children());
    }

    /** Blank titles don't count toward the limit, so the model isn't asked again for them. */
    @Test
    void blankTitlesDoNotCountTowardTheLimit() {
        List<String> children = new ArrayList<>(titles("Child", 5));
        children.add("  ");
        answerWith(List.of(), children);

        gateway.expand(topic, rootId);

        assertEquals(List.of("expand"), gateway.calls);
    }

    /** An expansion without an overview counts as a failed request (UC-1 4c: empty content). */
    @Test
    void failsWhenOverviewIsBlank() {
        gateway.answers.add(new ExpansionResult("", List.of("Sets"), List.of()));

        assertThrows(LLMException.class, () -> gateway.expand(topic, rootId));
    }

    /** No answer at all also counts as a failed request. */
    @Test
    void failsWhenResultIsNull() {
        gateway.answerNull = true;

        assertThrows(LLMException.class, () -> gateway.expand(topic, rootId));
    }

    /** A missing provider is reported to the caller. */
    @Test
    void passesOnMissingSettings() {
        gateway.expandFailure = new MissingSettingsException("no provider configured");

        assertThrows(MissingSettingsException.class, () -> gateway.expand(topic, rootId));
    }

    /** Gateway whose requests to the model return canned answers instead of calling the service. */
    private static final class CannedGateway extends OpenAiLlmGateway {
        /** The canned expansions, in order. */
        private final Deque<ExpansionResult> answers = new ArrayDeque<>();
        /** The calls made, in order. */
        private final List<String> calls = new ArrayList<>();
        /** The context of each expansion request. */
        private final List<ExpansionContext> contexts = new ArrayList<>();
        /** Thrown by the first expansion, if set. */
        private RuntimeException expandFailure;
        /** Thrown by the second expansion, if set. */
        private RuntimeException reExpandFailure;
        /** Whether the expansion returns null. */
        private boolean answerNull;

        /** Creates the gateway with a chat client that must never be called. */
        CannedGateway() {
            super(CannedGateway::failIfCalled);
        }

        /**
         * Stands in for the chat client: these tests replace the requests themselves.
         *
         * @param messages   not used
         * @param jsonOutput not used
         * @return never returns
         */
        private static String failIfCalled(List<ChatMessage> messages, boolean jsonOutput) {
            throw new AssertionError("The chat client should not be called");
        }

        @Override
        protected ExpansionResult requestExpansion(ExpansionContext context) {
            calls.add("expand");
            contexts.add(context);
            if (expandFailure != null) {
                throw expandFailure;
            }
            if (answerNull) {
                return null;
            }
            return answers.poll();
        }

        @Override
        protected ExpansionResult requestReExpansion(ExpansionContext context, ExpansionResult previousResult) {
            calls.add("reExpand");
            if (reExpandFailure != null) {
                throw reExpandFailure;
            }
            return answers.poll();
        }
    }
}
