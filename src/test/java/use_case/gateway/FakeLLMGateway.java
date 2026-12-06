package use_case.gateway;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import entity.Conversation;
import entity.Topic;
import use_case.exceptions.LLMException;
import use_case.exceptions.MissingSettingsException;

/**
 * Test double for {@link LLMGateway}: returns canned results, can simulate
 * failures, and records what it was given. It does not ask again or clean up
 * titles; {@link #expand} returns each canned expansion as is. Shared by the tests of
 * UC-1, 2, 4 and 10.
 *
 * <p>Usage: set the canned result(s), or call {@link #failWithLlmError()} or
 * {@link #failWithMissingSettings()}, then run the interactor and inspect
 * {@link #calls()} and the recorded contexts.
 */
public class FakeLLMGateway implements LLMGateway {

    /** Names of the methods called, in order ("expand", "regenerate", "askQuestion"). */
    private final List<String> calls = new ArrayList<>();
    /** Every context passed to {@link #regenerate} or {@link #askQuestion}, in order. */
    private final List<ConceptContext> contexts = new ArrayList<>();
    /** The ids of the nodes passed to {@link #expand}, in order. */
    private final List<String> expandedNodeIds = new ArrayList<>();
    /** The questions passed to {@link #askQuestion}. */
    private final List<String> questions = new ArrayList<>();

    /** Results returned by {@link #expand}, in order. */
    private final Deque<ExpansionResult> expansions = new ArrayDeque<>();
    /** Returned by {@link #regenerate}. */
    private String overview = "A regenerated overview.";
    /** Returned by {@link #askQuestion}. */
    private String answer = "An answer.";

    /** Thrown by every call, if set. */
    private RuntimeException failure;

    /**
     * Returns the names of the methods called, in order.
     *
     * @return the live list of calls
     */
    public List<String> calls() {
        return calls;
    }

    /**
     * Returns every context passed to {@link #regenerate} or {@link #askQuestion}, in order.
     *
     * @return the live list of contexts
     */
    public List<ConceptContext> contexts() {
        return contexts;
    }

    /**
     * Returns the ids of the nodes passed to {@link #expand}, in order.
     *
     * @return the live list of ids
     */
    public List<String> expandedNodeIds() {
        return expandedNodeIds;
    }

    /**
     * Returns the questions passed to {@link #askQuestion}.
     *
     * @return the live list of questions
     */
    public List<String> questions() {
        return questions;
    }

    /**
     * Returns the queue of results {@link #expand} returns, in order; add to it to queue more.
     *
     * @return the live queue
     */
    public Deque<ExpansionResult> expansions() {
        return expansions;
    }

    /**
     * Sets what {@link #regenerate} returns.
     *
     * @param overview the overview to return
     */
    public void setOverview(String overview) {
        this.overview = overview;
    }

    /**
     * Sets what {@link #askQuestion} returns.
     *
     * @param answer the answer to return
     */
    public void setAnswer(String answer) {
        this.answer = answer;
    }

    /** Makes every call throw {@link LLMException}, as if the service still failed after retries. */
    public void failWithLlmError() {
        failure = new LLMException("simulated failure", new RuntimeException("timeout"));
    }

    /** Makes every call throw {@link MissingSettingsException}. */
    public void failWithMissingSettings() {
        failure = new MissingSettingsException("no provider configured");
    }

    private void record(String method, ConceptContext context) {
        contexts.add(context);
        recordCall(method);
    }

    private void recordCall(String method) {
        calls.add(method);
        if (failure != null) {
            throw failure;
        }
    }

    /** Records the call and returns the next queued expansion; subclasses may override. */
    @Override
    public ExpansionResult expand(Topic topic, String nodeId) {
        expandedNodeIds.add(nodeId);
        recordCall("expand");
        return nextExpansion();
    }

    /** Records the call and returns the configured overview; subclasses may override. */
    @Override
    public String regenerate(ConceptContext context) {
        record("regenerate", context);
        return overview;
    }

    /** Records the question and returns the configured answer; subclasses may override. */
    @Override
    public String askQuestion(ConceptContext context, Conversation conversation, String question) {
        questions.add(question);
        record("askQuestion", context);
        return answer;
    }

    private ExpansionResult nextExpansion() {
        if (expansions.isEmpty()) {
            throw new IllegalStateException("FakeLLMGateway: no canned expansion left");
        }
        return expansions.poll();
    }
}
