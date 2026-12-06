package interface_adapter.regenerate_overview;

import use_case.regenerate_overview.RegenerateOverviewInputBoundary;
import use_case.regenerate_overview.RegenerateOverviewInputData;

/** Controller of use case UC-4: regenerates a node's overview. */
public class RegenerateOverviewController {

    /** The use case this controller runs. */
    private final RegenerateOverviewInputBoundary interactor;

    /**
     * Creates the controller.
     *
     * @param interactor the input boundary of UC-4 to call
     */
    public RegenerateOverviewController(RegenerateOverviewInputBoundary interactor) {
        this.interactor = interactor;
    }

    /**
     * Regenerates a node's overview.
     *
     * @param nodeId the id of the node whose overview to regenerate
     */
    public void execute(String nodeId) {
        interactor.execute(new RegenerateOverviewInputData(nodeId));
    }
}
