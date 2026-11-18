package use_case.delete_node;

import java.util.List;

public record DeleteNodeOutputData(List<DeleteConfirmationData> removedNodeIds) {

}
