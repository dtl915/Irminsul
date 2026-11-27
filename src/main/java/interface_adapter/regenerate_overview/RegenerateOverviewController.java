package interface_adapter.regenerate_overview;

import use_case.regenerate_overview.RegenerateOverviewInputBoundary;
import use_case.regenerate_overview.RegenerateOverviewInputData;

/** Controller of use case UC-4: regenerates a node's overview. */
public class RegenerateOverviewController {
    private final RegenerateOverviewInputBoundary interactor;

    public RegenerateOverviewController(RegenerateOverviewInputBoundary interactor) {
        this.interactor = interactor;
    }

    /**
     * Regenerates a node's overview.
     *
     * @param nodeId the id of the node
     */
    public void execute(String nodeId) {
        interactor.execute(new RegenerateOverviewInputData(nodeId));
    }
}
