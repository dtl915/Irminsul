package data_access;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.openai.models.chat.completions.ChatCompletion;
import com.openai.models.chat.completions.ChatCompletionCreateParams;
import com.openai.models.chat.completions.ChatCompletionMessage;
import com.openai.models.completions.CompletionUsage;

import entity.ConceptNode;
import entity.Conversation;
import entity.Message;
import entity.Topic;
import use_case.gateway.ConceptContext;
import use_case.gateway.ExpansionResult;
import use_case.gateway.ProviderSettings;
import use_case.gateway.SettingsGateway;
import use_case.share.ChildTitlesContextBuilder;
import use_case.share.TitleOverviewContextBuilder;

/**
 * Tries the real {@link OpenAiLlmGateway} against DeepSeek and prints what
 * comes back, so the prompts can be checked by eye. It is run by hand, not by
 * {@code mvn test}, and it costs a few API calls.
 *
 * <p>Set the environment variable {@code DEEPSEEK_API_KEY} before running it.
 * {@code DEEPSEEK_MODEL} is optional and defaults to {@value #DEFAULT_MODEL}.
 * To try another OpenAI-compatible provider, set {@code LLM_BASE_URL},
 * {@code LLM_MODEL} and {@code LLM_API_KEY} instead; they take precedence.
 * The program arguments, if any, are the root concepts to try; otherwise a
 * few topics of different kinds are tried.
 */
public final class DeepSeekSmokeRun {

    /** The provider used when none is given. */
    private static final String DEFAULT_BASE_URL = "https://api.deepseek.com";
    /** The model used when none is given. */
    private static final String DEFAULT_MODEL = "deepseek-flash";
    /** Topics of different kinds, tried when no topic is given as an argument. */
    private static final List<String> DEFAULT_ROOTS = List.of(
            "Linear algebra", "French Revolution", "Photosynthesis",
            "Calculus", "Quantum entanglement", "Cognitive dissonance", "Impressionism", "Hash tables",
            "Game theory", "Plate tectonics", "Bayesian inference",
            "Organic chemistry", "Roman Empire", "Operating systems", "Music theory");
    /** Words an overview shouldn't use, since it should talk about the subject only. */
    private static final List<String> META_WORDS = List.of(
            "graph", "overview", "sub-concept", "subconcept", "prerequisite");

    /**
     * A dollar sign used for money, which the view would read as the start of
     * math: an unescaped $, a number, then an English word, as in "$20 per".
     */
    private static final Pattern MONEY = Pattern.compile("(?<!\\\\)\\$\\d[\\d,.]*\\s+[a-z]{2,}\\b");

    /** The problems the checks found, one line each, for the summary at the end. */
    private static final List<String> PROBLEMS = new ArrayList<>();
    /** The topic being tried, for the summary. */
    private static String currentTopic = "";
    /** The step being run, for the summary. */
    private static String currentStep = "";
    /** How many requests were timed. */
    private static int requestCount;
    /** The total time of the timed requests, in seconds. */
    private static double totalSeconds;
    /** The longest request, in seconds, and where it happened. */
    private static double slowestSeconds;
    /** Where the slowest call so far happened. */
    private static String slowestWhere = "";

    private DeepSeekSmokeRun() {
    }

    /**
     * Expands a root and one of its children, regenerates the root's overview,
     * and asks two questions, printing each answer.
     *
     * @param args optionally, the root concept to try
     */
    public static void main(String[] args) {
        String apiKey = firstSet("LLM_API_KEY", "DEEPSEEK_API_KEY", null);
        if (apiKey == null) {
            System.err.println("Set DEEPSEEK_API_KEY in the run configuration first.");
            return;
        }
        String baseUrl = firstSet("LLM_BASE_URL", "LLM_BASE_URL", DEFAULT_BASE_URL);
        String model = firstSet("LLM_MODEL", "DEEPSEEK_MODEL", DEFAULT_MODEL);
        List<String> roots = DEFAULT_ROOTS;
        if (args.length > 0) {
            roots = List.of(args);
        }

        ProviderSettings settings = new ProviderSettings(baseUrl, model, apiKey);
        OpenAiLlmGateway gateway = new OpenAiLlmGateway(new FixedSettings(settings));
        System.out.println("Provider: " + baseUrl);
        System.out.println("Model: " + model);
        checkThinking(settings);

        for (String rootTitle : roots) {
            System.out.println();
            System.out.println("######################################## TOPIC: " + rootTitle);
            currentTopic = rootTitle;
            try {
                tryTopic(gateway, rootTitle);
            } catch (RuntimeException e) {
                System.out.println("!!! FAILED: " + e);
                note("FAILED: " + e);
            }
        }
        printSummary(roots.size());
    }

