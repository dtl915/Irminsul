package interface_adapter.create_topic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import use_case.create_topic.CreateTopicInputData;

/** Tests for {@link CreateTopicController}. */
class CreateTopicControllerTest {

    /** The controller wraps the title in input data and passes it to the interactor unchanged. */
    @Test
    void executePassesTitleToInteractor() {
        List<CreateTopicInputData> received = new ArrayList<>();
        CreateTopicController controller = new CreateTopicController(received::add);

        controller.execute(" Groups ");

        CreateTopicInputData expected = new CreateTopicInputData(" Groups ");
        assertEquals(List.of(expected), received);
    }
}
