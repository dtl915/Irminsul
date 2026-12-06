package use_case.ask_question;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import entity.ConceptNode;
import entity.Conversation;
import entity.Edge;
import entity.Message;
import entity.Topic;
import use_case.exceptions.RepositoryException;
import use_case.gateway.ConceptContext;
import use_case.gateway.ConversationRepository;
import use_case.gateway.FakeLLMGateway;
import use_case.gateway.TopicRepository;
import use_case.gateway.TopicSummary;
import use_case.share.MessageDto;
import use_case.share.TitleOverviewContextBuilder;

/** Tests for {@link AskQuestionInteractor}, use case UC-10. */
class AskQuestionInteractorTest {

    /** The root's overview. */
    private static final String OVERVIEW = "A group is a set with an associative operation.";
    /** The time of the first message. */
    private static final Instant T0 = Instant.parse("2026-11-29T10:00:00Z");
    /** The time of the second message. */
    private static final Instant T1 = Instant.parse("2026-11-29T10:00:01Z");
    /** The time of the third message. */
    private static final Instant T2 = Instant.parse("2026-11-29T10:00:02Z");

    /** The topic repository the interactor uses. */
    private FakeTopicRepo topicRepo;
    /** The conversation repository the interactor uses. */
    private FakeConversationRepo conversationRepo;
    /** Stands in for the LLM and records the history it gets. */
    private RecordingLlm llm;
    /** Records what the interactor reported. */
    private FakePresenter presenter;
    /** The interactor under test. */
    private AskQuestionInteractor interactor;

    /** Builds a topic where n (Groups) has a prerequisite and a child; n already has one earlier exchange. */
    @BeforeEach
    void setUp() {
        ConceptNode pre = new ConceptNode("pre", "Sets", "", ConceptNode.States.UNVISITED, false);
        ConceptNode n = new ConceptNode("n", "Groups", OVERVIEW, ConceptNode.States.VISITED, true);
        ConceptNode c = new ConceptNode("c", "Subgroups", "", ConceptNode.States.UNVISITED, false);
        Topic topic = new Topic("t1", "Groups", "n", List.of(pre, n, c),
                List.of(new Edge("pre", "n"), new Edge("n", "c")));

        Conversation earlier = new Conversation("n");
        earlier.addMessage(Message.Role.USER, "Is Z a group?", T0);
        earlier.addMessage(Message.Role.ASSISTANT, "Yes, under addition.", T0);

        topicRepo = new FakeTopicRepo(topic);
        conversationRepo = new FakeConversationRepo();
        conversationRepo.stored.put("n", earlier.getMessages());
        llm = new RecordingLlm();
        presenter = new FakePresenter();
        interactor = new AskQuestionInteractor(topicRepo, conversationRepo, llm,
                new TitleOverviewContextBuilder(), presenter, new TickingClock(T1));
    }

    /** The question and the answer are presented, with the node id and their timestamps. */
    @Test
    void presentsQuestionAndAnswer() {
        llm.setAnswer("The identity is unique.");

        interactor.execute(new AskQuestionInputData("n", "Why is the identity unique?"));

        MessageDto question = new MessageDto("USER", "Why is the identity unique?", T1);
        MessageDto answer = new MessageDto("ASSISTANT", "The identity is unique.", T2);
        assertEquals(new AskQuestionOutputData("n", question, answer), presenter.success);
        assertEquals(List.of("success"), presenter.calls);
    }

    /** The question and then the answer are appended after the earlier messages. */
    @Test
    void appendsQuestionThenAnswer() {
        llm.setAnswer("The identity is unique.");

        interactor.execute(new AskQuestionInputData("n", "Why is the identity unique?"));

        assertEquals(2, conversationRepo.appends);
        List<Message> messages = conversationRepo.stored.get("n");
        assertEquals(4, messages.size());
        assertEquals(new Message(Message.Role.USER, "Why is the identity unique?", T1), messages.get(2));
        assertEquals(new Message(Message.Role.ASSISTANT, "The identity is unique.", T2), messages.get(3));
    }

    /** The LLM gets the node's title and overview, the earlier messages only, and the question. */
    @Test
    void sendsTitleOverviewHistoryAndQuestionToLlm() {
        interactor.execute(new AskQuestionInputData("n", "Why is the identity unique?"));

        assertEquals(List.of("askQuestion"), llm.calls());
        ConceptContext expected = new ConceptContext("Groups", OVERVIEW, List.of());
        assertEquals(List.of(expected), llm.contexts());
        assertEquals(List.of("Why is the identity unique?"), llm.questions());
        assertEquals(List.of(2), llm.historySizes);
    }