    /**
     * Prints what the checks found across all topics, and how long the
     * requests took.
     *
     * @param topicCount how many topics were tried
     */
    private static void printSummary(int topicCount) {
        System.out.println();
        System.out.println("######################################## SUMMARY");
        System.out.println("Topics: " + topicCount + ", timed requests: " + requestCount);
        if (requestCount > 0) {
            double average = totalSeconds / requestCount;
            System.out.printf("Average request: %.1f s, slowest: %.1f s (%s)%n",
                    average, slowestSeconds, slowestWhere);
        }
        if (PROBLEMS.isEmpty()) {
            System.out.println("Problems found by the checks: none");
            return;
        }
        System.out.println("Problems found by the checks: " + PROBLEMS.size());
        for (String problem : PROBLEMS) {
            System.out.println("- " + problem);
        }
    }

    /**
     * Records a problem for the summary, with the topic and step it was found in.
     *
     * @param problem what is wrong
     */
    private static void note(String problem) {
        PROBLEMS.add(currentTopic + " / " + currentStep + ": " + problem);
    }

    /**
     * Checks a text for formatting the view can't show: math between
     * {@code \\(} or {@code \\[}, heading lines, and paragraph breaks written
     * as the characters backslash-n.
     *
     * @param text an overview or an answer
     */
    private static void checkFormat(String text) {
        if (text.contains("\\(") || text.contains("\\[")) {
            note("math between \\( or \\[");
        }
        boolean insideCode = false;
        for (String line : text.split("\n")) {
            if (line.strip().startsWith("```")) {
                insideCode = !insideCode;
            } else if (!insideCode && line.matches("\\s{0,3}#{1,6}\\s.*")) {
                note("heading line: " + line.strip());
            }
        }
        if (text.contains("\\n\\n")) {
            note("paragraph break written as backslash-n");
        }
        Matcher money = MONEY.matcher(text);
        if (money.find()) {
            note("dollar sign used for money: " + money.group());
        }
    }

    /**
     * Expands a root and its first child, regenerates the root's overview,
     * and asks two questions about the root, printing each answer.
     *
     * @param gateway   the gateway
     * @param rootTitle the root concept of the topic
     */
    private static void tryTopic(OpenAiLlmGateway gateway, String rootTitle) {
        ConceptNode root = new ConceptNode(rootTitle);
        Topic topic = new Topic(rootTitle, root);

        heading("1. Expand the root (UC-1)");
        ExpansionResult rootExpansion = timedExpand(gateway, topic, root.getId());
        addToGraph(topic, root, rootExpansion);

        List<ConceptNode> children = topic.getChildren(root.getId());
        if (!children.isEmpty()) {
            ConceptNode child = children.get(0);
            heading("2. Expand the first child, \"" + child.getTitle() + "\" (UC-2)");
            ExpansionResult childExpansion = timedExpand(gateway, topic, child.getId());
            addToGraph(topic, child, childExpansion);
        }

        heading("3. Regenerate the root's overview (UC-4)");
        ConceptContext regenerateContext = new ChildTitlesContextBuilder().build(topic, root.getId());
        long start = System.currentTimeMillis();
        String newOverview = gateway.regenerate(regenerateContext);
        printTime(start);
        printChecks(newOverview);
        System.out.println(newOverview);

        Conversation conversation = new Conversation(root.getId());
        ConceptContext questionContext = new TitleOverviewContextBuilder().build(topic, root.getId());
        ask(gateway, questionContext, conversation, "Can you give me a concrete example?");
        ask(gateway, questionContext, conversation, "What's a good recipe for banana bread?");
    }

