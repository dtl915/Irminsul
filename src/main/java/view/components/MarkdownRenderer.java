package view.components;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.commonmark.Extension;
import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;

/**
 * Turns Markdown with LaTeX maths into HTML. Maths is written as {@code $…$}
 * inline and {@code $$…$$} on its own, the only two forms the LLM gateway's
 * prompts produce. Each expression is set aside before the Markdown is
 * converted, so that Markdown can't read {@code _}, {@code *} or
 * {@code \\} inside it, and comes back, delimiters included and with
 * {@code < > &} escaped, inside a {@code span} element of class {@code math} that
 * KaTeX's auto-render draws in the page. A {@code $} inside code, or one that
 * looks like an amount such as "$5", is left alone. Raw HTML in the input is
 * escaped, never passed through.
 */
public final class MarkdownRenderer {

    /** Code first, so maths inside code is left alone; then {@code $$…$$} before {@code $…$}. */
    private static final Pattern CODE_OR_MATH = Pattern.compile(
            "(?s)(```.*?```|~~~.*?~~~)"
                    + "|(`[^`\\n]+`)"
                    + "|(\\$\\$.+?\\$\\$)"
                    + "|((?<![\\\\$\\w])\\$(?![\\s$])[^$\\n]+?(?<![\\s\\\\])\\$(?![\\w$]))");
    /** The group that matches a fenced code block. */
    private static final int FENCED_CODE = 1;
    /** The group that matches inline code. */
    private static final int INLINE_CODE = 2;
    /** The group that matches display maths. */
    private static final int DISPLAY = 3;

    /** Stands in for a maths expression while the Markdown is converted; letters and digits only. */
    private static final String TOKEN_START = "IRMINSULMATH";
    /** Ends the placeholder that stands for one maths expression. */
    private static final String TOKEN_END = "X";

    /** The Markdown extensions used: tables. */
    private static final List<Extension> EXTENSIONS = List.of(TablesExtension.create());
    /** Reads Markdown. */
    private static final Parser PARSER = Parser.builder().extensions(EXTENSIONS).build();
    /** Writes HTML, escaping any raw HTML. */
    private static final HtmlRenderer HTML = HtmlRenderer.builder()
            .extensions(EXTENSIONS)
            .escapeHtml(true)
            .sanitizeUrls(true)
            .build();

    private MarkdownRenderer() {
    }

    /**
     * Converts Markdown with maths into an HTML fragment.
     *
     * @param markdown the text, possibly null
     * @return the HTML, without {@code <html>} or {@code <body>}
     */
    public static String toHtml(String markdown) {
        if (markdown == null || markdown.isEmpty()) {
            return "";
        }
        List<String> maths = new ArrayList<>();
        String withTokens = setMathsAside(markdown, maths);
        String html = HTML.render(PARSER.parse(withTokens));
        return putMathsBack(html, maths);
    }

    /**
     * Escapes text for use inside HTML.
     *
     * @param text the text, possibly null
     * @return the escaped text; empty for null
     */
    public static String escape(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder out = new StringBuilder(text.length());
        for (char c : text.toCharArray()) {
            switch (c) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append("&quot;");
                case '\'' -> out.append("&#39;");
                default -> out.append(c);
            }
        }
        return out.toString();
    }

    /**
     * Replaces each maths expression with a token, keeping code as it is.
     *
     * @param markdown the text
     * @param maths    receives each expression as an HTML element, in order
     * @return the text with tokens in place of the maths
     */
    private static String setMathsAside(String markdown, List<String> maths) {
        Matcher matcher = CODE_OR_MATH.matcher(markdown);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String replacement;
            if (matcher.group(FENCED_CODE) != null || matcher.group(INLINE_CODE) != null) {
                replacement = matcher.group();
            } else {
                replacement = TOKEN_START + maths.size() + TOKEN_END;
                maths.add(mathElement(matcher.group(), matcher.group(DISPLAY) != null));
            }
            matcher.appendReplacement(out, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    /**
     * Puts each maths element back where its token is.
     *
     * @param html  the converted HTML, with tokens
     * @param maths the maths elements, in token order
     * @return the HTML with maths elements
     */
    private static String putMathsBack(String html, List<String> maths) {
        String result = html;
        for (int i = maths.size() - 1; i >= 0; i--) {
            result = result.replace(TOKEN_START + i + TOKEN_END, maths.get(i));
        }
        return result;
    }

    /**
     * Wraps one expression for auto-render, keeping its delimiters.
     *
     * @param math    the expression with its delimiters, such as {@code $x^2$}
     * @param display true for {@code $$…$$}
     * @return the element
     */
    private static String mathElement(String math, boolean display) {
        String cssClass = display ? "math math-display" : "math";
        return "<span class=\"" + cssClass + "\">" + escapeMath(math) + "</span>";
    }

    /**
     * Escapes {@code < > &} only, as the prompt team's KaTeX setup asks:
     * quotes stay as they are, since the maths is element text.
     *
     * @param math the expression
     * @return the escaped expression
     */
    private static String escapeMath(String math) {
        return math.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
