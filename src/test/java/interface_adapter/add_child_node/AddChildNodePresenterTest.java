package interface_adapter.add_child_node;   // match presenter's package

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;


import entity.Edge;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import interface_adapter.view_model.node_detail.NodeDetailViewModel;
import interface_adapter.view_model.node_detail.NodeDetailViewState;

import use_case.add_child_node.AddChildNodeOutputData;
import use_case.share.EdgeDto;
import use_case.share.NodeDto;
import use_case.share.TopicDto;

import java.util.List;

class AddChildNodePresenterTest {

    private TopicViewModel topicViewModel;
    private NodeDetailViewModel nodeDetailViewModel;
    private AddChildNodePresenter presenter;

    private final NodeDto root = node("r", "Recursion");
    private final NodeDto child = node("c", "Base case");
    private final NodeDto added = node("n", "Tail recursion");



    private static NodeDto node(String id, String title) {
        return new NodeDto(id, title, "", "UNVISITED", false);
    }

}