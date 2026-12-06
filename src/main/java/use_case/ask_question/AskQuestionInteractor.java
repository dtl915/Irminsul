package use_case.ask_question;

import java.time.Clock;

import entity.ConceptNode;
import entity.Conversation;
import entity.Message;
import entity.Topic;
import use_case.exceptions.LLMException;
import use_case.exceptions.MissingSettingsException;
import use_case.exceptions.RepositoryException;
import use_case.gateway.ConceptContext;
import use_case.gateway.ConversationRepository;
import use_case.gateway.LLMGateway;
import use_case.gateway.TopicRepository;
import use_case.share.ContextBuilder;
import use_case.share.MessageDto;

/**
 * Interactor of use case UC-10, "Ask a Follow-up Question". Sends the user's
 * question about a node to the LLM, together with the node's title, overview
 * and conversation so far, then appends the question and the answer to the
 * node's saved conversation. If the LLM fails, nothing is added to the
 * conversation (UC-10 3a), so the user can simply ask again.
 */
public class AskQuestionInteractor implements AskQuestionInputBoundary {

    /** Shown when the question is blank (UC-10 sequence diagram). */
    static final String EMPTY_QUESTION = "Question can't be empty";
    /** Shown when no topic is open. */
    static final String NO_TOPIC = "No topic is open";
    /** Shown when the node is not in the current topic. */
    static final String NODE_NOT_FOUND = "Concept not found";
    /** Shown when the node's conversation can't be read. */
    static final String LOAD_FAILED = "Couldn't load the conversation";
    /** Shown when the LLM fails or returns nothing (UC-10 sequence diagram). */
    static final String SERVICE_FAILED = "Couldn't get an answer";
    /** Shown when the conversation can't be saved. */
    static final String SAVE_FAILED = "Couldn't save the conversation";

    /** Where the topic is read from. */
    private final TopicRepository topicRepo;
    /** Where the conversation is read from and the new messages saved to. */
    private final ConversationRepository conversationRepo;
    /** Answers the question. */
    private final LLMGateway llm;
    /** Builds the concept's context for the prompt. */
    private final ContextBuilder contextBuilder;
    /** Where the results are sent. */
    private final AskQuestionOutputBoundary presenter;
    /** Gives the time stamped on each message. */
    private final Clock clock;

    /**
     * Creates the interactor; messages are timestamped with the system clock.
     *
     * @param topicRepo        the repository holding the current topic
     * @param conversationRepo the repository of the nodes' conversations
     * @param llm              the LLM that answers the question
     * @param contextBuilder   builds what the LLM is told about the node
     * @param presenter        the output boundary to report to
     */
    public AskQuestionInteractor(TopicRepository topicRepo, ConversationRepository conversationRepo,
            LLMGateway llm, ContextBuilder contextBuilder, AskQuestionOutputBoundary presenter) {
        this(topicRepo, conversationRepo, llm, contextBuilder, presenter, Clock.systemUTC());
    }

    /**
     * Creates the interactor with a given clock, so tests can fix the messages' timestamps.
     *
     * @param topicRepo        the repository holding the current topic
     * @param conversationRepo the repository of the nodes' conversations
     * @param llm              the LLM that answers the question
     * @param contextBuilder   builds what the LLM is told about the node
     * @param presenter        the output boundary to report to
     * @param clock            gives the time each message is written
     */
    public AskQuestionInteractor(TopicRepository topicRepo, ConversationRepository conversationRepo,
            LLMGateway llm, ContextBuilder contextBuilder, AskQuestionOutputBoundary presenter, Clock clock) {
        this.topicRepo = topicRepo;
        this.conversationRepo = conversationRepo;
        this.llm = llm;
        this.contextBuilder = contextBuilder;
        this.presenter = presenter;
        this.clock = clock;
    }

