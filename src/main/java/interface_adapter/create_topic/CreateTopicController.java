package interface_adapter.create_topic;

import use_case.create_topic.CreateTopicInputBoundary;
import use_case.create_topic.CreateTopicInputData;

/** Controller of use case UC-1: creates a new topic from a root concept title. */
public class CreateTopicController {
    /** The use case this controller runs. */
    private final CreateTopicInputBoundary interactor;

    /**
     * Creates the controller.
     *
     * @param interactor the input boundary of UC-1 to call
     */
    public CreateTopicController(CreateTopicInputBoundary interactor) {
        this.interactor = interactor;
    }

    /**
     * Creates a new topic.
     *
     * @param title the root concept title the user typed
     */
    public void execute(String title) {
        interactor.execute(new CreateTopicInputData(title));
    }
}