    /** The first question about a node starts its conversation. */
    @Test
    void firstQuestionStartsTheConversation() {
        interactor.execute(new AskQuestionInputData("c", "What is a subgroup?"));

        assertEquals(List.of(0), llm.historySizes);
        assertEquals(2, conversationRepo.stored.get("c").size());
        assertEquals("c", presenter.success.nodeId());
    }

    /** Spaces around the question are removed. */
    @Test
    void stripsTheQuestion() {
        interactor.execute(new AskQuestionInputData("n", "  Why?\n"));

        assertEquals(List.of("Why?"), llm.questions());
        assertEquals("Why?", presenter.success.question().content());
    }

    /** A blank question is rejected without calling the LLM or saving anything (2a). */
    @Test
    void rejectsBlankQuestion() {
        interactor.execute(new AskQuestionInputData("n", "  "));

        assertEquals(List.of("fail"), presenter.calls);
        assertEquals("Question can't be empty", presenter.failMessage);
        assertTrue(llm.calls().isEmpty());
        assertEquals(0, conversationRepo.appends);
    }

    /** A null question is treated like a blank one. */
    @Test
    void rejectsNullQuestion() {
        interactor.execute(new AskQuestionInputData("n", null));

        assertEquals("Question can't be empty", presenter.failMessage);
        assertTrue(llm.calls().isEmpty());
    }

    /** If the LLM fails, an error is shown and nothing is added to the conversation (3a). */
    @Test
    void recordsNothingWhenServiceFails() {
        llm.failWithLlmError();

        interactor.execute(new AskQuestionInputData("n", "Why?"));

        assertEquals(List.of("fail"), presenter.calls);
        assertEquals("Couldn't get an answer", presenter.failMessage);
        assertEquals(0, conversationRepo.appends);
        assertEquals(2, conversationRepo.stored.get("n").size());
    }

    /** A blank answer counts as a failed request (3a: empty content). */
    @Test
    void recordsNothingWhenAnswerIsBlank() {
        llm.setAnswer(" ");

        interactor.execute(new AskQuestionInputData("n", "Why?"));

        assertEquals("Couldn't get an answer", presenter.failMessage);
        assertEquals(0, conversationRepo.appends);
        assertNull(presenter.success);
    }

    /** No answer at all also counts as a failed request. */
    @Test
    void recordsNothingWhenAnswerIsNull() {
        llm.setAnswer(null);

        interactor.execute(new AskQuestionInputData("n", "Why?"));

        assertEquals("Couldn't get an answer", presenter.failMessage);
        assertEquals(0, conversationRepo.appends);
    }

    /** Without an LLM provider the settings screen is requested, and nothing is recorded. */
    @Test
    void asksForSettingsWhenNoProviderIsSet() {
        llm.failWithMissingSettings();

        interactor.execute(new AskQuestionInputData("n", "Why?"));

        assertEquals(List.of("missingSettings"), presenter.calls);
        assertEquals(0, conversationRepo.appends);
    }

    /** If the question can't be saved, an error is shown, the turn is not presented and nothing is added. */
    @Test
    void showsErrorWhenSaveFails() {
        conversationRepo.failAtAppend = 1;

        interactor.execute(new AskQuestionInputData("n", "Why?"));

        assertEquals(List.of("fail"), presenter.calls);
        assertEquals("Couldn't save the conversation", presenter.failMessage);
        assertEquals(2, conversationRepo.stored.get("n").size());
    }

    /** If only the answer can't be saved, an error is shown; the question stays saved on its own. */
    @Test
    void showsErrorWhenAnswerCannotBeSaved() {
        conversationRepo.failAtAppend = 2;

        interactor.execute(new AskQuestionInputData("n", "Why?"));

        assertEquals(List.of("fail"), presenter.calls);
        assertEquals("Couldn't save the conversation", presenter.failMessage);
        List<Message> messages = conversationRepo.stored.get("n");
        assertEquals(3, messages.size());
        assertEquals(Message.Role.USER, messages.get(2).role());
    }