    /**
     * Prints the automatic checks on an overview: its length in words, and
     * the rules from the prompt that are easy to check by program.
     *
     * @param overview the overview
     */
    private static void printChecks(String overview) {
        int words = overview.split("\\s+").length;
        String lower = overview.toLowerCase();
        List<String> found = new ArrayList<>();
        for (String word : META_WORDS) {
            Pattern wholeWord = Pattern.compile("\\b" + Pattern.quote(word) + "s?\\b");
            if (wholeWord.matcher(lower).find()) {
                found.add(word);
            }
        }
        boolean startsWithHeading = overview.startsWith("#");

        if (words > 850) {
            note("overview has " + words + " words");
        }
        if (!found.isEmpty()) {
            note("overview may mention the app " + found);
        }
        checkFormat(overview);
        System.out.println("[check] words: " + words + (words > 850 ? "  <-- over the limit" : ""));
        System.out.println("[check] may mention the app: " + (found.isEmpty() ? "no" : "YES " + found));
        System.out.println("[check] starts with a heading: " + (startsWithHeading ? "YES" : "no"));
    }

    /**
     * Sends one small request straight through the SDK and reports whether
     * the model thought before answering, as DeepSeek's thinking mode does.
     *
     * @param settings the provider, model and key
     */
    private static void checkThinking(ProviderSettings settings) {
        heading("0. Does the model think before answering?");
        OpenAIClient client = OpenAIOkHttpClient.builder()
                .baseUrl(settings.baseUrl())
                .apiKey(settings.apiKey())
                .build();
        ChatCompletionCreateParams params = ChatCompletionCreateParams.builder()
                .model(settings.modelName())
                .addUserMessage("What is 17 * 23? Answer with the number only.")
                .build();

        long start = System.currentTimeMillis();
        ChatCompletion completion = client.chat().completions().create(params);
        printTime(start);

        ChatCompletionMessage message = completion.choices().get(0).message();
        boolean hasReasoningText = message._additionalProperties().containsKey("reasoning_content");
        System.out.println("Answer: " + message.content().orElse(""));
        System.out.println("Reasoning text returned: " + hasReasoningText);
        System.out.println("Reasoning tokens: " + reasoningTokensOf(completion));
    }

    /**
     * Reads how many tokens the model spent thinking.
     *
     * @param completion the model's answer
     * @return the number of reasoning tokens, or "not reported"
     */
    private static String reasoningTokensOf(ChatCompletion completion) {
        Optional<CompletionUsage> usage = completion.usage();
        if (usage.isEmpty()) {
            return "not reported";
        }
        Optional<CompletionUsage.CompletionTokensDetails> details = usage.get().completionTokensDetails();
        if (details.isEmpty()) {
            return "not reported";
        }
        Optional<Long> tokens = details.get().reasoningTokens();
        if (tokens.isEmpty()) {
            return "not reported";
        }
        return tokens.get().toString();
    }

    /**
     * Expands a node and prints the result and how long it took.
     *
     * @param gateway the gateway
     * @param topic   the topic
     * @param nodeId  the node to expand
     * @return the expansion
     */
    private static ExpansionResult timedExpand(OpenAiLlmGateway gateway, Topic topic, String nodeId) {
        List<String> otherTitles = ExpansionContext.of(topic, nodeId).otherTitles();
        long start = System.currentTimeMillis();
        ExpansionResult result = gateway.expand(topic, nodeId);
        printTime(start);
        printRepeats(result, otherTitles);
        boolean empty = result.prereqs().isEmpty() && result.children().isEmpty();
        if (empty) {
            note("no prerequisites and no children");
        }
        System.out.println("[check] no prerequisites and no children: " + (empty ? "YES" : "no"));
        System.out.println("Prerequisites: " + result.prereqs());
        System.out.println("Children:      " + result.children());
        printChecks(result.overview());
        System.out.println("Overview:\n" + result.overview());
        return result;
    }

