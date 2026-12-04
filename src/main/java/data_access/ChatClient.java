package data_access;

import java.util.List;

import use_case.exceptions.LLMException;
import use_case.exceptions.MissingSettingsException;

/**
 * Sends one request to a chat model and returns the text of its answer.
 *
 * <p>An implementation retries briefly when the service is unreachable, times
 * out or is busy. It does not check what the answer says: an empty or
 * malformed answer is returned as is, and {@link OpenAiLlmGateway} decides
 * whether to ask again.
 */
public interface ChatClient {

    /**
     * Sends the messages to the model.
     *
     * @param messages   the messages, oldest first
     * @param jsonOutput true to ask the model for a JSON object (JSON mode)
     * @return the text of the answer, or an empty string if the answer had none
     * @throws LLMException             if the request still fails after retries
     * @throws MissingSettingsException if no provider is configured
     */
    String complete(List<ChatMessage> messages, boolean jsonOutput);
}
