package use_case.gateway;

import java.util.List;

public record ExpansionResult(String overview, List<String> prereqs, List<String> children) {

}
