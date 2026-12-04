package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Tests for {@link MarkdownCleaner}, which fixes the formatting rules the model sometimes breaks. */
class MarkdownCleanerTest {

    /** Text that already follows the rules is left as it is. */
    @Test
    void leavesGoodTextAlone() {
        String text = "A **bold** word, $x^2$ and\n\n$$\\sum_{i=1}^{n} i$$\n\n- a list";

        assertEquals(text, MarkdownCleaner.clean(text));
    }

    /** Inline math between \( \) is rewritten with single dollar signs. */
    @Test
    void rewritesInlineMath() {
        String cleaned = MarkdownCleaner.clean("An index \\(h(k)\\in\\{0,\\dots,m-1\\}\\) per key.");

        assertEquals("An index $h(k)\\in\\{0,\\dots,m-1\\}$ per key.", cleaned);
    }

    /** Display math between \[ \], even over several lines, is rewritten with double dollar signs. */
    @Test
    void rewritesDisplayMath() {
        String cleaned = MarkdownCleaner.clean("So\n\\[\na^2+b^2=c^2\n\\]\nholds.");

        assertEquals("So\n$$\na^2+b^2=c^2\n$$\nholds.", cleaned);
    }

    /** Headings of any level become bold lines. */
    @Test
    void turnsHeadingsIntoBoldLines() {
        String cleaned = MarkdownCleaner.clean("## A tiny network\n\nText.\n### Step 1 ###\nMore.");

        assertEquals("**A tiny network**\n\nText.\n**Step 1**\nMore.", cleaned);
    }

    /** A # that isn't followed by a space, such as in C#, isn't a heading. */
    @Test
    void leavesHashesThatAreNotHeadings() {
        String text = "#hashtag and C# are not headings.";

        assertEquals(text, MarkdownCleaner.clean(text));
    }

    /** Fenced code is left alone, so Python comments and \( in code survive. */
    @Test
    void leavesFencedCodeAlone() {
        String code = "```python\n# a comment\nprint(\"\\(x\\)\")\n```";
        String text = "## Example\n" + code + "\nwith \\(x\\).";

        String cleaned = MarkdownCleaner.clean(text);

        assertEquals("**Example**\n" + code + "\nwith $x$.", cleaned);
    }
}
