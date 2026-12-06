package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import use_case.gateway.ExpansionResult;

/** Tests for {@link ExpansionJsonParser}, which reads the model's JSON expansions. */
class ExpansionJsonParserTest {

    /** A full answer is read into an expansion, with the overview stripped. */
    @Test
    void readsAFullAnswer() throws InvalidAnswerException {
        String json = """
                {"overview": "  An overview \\n", "prerequisites": ["Sets"], "children": ["A", "B"]}""";

        ExpansionResult result = ExpansionJsonParser.parse(json);

        assertEquals("An overview", result.overview());
        assertEquals(List.of("Sets"), result.prereqs());
        assertEquals(List.of("A", "B"), result.children());
    }

    /** Paragraph breaks escaped once too often are turned back into real ones; a LaTeX \\neq is kept. */
    @Test
    void fixesParagraphBreaksEscapedTwice() throws InvalidAnswerException {
        String json = "{\"overview\": \"First.\\\\n\\\\nSecond, $a \\\\neq b$.\", \"children\": []}";

        ExpansionResult result = ExpansionJsonParser.parse(json);

        assertEquals("First.\n\nSecond, $a \\neq b$.", result.overview());
    }

    /** Missing or null lists are empty: the node is a leaf (UC-2 3b). */
    @Test
    void treatsMissingAndNullListsAsEmpty() throws InvalidAnswerException {
        ExpansionResult result = ExpansionJsonParser.parse("{\"overview\": \"O\", \"children\": null}");

        assertEquals(List.of(), result.prereqs());
        assertEquals(List.of(), result.children());
    }

    /** Entries that aren't titles are skipped. */
    @Test
    void skipsEntriesThatAreNotTitles() throws InvalidAnswerException {
        String json = "{\"overview\": \"O\", \"children\": [\"A\", 3, {}, \"B\"]}";
        ExpansionResult result = ExpansionJsonParser.parse(json);

        assertEquals(List.of("A", "B"), result.children());
    }

    /** Entries written as objects give their title or name. */
    @Test
    void readsTitlesFromObjects() throws InvalidAnswerException {
        String json = """
                {"overview": "O", "prerequisites": [{"title": "Sets"}],
                 "children": [{"name": "Priors", "why": "..."}, "Posteriors"]}""";

        ExpansionResult result = ExpansionJsonParser.parse(json);

        assertEquals(List.of("Sets"), result.prereqs());
        assertEquals(List.of("Priors", "Posteriors"), result.children());
    }

    /** An answer with neither list, likely using other key names, is rejected. */
    @Test
    void rejectsAnAnswerWithNeitherList() {
        String json = "{\"overview\": \"O\", \"prereqs\": [\"A\"], \"subconcepts\": [\"B\"]}";

        assertThrows(InvalidAnswerException.class, () -> ExpansionJsonParser.parse(json));
    }

    /** A list whose entries are all unusable is rejected rather than read as empty. */
    @Test
    void rejectsAListWithNoUsableTitles() {
        String json = "{\"overview\": \"O\", \"children\": [3, {\"id\": 1}]}";

        assertThrows(InvalidAnswerException.class, () -> ExpansionJsonParser.parse(json));
    }

    /** JSON wrapped in a markdown code block is still read. */
    @Test
    void readsJsonInsideACodeFence() throws InvalidAnswerException {
        String fenced = "```json\n{\"overview\": \"O\", \"children\": [\"A\"]}\n```";

        ExpansionResult result = ExpansionJsonParser.parse(fenced);

        assertEquals(List.of("A"), result.children());
    }

    /** An empty answer is rejected. */
    @Test
    void rejectsAnEmptyAnswer() {
        assertThrows(InvalidAnswerException.class, () -> ExpansionJsonParser.parse("  "));
        assertThrows(InvalidAnswerException.class, () -> ExpansionJsonParser.parse(null));
    }

    /** Text that isn't JSON is rejected. */
    @Test
    void rejectsText() {
        assertThrows(InvalidAnswerException.class, () -> ExpansionJsonParser.parse("Groups are sets."));
    }

    /** JSON that isn't an object is rejected. */
    @Test
    void rejectsAnArray() {
        assertThrows(InvalidAnswerException.class, () -> ExpansionJsonParser.parse("[\"A\"]"));
    }

    /** An answer with a blank or non-string overview is rejected. */
    @Test
    void rejectsAMissingOverview() {
        assertThrows(InvalidAnswerException.class, () -> ExpansionJsonParser.parse("{\"overview\": \" \"}"));
        assertThrows(InvalidAnswerException.class, () -> ExpansionJsonParser.parse("{\"overview\": 5}"));
        assertThrows(InvalidAnswerException.class, () -> ExpansionJsonParser.parse("{\"children\": []}"));
    }

    /** An explicit empty list is fine: a leaf has no children. */
    @Test
    void acceptsExplicitEmptyLists() throws InvalidAnswerException {
        String json = "{\"overview\": \"O\", \"prerequisites\": [], \"children\": []}";
        ExpansionResult result = ExpansionJsonParser.parse(json);

        assertEquals(List.of(), result.children());
    }

    /** A list given as something else, such as a string, is rejected. */
    @Test
    void rejectsAListThatIsNotAList() {
        String json = "{\"overview\": \"O\", \"children\": \"A, B\"}";

        assertThrows(InvalidAnswerException.class, () -> ExpansionJsonParser.parse(json));
    }
}
