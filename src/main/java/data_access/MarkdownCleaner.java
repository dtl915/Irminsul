package data_access;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Brings the model's markdown into the form the view renders, for the few
 * rules the model sometimes breaks even though the prompt states them:
 * <ul>
 *   <li>math between {@code \( \)} or {@code \[ \]} is rewritten with
 *       {@code $ $} or {@code $$ $$}, the only delimiters the view's KaTeX
 *       setup reads (commonmark would also drop the backslashes);</li>
 *   <li>headings become bold lines, since the view already shows the title
 *       and headings look too large in a chat bubble.</li>
 * </ul>
 * Text inside fenced code blocks is left alone, since a line starting with
 * {@code #} there is code, such as a Python comment.
 */
final class MarkdownCleaner {

    /** Opens and closes a Markdown code block. */
    private static final String FENCE = "```";
    /** Inline LaTeX maths, \( ... \). */
    private static final Pattern INLINE_MATH = Pattern.compile("\\\\\\((.+?)\\\\\\)", Pattern.DOTALL);
    /** Display LaTeX maths, \[ ... \]. */
    private static final Pattern DISPLAY_MATH = Pattern.compile("\\\\\\[(.+?)\\\\\\]", Pattern.DOTALL);
    /** An ATX Markdown heading, with its text as group 1. */
    private static final Pattern HEADING = Pattern.compile("^\\s{0,3}#{1,6}\\s+(.*?)\\s*#*\\s*$");

    private MarkdownCleaner() {
    }

    /**
     * Cleans up the model's markdown.
     *
     * @param markdown the model's text
     * @return the same text with {@code $} math delimiters and no headings
     */
    static String clean(String markdown) {
        List<String> parts = splitAtFences(markdown);
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < parts.size(); i++) {
            String part = parts.get(i);
            boolean insideCode = i % 2 == 1;
            if (insideCode) {
                result.append(part);
            } else {
                result.append(cleanProse(part));
            }
        }
        return result.toString();
    }

    /**
     * Splits the text at code fences. Even-numbered parts are prose; odd ones
     * are fenced code, fences included.
     *
     * @param markdown the text
     * @return the parts, in order
     */
    private static List<String> splitAtFences(String markdown) {
        List<String> parts = new ArrayList<>();
        int start = 0;
        while (true) {
            int open = markdown.indexOf(FENCE, start);
            if (open < 0) {
                break;
            }
            int close = markdown.indexOf(FENCE, open + FENCE.length());
            if (close < 0) {
                break;
            }
            int end = close + FENCE.length();
            parts.add(markdown.substring(start, open));
            parts.add(markdown.substring(open, end));
            start = end;
        }
        parts.add(markdown.substring(start));
        return parts;
    }

    /**
     * Cleans up prose outside code blocks.
     *
     * @param prose the text
     * @return the text with {@code $} math delimiters and headings made bold
     */
    private static String cleanProse(String prose) {
        String text = replaceMath(prose, DISPLAY_MATH, "$$");
        text = replaceMath(text, INLINE_MATH, "$");
        return boldHeadings(text);
    }

    /**
     * Rewrites math between one kind of delimiter with another.
     *
     * @param text      the text
     * @param pattern   matches the old delimiters, with the math as group 1
     * @param delimiter the new delimiter, used on both sides
     * @return the rewritten text
     */
    private static String replaceMath(String text, Pattern pattern, String delimiter) {
        Matcher matcher = pattern.matcher(text);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String math = delimiter + matcher.group(1) + delimiter;
            matcher.appendReplacement(result, Matcher.quoteReplacement(math));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    /**
     * Turns every heading line into a bold line.
     *
     * @param text the text
     * @return the text without headings
     */
    private static String boldHeadings(String text) {
        String[] lines = text.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            Matcher heading = HEADING.matcher(lines[i]);
            if (heading.matches() && !heading.group(1).isEmpty()) {
                lines[i] = "**" + heading.group(1) + "**";
            }
        }
        return String.join("\n", lines);
    }
}
