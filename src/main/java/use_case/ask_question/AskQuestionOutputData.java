package use_case.ask_question;

import use_case.share.MessageDto;

public record AskQuestionOutputData(String nodeId, MessageDto question, MessageDto answer) {

}
