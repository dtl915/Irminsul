package interface_adapter.open_conversation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import use_case.open_conversation.OpenConversationInputData;

class OpenConversationControllerTest {

    @Test
    void executePassesNodeIdToInteractor() {
        List<OpenConversationInputData> received = new ArrayList<>();
        OpenConversationController controller = new OpenConversationController(received::add);

        controller.execute("n1");

        assertEquals(List.of(new OpenConversationInputData("n1")), received);
    }
}
