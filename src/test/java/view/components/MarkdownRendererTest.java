package view.components;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Tests for {@link MarkdownRenderer}: Markdown becomes HTML and maths survives it intact. */
class MarkdownRendererTest {

    /** Ordinary Markdown is converted. */
    @Test
    void convertsMarkdown() {
        String html = MarkdownRenderer.toHtml("**Structure:** an input layer.\n\n1. one\n2. two");

        assertTrue(html.contains("<strong>Structure:</strong>"), html);
        assertTrue(html.contains("<ol>"), html);
    }

    /** Underscores and stars inside inline maths are not read as emphasis. */
    @Test
    void keepsInlineMathsIntact() {
        String html = MarkdownRenderer.toHtml("each $w_i x_i$ and $a*b*c$ term");

        assertTrue(html.contains("<span class=\"math\">$w_i x_i$</span>"), html);
        assertTrue(html.contains("<span class=\"math\">$a*b*c$</span>"), html);
        assertFalse(html.contains("<em>"), html);
    }

    /** Display maths keeps its backslashes and delimiters and is marked for display. */
    @Test
    void keepsDisplayMathsIntact() {
        String html = MarkdownRenderer.toHtml("$$\\frac{\\partial L}{\\partial w_{ij}} = \\sum_i x_i$$");

        assertTrue(html.contains("<span class=\"math math-display\">"
                + "$$\\frac{\\partial L}{\\partial w_{ij}} = \\sum_i x_i$$</span>"), html);
    }

    /** Only dollar delimiters are maths; the gateway converts the bracket forms. */
    @Test
    void readsOnlyDollarDelimiters() {
        String html = MarkdownRenderer.toHtml("inline \\(x^2\\) then\n\n\\[y = \\sigma(z)\\]");

        assertFalse(html.contains("class=\"math"), html);
    }

    /** An escaped dollar, as the gateway writes ordinary dollars, is plain text. */
    @Test
    void leavesEscapedDollarsAlone() {
        String html = MarkdownRenderer.toHtml("It costs \\$5 and \\$10, so $x$ is cheap.");

        assertTrue(html.contains("It costs $5 and $10, so <span class=\"math\">$x$</span> is cheap."), html);
    }

    /** Chemistry in mhchem syntax is maths, for KaTeX's mhchem extension. */
    @Test
    void keepsChemistryIntact() {
        String html = MarkdownRenderer.toHtml("Water is $\\ce{H2O}$.");

        assertTrue(html.contains("<span class=\"math\">$\\ce{H2O}$</span>"), html);
    }

    /** Amounts of money are not maths. */
    @Test
    void leavesAmountsAlone() {
        String html = MarkdownRenderer.toHtml("It costs $5 and $10 a month.");

        assertFalse(html.contains("class=\"math"), html);
        assertTrue(html.contains("$5 and $10"), html);
    }

    /** A dollar sign inside code is code, not maths. */
    @Test
    void leavesCodeAlone() {
        String html = MarkdownRenderer.toHtml("Use `$x$` literally.\n\n```\necho $HOME $PATH\n```");

        assertFalse(html.contains("class=\"math"), html);
        assertTrue(html.contains("<code>$x$</code>"), html);
        assertTrue(html.contains("echo $HOME $PATH"), html);
    }

    /** HTML in the input, and in maths, is escaped. */
    @Test
    void escapesHtml() {
        String html = MarkdownRenderer.toHtml("<script>alert(1)</script> and $a<b$");

        assertFalse(html.contains("<script>"), html);
        assertTrue(html.contains("&lt;script&gt;"), html);
        assertTrue(html.contains(">$a&lt;b$</span>"), html);
    }

    /** Tables are converted. */
    @Test
    void convertsTables() {
        String html = MarkdownRenderer.toHtml("| a | b |\n|---|---|\n| 1 | 2 |");

        assertTrue(html.contains("<table>"), html);
        assertTrue(html.contains("<td>1</td>"), html);
    }

    /** The prompt team's inline example: both expressions are maths, subscripts intact. */
    @Test
    void promptExampleInline() {
        String html = MarkdownRenderer.toHtml("The identity satisfies $e \\cdot a = a$ for all $a_1, a_2$.");

        assertTrue(html.contains(">$e \\cdot a = a$</span>"), html);
        assertTrue(html.contains(">$a_1, a_2$</span>"), html);
        assertFalse(html.contains("<em>"), html);
    }

    /** The prompt team's display example: the matrix keeps its {@code \\} row breaks and its {@code &}s. */
    @Test
    void promptExampleMatrix() {
        String html = MarkdownRenderer.toHtml("$$\\begin{pmatrix} 1 & 0 \\\\ 0 & 1 \\end{pmatrix}$$");

        assertTrue(html.contains("<span class=\"math math-display\">"
                + "$$\\begin{pmatrix} 1 &amp; 0 \\\\ 0 &amp; 1 \\end{pmatrix}$$</span>"), html);
    }

    /**
     * The prompt team's invalid example is still handed to auto-render as maths,
     * which (with throwOnError false) leaves it as its source text.
     */
    @Test
    void promptExampleInvalidMathsIsPassedOnUnchanged() {
        String html = MarkdownRenderer.toHtml("$\\frac{1}{$");

        assertTrue(html.contains("<span class=\"math\">$\\frac{1}{$</span>"), html);
    }

    /** No text gives no HTML. */
    @Test
    void handlesEmptyInput() {
        assertEquals("", MarkdownRenderer.toHtml(null));
        assertEquals("", MarkdownRenderer.toHtml(""));
    }
}