    /**
     * Adds an expansion to the graph, the way the UC-1 and UC-2 interactors do.
     *
     * @param topic     the topic
     * @param node      the expanded node
     * @param expansion the expansion
     */
    private static void addToGraph(Topic topic, ConceptNode node, ExpansionResult expansion) {
        node.setOverview(expansion.overview());
        for (String title : expansion.prereqs()) {
            topic.addPrereq(node.getId(), new ConceptNode(title));
        }
        for (String title : expansion.children()) {
            topic.addChild(node.getId(), new ConceptNode(title));
        }
        node.markExpanded();
    }

    /**
     * Asks a question, prints the answer, and adds both to the conversation.
     *
     * @param gateway      the gateway
     * @param context      the concept's title and overview
     * @param conversation the conversation so far
     * @param question     the question
     */
    private static void ask(OpenAiLlmGateway gateway, ConceptContext context, Conversation conversation,
            String question) {
        heading("Question (UC-10): " + question);
        long start = System.currentTimeMillis();
        String answer = gateway.askQuestion(context, conversation, question);
        printTime(start);
        checkFormat(answer);
        System.out.println(answer);
        conversation.addMessage(Message.Role.USER, question, Instant.now());
        conversation.addMessage(Message.Role.ASSISTANT, answer, Instant.now());
    }

    /**
     * Prints which returned titles repeat a node elsewhere in the topic, which
     * the prompt asks the model to avoid.
     *
     * @param result      the expansion
     * @param otherTitles the titles of the other nodes in the topic
     */
    private static void printRepeats(ExpansionResult result, List<String> otherTitles) {
        List<String> returned = new ArrayList<>(result.prereqs());
        returned.addAll(result.children());
        List<String> repeats = new ArrayList<>();
        for (String title : returned) {
            for (String other : otherTitles) {
                if (title.equalsIgnoreCase(other)) {
                    repeats.add(title);
                }
            }
        }
        if (!repeats.isEmpty()) {
            note("repeats titles from elsewhere in the topic " + repeats);
        }
        System.out.println("[check] repeats a title from elsewhere in the topic: "
                + (repeats.isEmpty() ? "no" : "YES " + repeats));
    }

    /**
     * Reads the first of two environment variables that is set.
     *
     * @param name         the preferred variable
     * @param fallbackName the variable to read if the first isn't set
     * @param defaultValue the value if neither is set
     * @return the value
     */
    private static String firstSet(String name, String fallbackName, String defaultValue) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            value = System.getenv(fallbackName);
        }
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return value.strip();
    }

    /**
     * Prints a section heading.
     *
     * @param title the heading
     */
    private static void heading(String title) {
        currentStep = title;
        System.out.println();
        System.out.println("==================== " + title);
    }

    /**
     * Prints how long a request took.
     *
     * @param start when it started, in milliseconds
     */
    private static void printTime(long start) {
        double seconds = (System.currentTimeMillis() - start) / 1000.0;
        System.out.println("(" + seconds + " s)");
        requestCount++;
        totalSeconds += seconds;
        if (seconds > slowestSeconds) {
            slowestSeconds = seconds;
            slowestWhere = currentTopic + " / " + currentStep;
        }
    }

    /** Settings that always return the same provider, instead of the keyring. */
    private static final class FixedSettings implements SettingsGateway {
        /** The provider settings the run uses. */
        private final ProviderSettings settings;

        /**
         * Creates the settings.
         *
         * @param settings the provider to return
         */
        FixedSettings(ProviderSettings settings) {
            this.settings = settings;
        }

        @Override
        public void saveSettings(ProviderSettings newSettings) {
            throw new UnsupportedOperationException("The smoke run doesn't save settings");
        }

        @Override
        public Optional<ProviderSettings> loadSettings() {
            return Optional.of(settings);
        }
    }
}
