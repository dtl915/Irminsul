package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import entity.ConceptNode;
import entity.Conversation;
import entity.Message;
import entity.Topic;
import use_case.exceptions.LLMException;
import use_case.exceptions.MissingSettingsException;
import use_case.gateway.ConceptContext;
import use_case.gateway.ExpansionResult;

/**
 * Tests for the requests {@link OpenAiLlmGateway} sends: reading the model's
 * answers, asking again when an answer is empty or malformed (N6), and which
 * part of a conversation is sent with a question. The model is replaced by a
 * {@link FakeChatClient}.
 */
class OpenAiLlmGatewayRequestTest {

    /** A valid expansion answer. */
    private static final String EXPANSION_JSON = """
            {"overview": "A group is a set with an operation.",
             "prerequisites": ["Sets", "Binary operations"],
             "children": ["Subgroups"]}""";
    /** The context passed to regenerate and askQuestion. */
    private static final ConceptContext CONTEXT = new ConceptContext("Groups", "An overview", List.of());

    /** Stands in for the chat client and records its requests. */
    private FakeChatClient chat;
    /** The gateway under test. */
    private OpenAiLlmGateway gateway;
    /** A topic with a root and some neighbours. */
    private Topic topic;
    /** The root's id. */
    private String rootId;

    /** Creates a topic with a single root, "Groups", and a gateway with no canned answers yet. */
    @BeforeEach
    void setUp() {
        chat = new FakeChatClient();
        gateway = new OpenAiLlmGateway(chat);
        ConceptNode root = new ConceptNode("Groups");
        topic = new Topic("Groups", root);
        rootId = root.getId();
    }

    // ----- expand -----

    /** The expansion is read from the JSON answer, and JSON mode is asked for. */
    @Test
    void expandReadsTheJsonAnswer() {
        chat.answers.add(EXPANSION_JSON);

        ExpansionResult result = gateway.expand(topic, rootId);

        assertEquals("A group is a set with an operation.", result.overview());
        assertEquals(List.of("Sets", "Binary operations"), result.prereqs());
        assertEquals(List.of("Subgroups"), result.children());
        assertEquals(List.of(true), chat.jsonFlags);
    }

    /** The request tells the model which concept to expand. */
    @Test
    void expandSendsTheConceptTitle() {
        chat.answers.add(EXPANSION_JSON);

        gateway.expand(topic, rootId);

        String lastMessage = lastMessageOf(chat.requests.get(0));
        assertTrue(lastMessage.contains("Groups"));
    }

    /** Malformed JSON makes the gateway ask again, and the second answer is used (N6). */
    @Test
    void expandAsksAgainAfterMalformedJson() {
        chat.answers.add("{\"overview\": ");
        chat.answers.add(EXPANSION_JSON);

        ExpansionResult result = gateway.expand(topic, rootId);

        assertEquals(2, chat.requests.size());
        assertEquals(List.of("Subgroups"), result.children());
    }

    /** An empty answer also makes the gateway ask again (DeepSeek's JSON mode can return one). */
    @Test
    void expandAsksAgainAfterEmptyAnswer() {
        chat.answers.add("");
        chat.answers.add(EXPANSION_JSON);

        gateway.expand(topic, rootId);

        assertEquals(2, chat.requests.size());
    }

    /** An answer without an overview also makes the gateway ask again. */
    @Test
    void expandAsksAgainWhenOverviewIsMissing() {
        chat.answers.add("{\"children\": [\"Subgroups\"]}");
        chat.answers.add(EXPANSION_JSON);

        ExpansionResult result = gateway.expand(topic, rootId);

        assertEquals("A group is a set with an operation.", result.overview());
    }

    /** If the second answer is also unusable, the request fails and isn't tried a third time. */
    @Test
    void expandFailsAfterTwoUnusableAnswers() {
        chat.answers.add("not json");
        chat.answers.add("still not json");

        assertThrows(LLMException.class, () -> gateway.expand(topic, rootId));
        assertEquals(OpenAiLlmGateway.MAX_ATTEMPTS, chat.requests.size());
    }

    /** A failure from the chat client is passed on at once: the client has already retried. */
    @Test
    void expandDoesNotRetryAServiceFailure() {
        LLMException failure = new LLMException("timeout", null);
        chat.failure = failure;

        LLMException thrown = assertThrows(LLMException.class, () -> gateway.expand(topic, rootId));

        assertSame(failure, thrown);
        assertEquals(1, chat.requests.size());
    }

