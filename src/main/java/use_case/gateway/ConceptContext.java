package use_case.gateway;

import java.util.List;

// use_case/gateway/ConceptContext.java — the data
public record ConceptContext(String title,
        String overview,
        List<String> relatedTitles) {
}