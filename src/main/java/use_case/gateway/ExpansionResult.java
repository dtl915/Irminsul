package use_case.gateway;

import java.util.List;

/**
 * The LLM's expansion of a concept.
 *
 * @param overview the concept's overview, in markdown
 * @param prereqs  titles of the prerequisite nodes
 * @param children titles of the child nodes
 */
public record ExpansionResult(String overview, List<String> prereqs, List<String> children) {

}