    /** A missing provider is passed on, so the settings screen can be opened. */
    @Test
    void expandPassesOnMissingSettings() {
        chat.failure = new MissingSettingsException("no provider");

        assertThrows(MissingSettingsException.class, () -> gateway.expand(topic, rootId));
    }

    /** A too-long expansion is followed by one more request in JSON mode, which repeats the first one (4a). */
    @Test
    void expandAsksForAShorterExpansionInTheSameConversation() {
        chat.answers.add(expansionWithChildren(7));
        chat.answers.add(expansionWithChildren(3));

        ExpansionResult result = gateway.expand(topic, rootId);

        assertEquals(3, result.children().size());
        assertEquals(List.of(true, true), chat.jsonFlags);
        List<ChatMessage> first = chat.requests.get(0);
        List<ChatMessage> second = chat.requests.get(1);
        assertEquals(first, second.subList(0, first.size()));
        ChatMessage previousAnswer = second.get(first.size());
        assertEquals(ChatMessage.Role.ASSISTANT, previousAnswer.role());
        assertTrue(previousAnswer.content().contains("Child 7"));
        assertTrue(lastMessageOf(second).contains("7 sub-concepts"));
    }

    // ----- regenerate -----

    /** The new overview is the model's text answer, stripped, without JSON mode. */
    @Test
    void regenerateReturnsTheTextAnswer() {
        chat.answers.add("  A **new** overview.\n");

        String overview = gateway.regenerate(CONTEXT);

        assertEquals("A **new** overview.", overview);
        assertEquals(List.of(false), chat.jsonFlags);
    }

    /** The children's titles are sent with the request (C16). */
    @Test
    void regenerateSendsTheChildTitles() {
        chat.answers.add("New overview");
        ConceptContext context = new ConceptContext("Groups", "", List.of("Subgroups", "Cosets"));

        gateway.regenerate(context);

        String lastMessage = lastMessageOf(chat.requests.get(0));
        assertTrue(lastMessage.contains("Subgroups"));
        assertTrue(lastMessage.contains("Cosets"));
    }

    /** The new overview's math is rewritten with the delimiters the view reads. */
    @Test
    void regenerateCleansUpTheMath() {
        chat.answers.add("An array of \\(m\\) slots.");

        String overview = gateway.regenerate(CONTEXT);

        assertEquals("An array of $m$ slots.", overview);
    }

    /** A blank answer makes the gateway ask again. */
    @Test
    void regenerateAsksAgainAfterBlankAnswer() {
        chat.answers.add("   ");
        chat.answers.add("New overview");

        String overview = gateway.regenerate(CONTEXT);

        assertEquals("New overview", overview);
        assertEquals(2, chat.requests.size());
    }

    /** Two blank answers make the request fail (UC-4 3a). */
    @Test
    void regenerateFailsAfterTwoBlankAnswers() {
        chat.answers.add("");
        chat.answers.add("");

        assertThrows(LLMException.class, () -> gateway.regenerate(CONTEXT));
    }

    // ----- askQuestion -----

    /** The answer is the model's text, and the question is the last message sent. */
    @Test
    void askQuestionSendsTheQuestionLast() {
        chat.answers.add("Because it is closed.");
        Conversation conversation = new Conversation(rootId);

        String answer = gateway.askQuestion(CONTEXT, conversation, "Why?");

        assertEquals("Because it is closed.", answer);
        assertEquals("Why?", lastMessageOf(chat.requests.get(0)));
        assertEquals(List.of(false), chat.jsonFlags);
    }

    /** A heading in the answer becomes a bold line. */
    @Test
    void askQuestionTurnsHeadingsIntoBold() {
        chat.answers.add("## A single concrete case\n\nThe singlet.");
        Conversation conversation = new Conversation(rootId);

        String answer = gateway.askQuestion(CONTEXT, conversation, "Example?");

        assertEquals("**A single concrete case**\n\nThe singlet.", answer);
    }

