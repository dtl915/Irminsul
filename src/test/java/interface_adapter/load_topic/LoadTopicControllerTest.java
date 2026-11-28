package interface_adapter.load_topic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import use_case.load_topic.LoadTopicInputData;

class LoadTopicControllerTest {

    @Test
    void passesTopicIdToInteractor() {
        LoadTopicInputData[] received = new LoadTopicInputData[1];
        LoadTopicController controller = new LoadTopicController(input -> received[0] = input);

        controller.execute("t1");

        assertEquals(new LoadTopicInputData("t1"), received[0]);
    }
}