    /** If the conversation can't be read, an error is shown before the LLM is called. */
    @Test
    void showsErrorWhenConversationCannotBeLoaded() {
        conversationRepo.loadFailure = new RepositoryException("locked");

        interactor.execute(new AskQuestionInputData("n", "Why?"));

        assertEquals("Couldn't load the conversation", presenter.failMessage);
        assertTrue(llm.calls().isEmpty());
    }

    /** A node that is not in the topic is reported before the LLM is called. */
    @Test
    void rejectsUnknownNode() {
        interactor.execute(new AskQuestionInputData("missing", "Why?"));

        assertEquals(List.of("fail"), presenter.calls);
        assertEquals("Concept not found", presenter.failMessage);
        assertTrue(llm.calls().isEmpty());
    }

    /** With no open topic an error is shown instead of crashing. */
    @Test
    void showsErrorWhenNoTopicIsOpen() {
        topicRepo.topic = null;

        interactor.execute(new AskQuestionInputData("n", "Why?"));

        assertEquals("No topic is open", presenter.failMessage);
        assertTrue(llm.calls().isEmpty());
    }

    /** Clock that starts at a given instant and moves one second forward each time it is read. */
    private static final class TickingClock extends Clock {
        /** The time the fake clock gives next. */
        private Instant next;

        TickingClock(Instant start) {
            this.next = start;
        }

        @Override
        public Instant instant() {
            Instant now = next;
            next = next.plusSeconds(1);
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }

    /** {@link FakeLLMGateway} that also records how many earlier messages each question came with. */
    private static final class RecordingLlm extends FakeLLMGateway {
        /** The size of each history passed to the LLM. */
        private final List<Integer> historySizes = new ArrayList<>();

        @Override
        public String askQuestion(ConceptContext context, Conversation conversation, String question) {
            historySizes.add(conversation.getMessages().size());
            return super.askQuestion(context, conversation, question);
        }
    }

    /** Topic repository holding one current topic, or none. */
    private static final class FakeTopicRepo implements TopicRepository {
        /** The topic used in the test. */
        private Topic topic;

        FakeTopicRepo(Topic topic) {
            this.topic = topic;
        }

        @Override
        public Topic getCurrentTopic() {
            if (topic == null) {
                throw new IllegalStateException("no topic is open");
            }
            return topic;
        }

        @Override
        public void save(Topic t) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<TopicSummary> listTopics() {
            throw new UnsupportedOperationException();
        }

        @Override
        public Topic loadTopic(String topicId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void deleteNodes(Set<String> nodeIds) {
            throw new UnsupportedOperationException();
        }
    }

    /** Conversation repository that stores the messages and can be made to fail. */
    private static final class FakeConversationRepo implements ConversationRepository {
        /** Each node's stored messages, by id. */
        private final Map<String, List<Message>> stored = new HashMap<>();
        /** How many messages were appended. */
        private int appends;
        /** Thrown when loading the conversation, if set. */
        private RepositoryException loadFailure;
        /** Which append (1 for the first) throws; 0 means none does. */
        private int failAtAppend;

        @Override
        public Conversation loadConversation(String nodeId) {
            if (loadFailure != null) {
                throw loadFailure;
            }
            List<Message> messages = stored.getOrDefault(nodeId, List.of());
            return new Conversation(nodeId, messages);
        }

        @Override
        public void appendMessage(String nodeId, Message message) {
            if (appends + 1 == failAtAppend) {
                throw new RepositoryException("disk full");
            }
            appends++;
            List<Message> saved = stored.getOrDefault(nodeId, List.of());
            List<Message> messages = new ArrayList<>(saved);
            messages.add(message);
            stored.put(nodeId, messages);
        }
    }

    /** Presenter that records which views were prepared and with what. */
    private static final class FakePresenter implements AskQuestionOutputBoundary {
        /** The calls made to the fakes, in order. */
        private final List<String> calls = new ArrayList<>();
        /** The success output reported, or null. */
        private AskQuestionOutputData success;
        /** The failure message reported, or null. */
        private String failMessage;

        @Override
        public void prepareSuccessView(AskQuestionOutputData outputData) {
            calls.add("success");
            success = outputData;
        }

        @Override
        public void prepareFailView(String message) {
            calls.add("fail");
            failMessage = message;
        }

        @Override
        public void prepareMissingSettingsView() {
            calls.add("missingSettings");
        }
    }
}
