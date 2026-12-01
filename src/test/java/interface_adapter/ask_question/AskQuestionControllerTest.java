package interface_adapter.ask_question;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import use_case.ask_question.AskQuestionInputData;

/** Tests for {@link AskQuestionController}. */
class AskQuestionControllerTest {

    /** The controller wraps the node id and question in input data and passes them to the interactor. */
    @Test
    void executePassesNodeIdAndQuestionToInteractor() {
        List<AskQuestionInputData> received = new ArrayList<>();
        AskQuestionController controller = new AskQuestionController(received::add);

        controller.execute("n1", "Why?");

        AskQuestionInputData expected = new AskQuestionInputData("n1", "Why?");
        assertEquals(List.of(expected), received);
    }
}
