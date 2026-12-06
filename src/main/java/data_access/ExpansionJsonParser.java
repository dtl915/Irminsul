package data_access;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import use_case.gateway.ExpansionResult;

/**
 * Reads an expansion from the JSON object the model returns in JSON mode:
 *
 * <pre>
 * {"overview": "...", "prerequisites": ["...", ...], "children": ["...", ...]}
 * </pre>
 *
 * <p>A missing list counts as empty, since a leaf has no children (UC-2 3b).
 * An entry of a list may also be an object with a {@code "title"} or
 * {@code "name"}, which some models write instead of a plain string.
 * The answer is rejected, so that the gateway can ask again (N6), if it
 * isn't a JSON object with a non-blank overview, if neither list is there
 * at all (the model likely used other key names), or if a list has entries
 * but none of them is a title.
 */
final class ExpansionJsonParser {

    /** Key of the overview, in markdown. */
    static final String OVERVIEW = "overview";
    /** Key of the list of prerequisite titles. */
    static final String PREREQUISITES = "prerequisites";
    /** Key of the list of child titles. */
    static final String CHILDREN = "children";
    /**
     * A paragraph break written with one escape too many: the characters
     * backslash, n, backslash, n, which a model sometimes puts in a JSON
     * string instead of two newlines. A single backslash-n is left alone,
     * since it may begin a LaTeX command such as {@code \neq}.
     */
    private static final String ESCAPED_PARAGRAPH_BREAK = "\\n\\n";

    /** Keys under which an entry written as an object may hold its title. */
    private static final List<String> TITLE_KEYS = List.of("title", "name");

    /** Reads the LLM's JSON answers. */
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private ExpansionJsonParser() {
    }

    /**
     * Parses the model's answer.
     *
     * @param content the text of the answer
     * @return the expansion; titles are as the model wrote them, possibly blank
     * @throws InvalidAnswerException if the answer is not a JSON object with an
     *                                overview, or a list is not a list
     */
    static ExpansionResult parse(String content) throws InvalidAnswerException {
        JsonNode root = readObject(content);

        JsonNode overviewNode = root.path(OVERVIEW);
        if (!overviewNode.isTextual() || overviewNode.asText().isBlank()) {
            throw new InvalidAnswerException("The answer has no overview");
        }

        boolean hasPrereqs = root.has(PREREQUISITES);
        boolean hasChildren = root.has(CHILDREN);
        if (!hasPrereqs && !hasChildren) {
            throw new InvalidAnswerException("The answer has neither \"" + PREREQUISITES
                    + "\" nor \"" + CHILDREN + "\"");
        }

        String overview = withParagraphBreaks(overviewNode.asText()).strip();
        List<String> prereqs = titlesAt(root, PREREQUISITES);
        List<String> children = titlesAt(root, CHILDREN);
        return new ExpansionResult(overview, prereqs, children);
    }

    /**
     * Writes an expansion as the JSON object the model is asked for, so that
     * the model can be shown its own earlier answer.
     *
     * @param expansion the expansion
     * @return the JSON text
     */
    static String toJson(ExpansionResult expansion) {
        ObjectNode root = MAPPER.createObjectNode();
        root.put(OVERVIEW, expansion.overview());
        ArrayNode prereqs = root.putArray(PREREQUISITES);
        for (String title : expansion.prereqs()) {
            prereqs.add(title);
        }
        ArrayNode children = root.putArray(CHILDREN);
        for (String title : expansion.children()) {
            children.add(title);
        }
        return root.toString();
    }

    /**
     * Reads the answer as a JSON object. Some providers wrap JSON in a
     * markdown code block even in JSON mode, so the fence is removed first.
     *
     * @param content the text of the answer
     * @return the JSON object
     * @throws InvalidAnswerException if the text is not a JSON object
     */
    private static JsonNode readObject(String content) throws InvalidAnswerException {
        String json = withoutCodeFence(content);
        if (json.isEmpty()) {
            throw new InvalidAnswerException("The answer is empty");
        }

        JsonNode root;
        try {
            root = MAPPER.readTree(json);
        } catch (JsonProcessingException e) {
            throw new InvalidAnswerException("The answer is not valid JSON");
        }
        if (root == null || !root.isObject()) {
            throw new InvalidAnswerException("The answer is not a JSON object");
        }
        return root;
    }

    /**
     * Turns paragraph breaks written as {@link #ESCAPED_PARAGRAPH_BREAK} into
     * real ones.
     *
     * @param text the overview as the model wrote it
     * @return the overview with real paragraph breaks
     */
    private static String withParagraphBreaks(String text) {
        return text.replace(ESCAPED_PARAGRAPH_BREAK, "\n\n");
    }

    /**
     * Reads a list of titles. An entry is either a string or an object with a
     * title under one of {@link #TITLE_KEYS}; other entries are skipped.
     *
     * @param root the JSON object
     * @param key  the key of the list
     * @return the titles, or an empty list if the key is missing or null
     * @throws InvalidAnswerException if the value is there but is not a list,
     *                                or has entries but none of them is a title
     */
    private static List<String> titlesAt(JsonNode root, String key) throws InvalidAnswerException {
        JsonNode list = root.path(key);
        if (list.isMissingNode() || list.isNull()) {
            return List.of();
        }
        if (!list.isArray()) {
            throw new InvalidAnswerException("\"" + key + "\" is not a list");
        }

        List<String> titles = new ArrayList<>();
        for (JsonNode entry : list) {
            String title = titleOf(entry);
            if (title != null) {
                titles.add(title);
            }
        }
        if (titles.isEmpty() && !list.isEmpty()) {
            throw new InvalidAnswerException("\"" + key + "\" has no usable titles");
        }
        return titles;
    }

    /**
     * Reads the title of one entry of a list.
     *
     * @param entry the entry
     * @return the title, or null if the entry has none
     */
    private static String titleOf(JsonNode entry) {
        if (entry.isTextual()) {
            return entry.asText();
        }
        if (!entry.isObject()) {
            return null;
        }
        for (String key : TITLE_KEYS) {
            JsonNode title = entry.path(key);
            if (title.isTextual()) {
                return title.asText();
            }
        }
        return null;
    }

    /**
     * Removes a markdown code fence around the text, such as {@code ```json ... ```}.
     *
     * @param content the text, possibly null
     * @return the text inside the fence, stripped; or the stripped text if
     *         there is no fence
     */
    static String withoutCodeFence(String content) {
        if (content == null) {
            return "";
        }
        String text = content.strip();
        if (!text.startsWith("```")) {
            return text;
        }

        int firstLineEnd = text.indexOf('\n');
        int closingFence = text.lastIndexOf("```");
        if (firstLineEnd < 0 || closingFence <= firstLineEnd) {
            return text;
        }
        return text.substring(firstLineEnd + 1, closingFence).strip();
    }
}