    /**
     * Answers a follow-up question about a node of the current topic. The
     * question must not be blank (UC-10 2a). If no LLM provider is set, the
     * settings screen is requested; if the LLM fails or returns nothing, an
     * error is shown and the conversation is left unchanged. If saving fails,
     * an error is shown and the turn is not presented.
     *
     * @param inputData the id of the node and the user's question
     */
    @Override
    public void execute(AskQuestionInputData inputData) {
        String questionText = inputData.questionText();
        if (questionText == null || questionText.isBlank()) {
            presenter.prepareFailView(EMPTY_QUESTION);
            return;
        }
        String question = questionText.strip();

        ConceptContext context = buildContext(inputData.nodeId());
        if (context == null) {
            // buildContext has already shown the error.
            return;
        }
        Conversation conversation = loadConversation(inputData.nodeId());
        if (conversation == null) {
            // loadConversation has already shown the error.
            return;
        }

        Message questionMessage = new Message(Message.Role.USER, question, clock.instant());
        String answer = requestAnswer(context, conversation, question);
        if (answer == null) {
            // requestAnswer has already shown the error (or the settings
            // screen), including when the LLM returned an empty answer.
            return;
        }
        Message answerMessage = new Message(Message.Role.ASSISTANT, answer, clock.instant());

        boolean saved = saveTurn(inputData.nodeId(), questionMessage, answerMessage);
        if (!saved) {
            presenter.prepareFailView(SAVE_FAILED);
            return;
        }

        MessageDto questionDto = MessageDto.from(questionMessage);
        MessageDto answerDto = MessageDto.from(answerMessage);
        AskQuestionOutputData outputData = new AskQuestionOutputData(inputData.nodeId(), questionDto, answerDto);
        presenter.prepareSuccessView(outputData);
    }

    /**
     * Builds what the LLM is told about the node. If there is no open topic,
     * or the node is not in it, the error is presented here.
     *
     * @param nodeId the id of the node
     * @return the node's context, or null if it can't be built (already presented)
     */
    private ConceptContext buildContext(String nodeId) {
        Topic topic;
        try {
            topic = topicRepo.getCurrentTopic();
        } catch (IllegalStateException e) {
            presenter.prepareFailView(NO_TOPIC);
            return null;
        }

        try {
            ConceptNode node = topic.getNode(nodeId);
            return contextBuilder.build(topic, node.getId());
        } catch (IllegalArgumentException e) {
            presenter.prepareFailView(NODE_NOT_FOUND);
            return null;
        }
    }

    /**
     * Loads the node's conversation so far. If it can't be read, the error is
     * presented here.
     *
     * @param nodeId the id of the node
     * @return the conversation, or null if it can't be read (already presented)
     */
    private Conversation loadConversation(String nodeId) {
        try {
            return conversationRepo.loadConversation(nodeId);
        } catch (RepositoryException e) {
            presenter.prepareFailView(LOAD_FAILED);
            return null;
        }
    }

    /**
     * Asks the LLM the question. The gateway decides how much of the
     * conversation fits in the request (N7). On failure the matching view is
     * presented here: the settings screen if no provider is set, or an error
     * if the service fails or returns nothing.
     *
     * @param context      the node's title and overview
     * @param conversation the node's conversation so far, without the new question
     * @param question     the user's question
     * @return the answer, or null if there is none (already presented)
     */
    private String requestAnswer(ConceptContext context, Conversation conversation, String question) {
        String answer;
        try {
            answer = llm.askQuestion(context, conversation, question);
        } catch (MissingSettingsException e) {
            presenter.prepareMissingSettingsView();
            return null;
        } catch (LLMException e) {
            presenter.prepareFailView(SERVICE_FAILED);
            return null;
        }

        if (answer == null || answer.isBlank()) {
            presenter.prepareFailView(SERVICE_FAILED);
            return null;
        }
        return answer;
    }

    /**
     * Appends the question and then its answer to the node's saved
     * conversation. Nothing is written until the answer has arrived, so a
     * failed LLM request records nothing.
     *
     * <p>The repository appends one message at a time and can't remove one,
     * so if the answer fails to save after the question was saved, the
     * question stays in the conversation without its answer.
     *
     * @param nodeId   the id of the node
     * @param question the user's question
     * @param answer   the LLM's answer
     * @return false if either message failed to save, true otherwise
     */
    private boolean saveTurn(String nodeId, Message question, Message answer) {
        try {
            conversationRepo.appendMessage(nodeId, question);
            conversationRepo.appendMessage(nodeId, answer);
        } catch (RepositoryException e) {
            return false;
        }
        return true;
    }
}
