package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import use_case.exceptions.LLMException;
import use_case.exceptions.MissingSettingsException;
import use_case.exceptions.RepositoryException;
import use_case.gateway.ProviderSettings;
import use_case.gateway.SettingsGateway;

/**
 * Tests for {@link OpenAiChatClient} against a small local HTTP server that
 * stands in for an OpenAI-compatible provider, so the real SDK is used
 * without going online.
 */
class OpenAiChatClientTest {

    /** The messages sent in each request. */
    private static final List<ChatMessage> MESSAGES = List.of(
            ChatMessage.system("Be brief."),
            ChatMessage.user("What is a group?"));

    /** A local server that stands in for the provider. */
    private HttpServer server;
    /** The responses the server gives, in order. */
    private final Deque<CannedResponse> responses = new ArrayDeque<>();
    /** The requests the server received. */
    private final List<RecordedRequest> requests = new ArrayList<>();
    /** The settings the client reads. */
    private InMemorySettings settings;
    /** The client under test. */
    private OpenAiChatClient client;

    /** Starts the fake provider on a free port and points the settings at it. */
    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", this::handle);
        server.start();

        String baseUrl = "http://localhost:" + server.getAddress().getPort() + "/v1";
        settings = new InMemorySettings(new ProviderSettings(baseUrl, "test-model", "test-key"));
        client = new OpenAiChatClient(settings, Duration.ofSeconds(5), 0);
    }

    /** Stops the fake provider. */
    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    /** The text of the model's answer is returned. */
    @Test
    void returnsTheAnswerText() {
        respondWithAnswer("A set with an operation.");

        String answer = client.complete(MESSAGES, false);

        assertEquals("A set with an operation.", answer);
    }

    /** The request goes to the chat endpoint with the key, the model and the messages. */
    @Test
    void sendsTheSettingsAndMessages() {
        respondWithAnswer("ok");

        client.complete(MESSAGES, false);

        RecordedRequest request = requests.get(0);
        assertEquals("/v1/chat/completions", request.path());
        assertEquals("Bearer test-key", request.authorization());
        assertTrue(request.body().contains("\"test-model\""));
        assertTrue(request.body().contains("What is a group?"));
        assertFalse(request.body().contains("json_object"));
    }

    /** JSON mode is asked for when JSON output is wanted. */
    @Test
    void asksForJsonMode() {
        respondWithAnswer("{}");

        client.complete(MESSAGES, true);

        assertTrue(requests.get(0).body().contains("json_object"));
    }

    /** An answer with no text comes back as an empty string, for the gateway to deal with. */
    @Test
    void returnsEmptyStringForAnAnswerWithoutText() {
        responses.add(new CannedResponse(200, completionJson("null")));

        assertEquals("", client.complete(MESSAGES, true));
    }

    /** With no settings saved, nothing is sent and the settings screen is requested. */
    @Test
    void failsWithMissingSettingsWhenNoneAreSaved() {
        settings.saved = null;

        assertThrows(MissingSettingsException.class, () -> client.complete(MESSAGES, false));
        assertTrue(requests.isEmpty());
    }

    /** A blank API key counts as missing settings. */
    @Test
    void failsWithMissingSettingsWhenKeyIsBlank() {
        ProviderSettings current = settings.saved;
        settings.saved = new ProviderSettings(current.baseUrl(), current.modelName(), " ");

        assertThrows(MissingSettingsException.class, () -> client.complete(MESSAGES, false));
    }

    /** Settings that can't be read make the request fail. */
    @Test
    void failsWhenSettingsCantBeRead() {
        settings.failure = new RepositoryException("keyring locked", null);

        assertThrows(LLMException.class, () -> client.complete(MESSAGES, false));
    }

    /** A rejected API key makes the request fail. */
    @Test
    void failsWhenTheKeyIsRejected() {
        responses.add(new CannedResponse(401, errorJson("Invalid API key")));

        LLMException e = assertThrows(LLMException.class, () -> client.complete(MESSAGES, false));
        assertTrue(e.getMessage().contains("API key"));
    }

    /** A server error that goes away is retried by the SDK (N6). */
    @Test
    void retriesAServerError() {
        client = new OpenAiChatClient(settings, Duration.ofSeconds(5), 1);
        responses.add(new CannedResponse(500, errorJson("Server error")));
        respondWithAnswer("ok");

        String answer = client.complete(MESSAGES, false);

        assertEquals("ok", answer);
        assertEquals(2, requests.size());
    }

    /** A server error that doesn't go away makes the request fail. */
    @Test
    void failsWhenServerErrorPersists() {
        responses.add(new CannedResponse(500, errorJson("Server error")));

        assertThrows(LLMException.class, () -> client.complete(MESSAGES, false));
    }

    /** A provider that can't be reached makes the request fail. */
    @Test
    void failsWhenTheProviderCantBeReached() {
        server.stop(0);

        assertThrows(LLMException.class, () -> client.complete(MESSAGES, false));
    }

    /** New settings are used for the next request. */
    @Test
    void usesNewSettingsForTheNextRequest() {
        respondWithAnswer("first");
        respondWithAnswer("second");
        client.complete(MESSAGES, false);

        ProviderSettings current = settings.saved;
        settings.saved = new ProviderSettings(current.baseUrl(), "other-model", "other-key");
        client.complete(MESSAGES, false);

        RecordedRequest second = requests.get(1);
        assertEquals("Bearer other-key", second.authorization());
        assertTrue(second.body().contains("\"other-model\""));
    }

    // ----- fake provider -----

    /**
     * Queues a successful answer.
     *
     * @param text the answer's text
     */
    private void respondWithAnswer(String text) {
        String quoted = "\"" + text.replace("\"", "\\\"") + "\"";
        responses.add(new CannedResponse(200, completionJson(quoted)));
    }

    /**
     * Makes a chat completion response body.
     *
     * @param contentJson the message content, already as JSON (a quoted string or null)
     * @return the response body
     */
    private static String completionJson(String contentJson) {
        return """
                {"id": "chatcmpl-1", "object": "chat.completion", "created": 0, "model": "test-model",
                 "choices": [{"index": 0, "finish_reason": "stop", "logprobs": null,
                              "message": {"role": "assistant", "content": %s, "refusal": null}}]}
                """.formatted(contentJson);
    }

    /**
     * Makes an error response body.
     *
     * @param message the error message
     * @return the response body
     */
    private static String errorJson(String message) {
        return "{\"error\": {\"message\": \"" + message + "\", \"type\": \"error\"}}";
    }

    /**
     * Records the request and sends the next canned response.
     *
     * @param exchange the HTTP exchange
     * @throws IOException if the exchange fails
     */
    private void handle(HttpExchange exchange) throws IOException {
        String body;
        try (InputStream in = exchange.getRequestBody()) {
            body = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        String path = exchange.getRequestURI().getPath();
        String authorization = exchange.getRequestHeaders().getFirst("Authorization");
        requests.add(new RecordedRequest(path, authorization, body));

        CannedResponse response = responses.poll();
        if (response == null) {
            response = new CannedResponse(500, errorJson("No canned response"));
        }
        byte[] bytes = response.body().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(response.status(), bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    /**
     * A response the fake provider sends.
     *
     * @param status the HTTP status
     * @param body   the JSON body
     */
    private record CannedResponse(int status, String body) {
    }

    /**
     * A request the fake provider received.
     *
     * @param path          the URL path
     * @param authorization the Authorization header
     * @param body          the JSON body
     */
    private record RecordedRequest(String path, String authorization, String body) {
    }

    /** Settings kept in memory instead of the keyring. */
    private static final class InMemorySettings implements SettingsGateway {
        /** Settings saved by the client, if any. */
        private ProviderSettings saved;
        /** Thrown by the settings, if set. */
        private RuntimeException failure;

        /**
         * Creates the settings.
         *
         * @param saved the settings to return
         */
        InMemorySettings(ProviderSettings saved) {
            this.saved = saved;
        }

        @Override
        public void saveSettings(ProviderSettings settings) {
            saved = settings;
        }

        @Override
        public Optional<ProviderSettings> loadSettings() {
            if (failure != null) {
                throw failure;
            }
            return Optional.ofNullable(saved);
        }
    }
}
