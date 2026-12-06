package interface_adapter.regenerate_overview;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;
import interface_adapter.view_model.notice.NoticeViewModel;
import interface_adapter.view_model.notice.NoticeViewState;
import use_case.regenerate_overview.RegenerateOverviewOutputData;
import use_case.share.EdgeDto;
import use_case.share.NodeDto;
import use_case.share.TopicDto;

/** Tests that UC-4's presenter updates the detail panel, the graph and the notice. */
class RegenerateOverviewPresenterTest {

    /** The node, with its old overview. */
    private static final NodeDto NODE = new NodeDto("n", "Groups", "old", "VISITED", true);
    /** The node's child. */
    private static final NodeDto CHILD = new NodeDto("c", "Subgroups", "", "UNVISITED", false);
    /** The node, with its new overview. */
    private static final NodeDto NODE_NEW = new NodeDto("n", "Groups", "new", "VISITED", true);

    /** The node detail panel's view model. */
    private NodeDetailViewModel detailVm;
    /** The topic graph's view model. */
    private TopicViewModel topicVm;
    /** The notice banner's view model. */
    private NoticeViewModel noticeVm;
    /** The presenter under test. */
    private RegenerateOverviewPresenter presenter;

    @BeforeEach
    void setUp() {
        detailVm = new NodeDetailViewModel();
        detailVm.setState(detailVm.getState().withNewOpenedNode(NODE, List.of(), List.of(CHILD)));
        topicVm = new TopicViewModel();
        topicVm.setState(topicVm.getState().withTopic(
                new TopicDto("t", "n", List.of(NODE, CHILD), List.of(new EdgeDto("n", "c")))));
        noticeVm = new NoticeViewModel();
        presenter = new RegenerateOverviewPresenter(detailVm, topicVm, noticeVm);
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
    void missingSettingsShowsNoticeAndLeavesViewsAlone() {
        NodeDetailViewState detailBefore = detailVm.getState();
        TopicViewState graphBefore = topicVm.getState();

        presenter.prepareMissingSettingsView();

        assertTrue(noticeVm.getState().offerSettings());
        assertEquals(NoticeViewState.empty().withMissingSettings(), noticeVm.getState());
        assertEquals(detailBefore, detailVm.getState());
        assertEquals(graphBefore, topicVm.getState());
    }
}
