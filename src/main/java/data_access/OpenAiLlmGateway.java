package data_access;

import entity.Conversation;
import use_case.gateway.ConceptContext;
import use_case.gateway.ExpansionResult;
import use_case.gateway.LLMGateway;

public class OpenAiLlmGateway implements LLMGateway {

    @Override
    public ExpansionResult expand(ConceptContext context) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public ExpansionResult reExpand(ConceptContext context, ExpansionResult previousResult) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public String regenerate(ConceptContext context) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public String askQuestion(ConceptContext context, Conversation conversation, String question) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

}
