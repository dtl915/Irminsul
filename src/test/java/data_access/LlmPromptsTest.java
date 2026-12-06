package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

import entity.Message;
import use_case.gateway.ConceptContext;
import use_case.gateway.ExpansionResult;

/** Tests for {@link LlmPrompts}: each request tells the model what the design docs say it should. */
class LlmPromptsTest {

    /** A node to build prompts for. */
    private static final ExpansionContext NODE = new ExpansionContext(
            "Abstract algebra", "Subgroups", List.of("Groups"), List.of("Cosets"), List.of("Rings"));

    /** Every system prompt sets the language and the math delimiters the view renders (N9, Q16). */
    @Test
    void everySystemPromptSetsLanguageAndMath() {
        for (String system : List.of(LlmPrompts.EXPANSION_SYSTEM, LlmPrompts.REGENERATION_SYSTEM,
                LlmPrompts.QUESTION_SYSTEM)) {
            assertTrue(system.contains("Write in English"));
            assertTrue(system.contains("single dollar signs"));
            assertTrue(system.contains("double dollar signs"));
            assertTrue(system.contains("write amounts of money with the word"));
        }
    }

    /** The expansion prompt asks for JSON with the keys the parser reads, and at most 5 of each (C10). */
    @Test
    void expansionAsksForTheParsersJson() {
        String system = LlmPrompts.EXPANSION_SYSTEM;

        assertTrue(system.contains("JSON"));
        assertTrue(system.contains("\"" + ExpansionJsonParser.OVERVIEW + "\""));
        assertTrue(system.contains("\"" + ExpansionJsonParser.PREREQUISITES + "\""));
        assertTrue(system.contains("\"" + ExpansionJsonParser.CHILDREN + "\""));
        assertTrue(system.contains("Usually 3 to 5, at most 5"));
        assertTrue(system.contains("already count as its prerequisites"));
        assertFalse(system.contains("%"));
    }

    /** Overviews talk about the subject, not about the app or the graph. */
    @Test
    void overviewsDontMentionTheApp() {
        for (String system : List.of(LlmPrompts.EXPANSION_SYSTEM, LlmPrompts.REGENERATION_SYSTEM)) {
            assertTrue(system.contains("don't mention the app, the graph, other overviews"));
        }
    }

    /** Every prompt asks the model not to guess figures, dates or names. */
    @Test
    void everyPromptAsksForAccuracy() {
        assertTrue(LlmPrompts.BASE.contains("never guess one"));
    }

    /** Answers to questions check worked examples before writing them. */
    @Test
    void questionsCheckExamplesFirst() {
        assertTrue(LlmPrompts.QUESTION_SYSTEM.contains("Never correct yourself in the middle of an answer"));
        assertTrue(LlmPrompts.QUESTION_SYSTEM.contains("Don't use headings"));
    }

    /** The expansion request names the topic, the concept, its prerequisites and its existing children (C3). */
    @Test
    void expansionDescribesTheNode() {
        List<ChatMessage> messages = LlmPrompts.expansion(NODE);

        String user = messages.get(1).content();
        assertTrue(user.contains("Topic: Abstract algebra"));
        assertTrue(user.contains("Concept to expand: Subgroups"));
        assertTrue(user.contains("prerequisites: Groups"));
        assertTrue(user.contains("sub-concepts: Cosets"));
        assertTrue(user.contains("Elsewhere in the topic: Rings"));
    }

    /** A root with no neighbours says so instead of leaving the lines empty. */
    @Test
    void expansionOfARootSaysNone() {
        ExpansionContext root = new ExpansionContext("Groups", "Groups", List.of(), List.of(), List.of());

        String user = LlmPrompts.expansion(root).get(1).content();

        assertTrue(user.contains("prerequisites: (none)"));
        assertTrue(user.contains("sub-concepts: (none)"));
    }

    /** Asking again shows the model its own answer as JSON and says how many it gave (UC-1 4a). */
    @Test
    void reExpansionShowsThePreviousAnswer() {
        List<String> sixChildren = List.of("1", "2", "3", "4", "5", "6");
        ExpansionResult tooLong = new ExpansionResult("An overview", List.of("A"), sixChildren);

        List<ChatMessage> messages = LlmPrompts.reExpansion(NODE, tooLong);

        assertEquals(4, messages.size());
        assertEquals(ExpansionJsonParser.toJson(tooLong), messages.get(2).content());
        assertTrue(messages.get(3).content().contains("1 prerequisites and 6 sub-concepts"));
    }

    /** A regeneration sends the title and the children's titles only (C16). */
    @Test
    void regenerationSendsTitleAndChildren() {
        ConceptContext context = new ConceptContext("Groups", "Old overview", List.of("Subgroups", "Cosets"));

        String user = LlmPrompts.regeneration(context).get(1).content();

        assertTrue(user.contains("Concept: Groups"));
        assertTrue(user.contains("Its sub-concepts: Subgroups, Cosets"));
        assertFalse(user.contains("Old overview"));
    }

    /** A question puts the concept and its overview in the system prompt, then the history, then the question. */
    @Test
    void questionPutsTheConceptFirst() {
        ConceptContext context = new ConceptContext("Groups", "A group is a set.", List.of());
        List<Message> history = List.of(new Message(Message.Role.USER, "What is it?", Instant.EPOCH));

        List<ChatMessage> messages = LlmPrompts.question(context, history, "Why?");

        String system = messages.get(0).content();
        assertTrue(system.contains("Concept: Groups"));
        assertTrue(system.contains("A group is a set."));
        assertEquals(ChatMessage.user("What is it?"), messages.get(1));
        assertEquals(ChatMessage.user("Why?"), messages.get(2));
    }

    /** {@link ExpansionJsonParser#toJson} writes what {@link ExpansionJsonParser#parse} reads. */
    @Test
    void toJsonRoundTrips() throws InvalidAnswerException {
        ExpansionResult expansion = new ExpansionResult("An \"overview\"", List.of("A"), List.of("B", "C"));

        String json = ExpansionJsonParser.toJson(expansion);

        assertEquals(expansion, ExpansionJsonParser.parse(json));
    }
}
