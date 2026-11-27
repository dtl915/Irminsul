package use_case.gateway;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import entity.Conversation;
import use_case.exceptions.LLMException;
import use_case.exceptions.MissingSettingsException;

/**
 * Test double for {@link LLMGateway}: returns canned results, can simulate
 * failures, and records every context it was given. Shared by the tests of
 * UC-1, 2, 4 and 10.
 *
 * <p>Usage: set the canned result(s), or call {@link #failWithLlmError()} or
 * {@link #failWithMissingSettings()}, then run the interactor and inspect
 * {@link #calls} and the recorded contexts.
 */
public class FakeLLMGateway implements LLMGateway {

    /** Names of the methods called, in order ("expand", "reExpand", "regenerate", "askQuestion"). */
    public final List<String> calls = new ArrayList<>();
    /** Every context passed to any method, in order. */
    public final List<ConceptContext> contexts = new ArrayList<>();
    /** The questions passed to {@link #askQuestion}. */
    public final List<String> questions = new ArrayList<>();

    /** Results returned by {@link #expand}, then {@link #reExpand}, in order. */
    public final Deque<ExpansionResult> expansions = new ArrayDeque<>();
    /** Returned by {@link #regenerate}. */
    public String overview = "A regenerated overview.";
    /** Returned by {@link #askQuestion}. */
    public String answer = "An answer.";

    private RuntimeException failure;

    /** Makes every call throw {@link LLMException}, as if the service still failed after retries. */
    public void failWithLlmError() {
        failure = new LLMException("simulated failure", new RuntimeException("timeout"));
    }

    /** Makes every call throw {@link MissingSettingsException}. */
    public void failWithMissingSettings() {
        failure = new MissingSettingsException("no provider configured");
    }

    private void record(String method, ConceptContext context) {
        calls.add(method);
        contexts.add(context);
        if (failure != null) {
            throw failure;
        }
    }

    @Override
    public ExpansionResult expand(ConceptContext context) {
        record("expand", context);
        return nextExpansion();
    }

    @Override
    public ExpansionResult reExpand(ConceptContext context, ExpansionResult previousResult) {
        record("reExpand", context);
        return nextExpansion();
    }

    @Override
    public String regenerate(ConceptContext context) {
        record("regenerate", context);
        return overview;
    }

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
