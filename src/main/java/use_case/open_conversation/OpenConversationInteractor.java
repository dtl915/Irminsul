package use_case.open_conversation;

import java.util.List;

import entity.Message;
import entity.Conversation;
import use_case.exceptions.RepositoryException;
import use_case.gateway.ConversationRepository;
import use_case.share.ConversationDto;
import use_case.share.MessageDto;

public final class OpenConversationInteractor implements OpenConversationInputBoundary {

    /** Where the conversation is read from. */
    private final ConversationRepository conversationRepo;
    /** Where the results are sent. */
    private final OpenConversationOutputBoundary presenter;

    /**
     * Creates the interactor.
     *
     * @param conversationRepo where conversations are stored
     * @param presenter        where results are sent
     */
    public OpenConversationInteractor(ConversationRepository conversationRepo,
            OpenConversationOutputBoundary presenter) {
        this.conversationRepo = conversationRepo;
        this.presenter = presenter;
    }

    @Override
    public void execute(OpenConversationInputData inputData) {
        Conversation conversation;
        try {
            conversation = conversationRepo.loadConversation(inputData.nodeId());
        } catch (RepositoryException e) {
            presenter.prepareFailView("Couldn't load the conversation");
            return;
        }

        List<Message> messages = conversation.getMessages();
        List<MessageDto> messageDtos = messages.stream().map((message) -> MessageDto.from(message)).toList();

        ConversationDto conversationDto = new ConversationDto(conversation.getNodeId(), messageDtos);

        presenter.prepareSuccessView(new OpenConversationOutputData(conversationDto));
    }
}
