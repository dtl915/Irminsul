package use_case.open_conversation;

import java.util.ArrayList;
import java.util.List;

import entity.Message;
import entity.Conversation;
import use_case.gateway.ConversationRepository;
import use_case.share.ConversationDto;
import use_case.share.MessageDto;

public class OpenConversationInteractor implements OpenConversationInputBoundary {

    private ConversationRepository conversationRepo;
    private OpenConversationOutputBoundary presenter;

    public OpenConversationInteractor(ConversationRepository conversationRepo,
            OpenConversationOutputBoundary presenter) {
        this.conversationRepo = conversationRepo;
        this.presenter = presenter;
    }

    @Override
    public void execute(OpenConversationInputData inputData) {
        Conversation conversation = conversationRepo.loadConversation(inputData.nodeId());
        List<Message> messages = conversation.getMessages();
        List<MessageDto> messageDtos = new ArrayList<>();

        for (Message message : messages) {
            messageDtos.add(new MessageDto(message.role().toString(), message.content(), message.timestamp()));
        }

        ConversationDto conversationDto = new ConversationDto(conversation.getNodeId(), messageDtos);

        presenter.prepareSuccessView(new OpenConversationOutputData(conversationDto));
    }
}
