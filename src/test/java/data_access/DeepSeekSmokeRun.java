package data_access;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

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
 * The first program argument, if any, is the root concept to try.
 */
public final class DeepSeekSmokeRun {

    private static final String BASE_URL = "https://api.deepseek.com";
    private static final String DEFAULT_MODEL = "deepseek-flash";
    private static final String DEFAULT_ROOT = "Linear algebra";

    private DeepSeekSmokeRun() {
    }

    /**
     * Expands a root and one of its children, regenerates the root's overview,
     * and asks two questions, printing each answer.
     *
     * @param args optionally, the root concept to try
     */
    public static void main(String[] args) {
        String apiKey = System.getenv("DEEPSEEK_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            System.err.println("Set DEEPSEEK_API_KEY in the run configuration first.");
            return;
        }
        String model = System.getenv().getOrDefault("DEEPSEEK_MODEL", DEFAULT_MODEL);
        String rootTitle = DEFAULT_ROOT;
        if (args.length > 0) {
            rootTitle = args[0];
        }

        ProviderSettings settings = new ProviderSettings(BASE_URL, model, apiKey);
        OpenAiLlmGateway gateway = new OpenAiLlmGateway(new FixedSettings(settings));
        System.out.println("Model: " + model);
        checkThinking(apiKey, model);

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
        System.out.println(newOverview);

        Conversation conversation = new Conversation(root.getId());
        ConceptContext questionContext = new TitleOverviewContextBuilder().build(topic, root.getId());
        ask(gateway, questionContext, conversation, "Can you give me a simple example with numbers?");
        ask(gateway, questionContext, conversation, "What's a good recipe for banana bread?");
    }

    /**
     * Sends one small request straight through the SDK and reports whether
     * the model thought before answering, as DeepSeek's thinking mode does.
     *
     * @param apiKey the API key
     * @param model  the model's name
     */
    private static void checkThinking(String apiKey, String model) {
        heading("0. Does the model think before answering?");
        OpenAIClient client = OpenAIOkHttpClient.builder()
                .baseUrl(BASE_URL)
                .apiKey(apiKey)
                .build();
        ChatCompletionCreateParams params = ChatCompletionCreateParams.builder()
                .model(model)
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
        long start = System.currentTimeMillis();
        ExpansionResult result = gateway.expand(topic, nodeId);
        printTime(start);
        System.out.println("Prerequisites: " + result.prereqs());
        System.out.println("Children:      " + result.children());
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
        System.out.println(answer);
        conversation.addMessage(Message.Role.USER, question, Instant.now());
        conversation.addMessage(Message.Role.ASSISTANT, answer, Instant.now());
    }

    /**
     * Prints a section heading.
     *
     * @param title the heading
     */
    private static void heading(String title) {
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
    }

    /** Settings that always return the same provider, instead of the keyring. */
    private static final class FixedSettings implements SettingsGateway {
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
