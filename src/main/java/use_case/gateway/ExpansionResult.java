package use_case.gateway;

import java.util.Set;

public record ExpansionResult(String overview, Set<String> prereqs, Set<String> children) {

}