    /** The earlier conversation is sent in order, with the right roles, before the question. */
    @Test
    void askQuestionSendsTheEarlierConversation() {
        chat.answers.add("Yes.");
        Conversation conversation = new Conversation(rootId);
        conversation.addMessage(Message.Role.USER, "What is a group?", Instant.EPOCH);
        conversation.addMessage(Message.Role.ASSISTANT, "A set with an operation.", Instant.EPOCH);

        gateway.askQuestion(CONTEXT, conversation, "Is it associative?");

        List<ChatMessage> sent = chat.requests.get(0);
        List<ChatMessage> expectedEnd = List.of(
                ChatMessage.user("What is a group?"),
                ChatMessage.assistant("A set with an operation."),
                ChatMessage.user("Is it associative?"));
        List<ChatMessage> actualEnd = sent.subList(sent.size() - 3, sent.size());
        assertEquals(expectedEnd, actualEnd);
        assertEquals(ChatMessage.Role.SYSTEM, sent.get(0).role());
    }

    /** A blank answer to a question makes the request fail after asking twice (UC-10 3a). */
    @Test
    void askQuestionFailsAfterTwoBlankAnswers() {
        chat.answers.add("");
        chat.answers.add(" ");

        Conversation conversation = new Conversation(rootId);
        assertThrows(LLMException.class, () -> gateway.askQuestion(CONTEXT, conversation, "Why?"));
    }

    // ----- recentMessages -----

    /** A short conversation is sent whole. */
    @Test
    void recentMessagesKeepsAShortConversation() {
        List<Message> messages = List.of(
                message(Message.Role.USER, "q1"),
                message(Message.Role.ASSISTANT, "a1"));

        assertEquals(messages, OpenAiLlmGateway.recentMessages(messages));
    }

    /** Old messages that don't fit are dropped, and the newest are kept. */
    @Test
    void recentMessagesDropsTheOldestOverTheLimit() {
        int half = OpenAiLlmGateway.HISTORY_CHARACTER_LIMIT / 2;
        Message oldQuestion = message(Message.Role.USER, "x".repeat(half));
        Message oldAnswer = message(Message.Role.ASSISTANT, "y".repeat(half));
        Message newQuestion = message(Message.Role.USER, "new question");
        Message newAnswer = message(Message.Role.ASSISTANT, "new answer");

        List<Message> kept = OpenAiLlmGateway.recentMessages(
                List.of(oldQuestion, oldAnswer, newQuestion, newAnswer));

        assertFalse(kept.contains(oldQuestion));
        assertEquals(List.of(newQuestion, newAnswer), kept);
    }

    /** The history sent never starts with an answer whose question was dropped. */
    @Test
    void recentMessagesStartsWithAQuestion() {
        int limit = OpenAiLlmGateway.HISTORY_CHARACTER_LIMIT;
        Message longQuestion = message(Message.Role.USER, "x".repeat(limit));
        Message answer = message(Message.Role.ASSISTANT, "short answer");

        List<Message> kept = OpenAiLlmGateway.recentMessages(List.of(longQuestion, answer));

        assertEquals(List.of(), kept);
    }

    // ----- helpers -----

    /**
     * Makes a saved message.
     *
     * @param role    who it is from
     * @param content its text
     * @return the message
     */
    private static Message message(Message.Role role, String content) {
        return new Message(role, content, Instant.EPOCH);
    }

    /**
     * Makes a JSON expansion with numbered children.
     *
     * @param count how many children
     * @return the JSON text
     */
    private static String expansionWithChildren(int count) {
        List<String> children = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            children.add("\"Child " + i + "\"");
        }
        return "{\"overview\": \"An overview\", \"children\": [" + String.join(", ", children) + "]}";
    }

    /**
     * Gets the text of the last message of a request.
     *
     * @param request the messages sent
     * @return the last one's text
     */
    private static String lastMessageOf(List<ChatMessage> request) {
        ChatMessage last = request.get(request.size() - 1);
        return last.content();
    }

    /** Chat client that records each request and returns canned answers in order. */
    private static final class FakeChatClient implements ChatClient {
        /** The answers the fake chat client gives, in order. */
        private final Deque<String> answers = new ArrayDeque<>();
        /** The messages of each request, in order. */
        private final List<List<ChatMessage>> requests = new ArrayList<>();
        /** Whether each request asked for JSON. */
        private final List<Boolean> jsonFlags = new ArrayList<>();
        /** Thrown by the fake chat client, if set. */
        private RuntimeException failure;

        @Override
        public String complete(List<ChatMessage> messages, boolean jsonOutput) {
            requests.add(List.copyOf(messages));
            jsonFlags.add(jsonOutput);
            if (failure != null) {
                throw failure;
            }
            return answers.remove();
        }
    }
}
