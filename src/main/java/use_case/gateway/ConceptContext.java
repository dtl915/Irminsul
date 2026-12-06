package use_case.gateway;

import java.util.List;

/**
 * Context passed to the LLM.
 *
 * @param title         the concept's title
 * @param overview      the concept's overview
 * @param relatedTitles the titles of related nodes (such as its child nodes)
 */
public record ConceptContext(String title,
                String overview,
                List<String> relatedTitles) {
}
