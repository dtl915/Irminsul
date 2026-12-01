package interface_adapter.regenerate_overview;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import interface_adapter.view_model.ViewManagerModel;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import use_case.regenerate_overview.RegenerateOverviewOutputData;
import use_case.share.EdgeDto;
import use_case.share.NodeDto;
import use_case.share.TopicDto;

/** Tests that UC-4's presenter updates the detail panel, the graph and the current screen. */
class RegenerateOverviewPresenterTest {

    private static final NodeDto NODE = new NodeDto("n", "Groups", "old", "VISITED", true);
    private static final NodeDto CHILD = new NodeDto("c", "Subgroups", "", "UNVISITED", false);
    private static final NodeDto NODE_NEW = new NodeDto("n", "Groups", "new", "VISITED", true);

    private NodeDetailViewModel detailVm;
    private TopicViewModel topicVm;
    private ViewManagerModel viewManager;
    private RegenerateOverviewPresenter presenter;

    @BeforeEach
    void setUp() {
        detailVm = new NodeDetailViewModel();
        detailVm.setState(detailVm.getState().withNewOpenedNode(NODE, List.of(), List.of(CHILD)));
        topicVm = new TopicViewModel();
        topicVm.setState(topicVm.getState().withTopic(
                new TopicDto("n", List.of(NODE, CHILD), List.of(new EdgeDto("n", "c")))));
        viewManager = new ViewManagerModel();
        viewManager.setState(ViewManagerModel.GRAPH);
        presenter = new RegenerateOverviewPresenter(detailVm, topicVm, viewManager);
    }

    @Test
    void successShowsNewOverviewInPanelAndGraph() {
        presenter.prepareSuccessView(new RegenerateOverviewOutputData("n", "new"));

        assertEquals(NODE_NEW, detailVm.getState().openedNode());
        assertEquals(List.of(CHILD), detailVm.getState().openedChildren());
        assertEquals(List.of(NODE_NEW, CHILD), topicVm.getState().topic().nodes());
        assertEquals(List.of(new EdgeDto("n", "c")), topicVm.getState().topic().edges());
    }

    @Test
    void successClearsPreviousError() {
        presenter.prepareFailView("old error");

        presenter.prepareSuccessView(new RegenerateOverviewOutputData("n", "new"));

        assertNull(detailVm.getState().errorMessage());
    }

    @Test
    void failShowsErrorAndKeepsOldOverview() {
        presenter.prepareFailView("Couldn't regenerate the overview. Please try again.");

        assertEquals("Couldn't regenerate the overview. Please try again.", detailVm.getState().errorMessage());
        assertEquals(NODE, detailVm.getState().openedNode());
    }

    @Test
    void successUpdatesAListedChildInPanelAndGraph() {
        presenter.prepareSuccessView(new RegenerateOverviewOutputData("c", "child overview"));

        NodeDto childNew = new NodeDto("c", "Subgroups", "child overview", "UNVISITED", false);
        assertEquals(NODE, detailVm.getState().openedNode());
        assertEquals(List.of(childNew), detailVm.getState().openedChildren());
        assertEquals(List.of(NODE, childNew), topicVm.getState().topic().nodes());
    }

    @Test
    void successWithNoTopicOpenLeavesGraphEmpty() {
        topicVm.setState(TopicViewState.empty());

        presenter.prepareSuccessView(new RegenerateOverviewOutputData("n", "new"));

        assertNull(topicVm.getState().topic());
        assertEquals(NODE_NEW, detailVm.getState().openedNode());
    }

    @Test
    void missingSettingsOpensSettingsScreen() {
        presenter.prepareMissingSettingsView();

        assertEquals(ViewManagerModel.SETTINGS, viewManager.getState());
    }
}
