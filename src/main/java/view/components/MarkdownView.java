package view.components;

import java.net.URL;
import java.util.List;

import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.web.WebView;

/**
 * A WebView that shows Markdown with LaTeX maths. The Markdown is turned into
 * HTML in Java ({@link MarkdownRenderer}); the maths is then drawn in the page
 * by KaTeX, set up as the LLM gateway's prompts expect:
 * <ul>
 * <li>KaTeX, its mhchem extension (for chemistry such as {@code $\ce{H2O}$})
 * and auto-render are bundled under {@value #KATEX_DIR}, so nothing is loaded
 * from the network; they load in that order;</li>
 * <li>auto-render looks for {@code $$…$$} before {@code $…$}, with
 * {@code throwOnError: false}, so invalid LaTeX stays as text;</li>
 * <li>it runs on the maths elements only, so a dollar sign elsewhere in the
 * text is never read as maths.</li>
 * </ul>
 * Links are shown but don't navigate.
 */
public class MarkdownView extends StackPane {

    /** Where KaTeX 0.18.11 is bundled, from its npm release's dist folder. */
    static final String KATEX_DIR = "/view/web/katex/";
    /** KaTeX, then mhchem, then auto-render: each needs the one before. */
    private static final List<String> KATEX_SCRIPTS = List.of(
            "katex.min.js", "contrib/mhchem.min.js", "contrib/auto-render.min.js");
    /** The stylesheet every Markdown view uses. */
    private static final String BASE_STYLESHEET = "/view/web/markdown.css";

    /** Shows the HTML. */
    private final WebView web = new WebView();
    /** A stylesheet added after the base one, or null. */
    private final String extraStylesheet;
    /** Whether to scroll to the end once the page has loaded. */
    private boolean scrollToEnd;

    /** Creates an empty view with the base styles. */
    public MarkdownView() {
        this(null);
    }

    /**
     * Creates an empty view with the base styles and one more stylesheet.
     *
     * @param extraStylesheet a classpath resource, such as "/view/web/conversation.css", or null
     */
    public MarkdownView(String extraStylesheet) {
        this.extraStylesheet = extraStylesheet;
        getStyleClass().add("markdown-view");
        web.setContextMenuEnabled(false);
        web.setPageFill(Color.TRANSPARENT);
        getChildren().add(web);
    }

    /**
     * Shows Markdown with maths.
     *
     * @param markdown the text to show
     */
    public void showMarkdown(String markdown) {
        showHtml("<div class=\"markdown\">" + MarkdownRenderer.toHtml(markdown) + "</div>");
    }

    /**
     * Shows an HTML fragment that may contain maths elements from
     * {@link MarkdownRenderer}, for pages built from several pieces.
     *
     * @param bodyHtml the content of the page's body
     */
    public void showHtml(String bodyHtml) {
        web.getEngine().loadContent(page(bodyHtml));
    }

    /**
     * Sets whether the page scrolls to its end after each update, as a
     * conversation does.
     *
     * @param scrollToEnd true to scroll to the end
     */
    public void setScrollToEnd(boolean scrollToEnd) {
        this.scrollToEnd = scrollToEnd;
    }

    /**
     * Builds the whole page around a fragment.
     *
     * @param bodyHtml the content of the body
     * @return the page
     */
    private String page(String bodyHtml) {
        StringBuilder html = new StringBuilder("<!DOCTYPE html><html><head><meta charset=\"utf-8\">");
        appendStylesheet(html, KATEX_DIR + "katex.min.css");
        appendStylesheet(html, BASE_STYLESHEET);
        if (extraStylesheet != null) {
            appendStylesheet(html, extraStylesheet);
        }
        html.append("</head><body>").append(bodyHtml);
        for (String script : KATEX_SCRIPTS) {
            URL url = MarkdownView.class.getResource(KATEX_DIR + script);
            if (url != null) {
                html.append("<script src=\"").append(url.toExternalForm()).append("\"></script>");
            }
        }
        html.append("<script>")
                .append("function irminsulRenderMaths() {")
                .append("  if (typeof renderMathInElement === 'undefined') { return; }")
                .append("  var options = { delimiters: [")
                .append("      { left: '$$', right: '$$', display: true },")
                .append("      { left: '$', right: '$', display: false } ],")
                .append("    throwOnError: false };")
                .append("  var maths = document.querySelectorAll('.math');")
                .append("  for (var i = 0; i < maths.length; i++) {")
                .append("    try { renderMathInElement(maths[i], options); } catch (e) { }")
                .append("  }")
                .append("}")
                .append("irminsulRenderMaths();")
                .append("document.addEventListener('click', function (e) {")
                .append("  if (e.target.closest && e.target.closest('a')) { e.preventDefault(); }")
                .append("});");
        if (scrollToEnd) {
            html.append("function irminsulScrollToEnd() { window.scrollTo(0, document.body.scrollHeight); }")
                    .append("irminsulScrollToEnd();")
                    .append("window.addEventListener('load', irminsulScrollToEnd);");
        }
        html.append("</script></body></html>");
        return html.toString();
    }

    /**
     * Links a stylesheet from the classpath into the page, if it is found.
     *
     * @param html     the page being built
     * @param resource the stylesheet's classpath location
     */
    private static void appendStylesheet(StringBuilder html, String resource) {
        URL url = MarkdownView.class.getResource(resource);
        if (url != null) {
            html.append("<link rel=\"stylesheet\" href=\"").append(url.toExternalForm()).append("\">");
        }
    }
}
