package use_case.share;

import entity.Topic;
import use_case.gateway.ConceptContext;

// use_case/context/ContextBuilder.java — the strategy
public interface ContextBuilder {
    ConceptContext build(Topic topic, String nodeId);
}