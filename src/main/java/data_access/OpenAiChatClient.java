package data_access;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.openai.errors.NotFoundException;
import com.openai.errors.OpenAIException;
import com.openai.errors.OpenAIIoException;
import com.openai.errors.OpenAIServiceException;
import com.openai.errors.PermissionDeniedException;
import com.openai.errors.RateLimitException;
import com.openai.errors.UnauthorizedException;
import com.openai.models.ResponseFormatJsonObject;
import com.openai.models.chat.completions.ChatCompletion;
import com.openai.models.chat.completions.ChatCompletionCreateParams;

import use_case.exceptions.LLMException;
import use_case.exceptions.MissingSettingsException;
import use_case.exceptions.RepositoryException;
import use_case.gateway.ProviderSettings;
import use_case.gateway.SettingsGateway;

/**
 * {@link ChatClient} that talks to any OpenAI-compatible chat API through the
 * OpenAI Java SDK, using the base URL, model and API key from the settings.
 *
 * <p>Retrying is left to the SDK: it waits a little and tries again when the
 * service can't be reached, times out, is rate limited or has a server error
 * (N6). Errors that won't go away by retrying, such as a wrong API key, fail
 * at once.
 */
public class OpenAiChatClient implements ChatClient {

    /** How long one attempt may take before it counts as timed out. */
    static final Duration TIMEOUT = Duration.ofSeconds(60);
    /** How many times the SDK tries again after a failed attempt. */
    static final int MAX_RETRIES = 2;

    /** Where the provider settings are read from. */
    private final SettingsGateway settingsGateway;
    /** How long one request may take. */
    private final Duration timeout;
    /** How many times a failed request is sent again. */
    private final int maxRetries;

    /** The settings the cached client was built with. */
    private ProviderSettings clientSettings;
    /** The SDK client, kept between requests while the settings stay the same. */
    private OpenAIClient client;

    /**
     * Creates the client.
     *
     * @param settingsGateway where the provider settings are read from
     */
    public OpenAiChatClient(SettingsGateway settingsGateway) {
        this(settingsGateway, TIMEOUT, MAX_RETRIES);
    }

    /**
     * Creates the client with a given timeout and number of retries, so tests
     * don't have to wait.
     *
     * @param settingsGateway where the provider settings are read from
     * @param timeout         how long one attempt may take
     * @param maxRetries      how many times to try again after a failed attempt
     */
    OpenAiChatClient(SettingsGateway settingsGateway, Duration timeout, int maxRetries) {
        this.settingsGateway = settingsGateway;
        this.timeout = timeout;
        this.maxRetries = maxRetries;
    }

    /**
     * Sends the messages to the model. The settings are read again for every
     * request, so a change on the settings screen applies to the next request.
     *
     * @param messages   the messages, oldest first
     * @param jsonOutput true to ask the model for a JSON object (JSON mode)
     * @return the text of the answer, or an empty string if the answer had none
     * @throws LLMException             if the request still fails after retries
     * @throws MissingSettingsException if no provider is configured
     */
    @Override
    public String complete(List<ChatMessage> messages, boolean jsonOutput) {
        ProviderSettings settings = loadSettings();
        OpenAIClient sdkClient = clientFor(settings);
        ChatCompletionCreateParams params = buildParams(settings.modelName(), messages, jsonOutput);

        ChatCompletion completion;
        try {
            completion = sdkClient.chat().completions().create(params);
        } catch (OpenAIException e) {
            throw new LLMException(describe(e), e);
        } catch (IllegalArgumentException e) {
            // OkHttp rejects a base URL it can't parse when the request is made.
            throw new LLMException("The base URL is not valid", e);
        }
        return contentOf(completion);
    }

    /**
     * Reads the provider settings.
     *
     * @return the settings, with no blank field
     * @throws MissingSettingsException if no provider is configured or a field is blank
     * @throws LLMException             if the settings can't be read
     */
    private ProviderSettings loadSettings() {
        Optional<ProviderSettings> loaded;
        try {
            loaded = settingsGateway.loadSettings();
        } catch (RepositoryException e) {
            throw new LLMException("Couldn't read the provider settings", e);
        }

        if (loaded.isEmpty()) {
            throw new MissingSettingsException("No LLM provider is configured");
        }
        ProviderSettings settings = loaded.get();
        if (isBlank(settings.baseUrl()) || isBlank(settings.modelName()) || isBlank(settings.apiKey())) {
            throw new MissingSettingsException("The LLM provider settings are incomplete");
        }
        return settings;
    }

    /**
     * Returns the SDK client for the settings, building a new one only when
     * the settings have changed since the last request.
     *
     * @param settings the current settings
     * @return the SDK client
     */
    private synchronized OpenAIClient clientFor(ProviderSettings settings) {
        if (client != null && settings.equals(clientSettings)) {
            return client;
        }
        client = OpenAIOkHttpClient.builder()
                .baseUrl(settings.baseUrl().strip())
                .apiKey(settings.apiKey().strip())
                .timeout(timeout)
                .maxRetries(maxRetries)
                .build();
        clientSettings = settings;
        return client;
    }

    /**
     * Builds the request.
     *
     * @param model      the model's name
     * @param messages   the messages, oldest first
     * @param jsonOutput true to ask for a JSON object
     * @return the request parameters
     */
    private static ChatCompletionCreateParams buildParams(String model, List<ChatMessage> messages,
            boolean jsonOutput) {
        ChatCompletionCreateParams.Builder builder = ChatCompletionCreateParams.builder();
        builder.model(model.strip());
        for (ChatMessage message : messages) {
            addMessage(builder, message);
        }
        if (jsonOutput) {
            ResponseFormatJsonObject jsonFormat = ResponseFormatJsonObject.builder().build();
            builder.responseFormat(jsonFormat);
        }
        return builder.build();
    }

    /**
     * Adds one message to the request, with the SDK method for its role.
     *
     * @param builder the request being built
     * @param message the message to add
     */
    private static void addMessage(ChatCompletionCreateParams.Builder builder, ChatMessage message) {
        switch (message.role()) {
            case SYSTEM -> builder.addSystemMessage(message.content());
            case USER -> builder.addUserMessage(message.content());
            case ASSISTANT -> builder.addAssistantMessage(message.content());
            default -> throw new IllegalStateException("Unknown role: " + message.role());
        }
    }

    /**
     * Takes the text of the first choice.
     *
     * @param completion the model's answer
     * @return its text, or an empty string if there is none
     */
    private static String contentOf(ChatCompletion completion) {
        List<ChatCompletion.Choice> choices = completion.choices();
        if (choices.isEmpty()) {
            return "";
        }
        Optional<String> content = choices.get(0).message().content();
        return content.orElse("");
    }

    /**
     * Describes why a request failed, for the error log.
     *
     * @param e the SDK's exception
     * @return a short description
     */
    private static String describe(OpenAIException e) {
        if (e instanceof UnauthorizedException || e instanceof PermissionDeniedException) {
            return "The provider rejected the API key";
        }
        if (e instanceof NotFoundException) {
            return "The provider doesn't know this model or base URL";
        }
        if (e instanceof RateLimitException) {
            return "The provider is still rate limiting after retries";
        }
        if (e instanceof OpenAIIoException) {
            return "Couldn't reach the provider, or it timed out, after retries";
        }
        if (e instanceof OpenAIServiceException serviceException) {
            return "The provider answered with status " + serviceException.statusCode();
        }
        return "The request to the provider failed";
    }

    /**
     * Tells whether a setting is missing.
     *
     * @param value the setting, possibly null
     * @return true if it is null or blank
     */
    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
