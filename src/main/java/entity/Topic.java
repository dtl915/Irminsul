package entity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class Topic {

    private final String id;
    private String name;
    private String rootNodeId;
    private Map<String, ConceptNode> nodes = new LinkedHashMap<>();
    private List<Edge> edges = new ArrayList<>();

    public Topic(String name, ConceptNode root) {
        if (name == null || name.isBlank() || root == null) {
            throw new IllegalArgumentException("name or root is empty");
        }
        this.id = UUID.randomUUID().toString();
        this.name = name;
        this.rootNodeId = root.getId();
        this.nodes.put(this.rootNodeId, root);
    }

    public Topic(String id, String name, String rootNodeId, Collection<ConceptNode> nodes, Collection<Edge> edges) {
        if (id == null || id.isBlank() || name == null || name.isBlank() || rootNodeId == null
                || rootNodeId.isBlank() || nodes == null || edges == null) {
            throw new IllegalArgumentException("one or more field is empty");
        }
        if (!isConnected(rootNodeId, nodes, edges)) {
            throw new IllegalArgumentException("graph is not connected");
        }
        this.id = id;
        this.name = name;
        this.rootNodeId = rootNodeId;

        for (ConceptNode node : nodes) {
            this.nodes.put(node.getId(), node);
        }
        for (Edge edge : edges) {
            this.edges.add(edge);
        }
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getRootNodeId() {
        return rootNodeId;
    }

    public void setName(String name) {
        this.name = name;
    }

    public ConceptNode getNode(String nodeId) {
        if (!nodes.containsKey(nodeId)) {
            throw new IllegalArgumentException("node id does not exist");
        }
        return nodes.get(nodeId);
    }

    public List<ConceptNode> getNodes() {
        return new ArrayList<>(nodes.values());
    }

    private void addNode(ConceptNode node) {
        nodes.put(node.getId(), node);
    }

    public List<Edge> getEdges() {
        return List.copyOf(edges);
    }

    private void addEdge(String parentId, String childId) {
        if (isCyclic(parentId, childId)) {
            throw new IllegalArgumentException("adding this edge would create a cycle");
        }
        edges.add(new Edge(parentId, childId));
    }

    public void addPrereq(String childId, ConceptNode prereq) {
        if (!nodes.containsKey(childId)) {
            throw new IllegalArgumentException("node id does not exist");
        }
        if (nodes.containsKey(prereq.getId())) {
            throw new IllegalArgumentException("prereq is exist");
        }
        addNode(prereq);
        addEdge(prereq.getId(), childId);
    }

    public void addChild(String parentId, ConceptNode child) {
        if (!nodes.containsKey(parentId)) {
            throw new IllegalArgumentException("node id does not exist");
        }
        if (nodes.containsKey(child.getId())) {
            throw new IllegalArgumentException("prereq is exist");
        }
        addNode(child);
        addEdge(parentId, child.getId());
    }

    public boolean isCyclic(String parentId, String childId) {
        if (parentId == childId) {
            return true;
        }
        for (Edge edge : edges) {
            if (edge.fromNodeId() == childId && isCyclic(parentId, edge.toNodeId())) {
                return true;
            }
        }
        return false;
    }

    public static boolean isConnected(String rootNodeId, Collection<ConceptNode> nodes, Collection<Edge> edges) {
        Set<String> visited = new HashSet<>();
        visited.add(rootNodeId);
        boolean newNodeAdded = true;
        while (newNodeAdded) {
            newNodeAdded = false;
            for (Edge edge : edges) {
                if (visited.contains(edge.fromNodeId()) && !visited.contains(edge.toNodeId())) {
                    visited.add(edge.toNodeId());
                    newNodeAdded = true;
                }
                if (!visited.contains(edge.fromNodeId()) && visited.contains(edge.toNodeId())) {
                    visited.add(edge.fromNodeId());
                    newNodeAdded = true;
                }
            }
        }
        return visited.size() == nodes.size();
    }

    public List<ConceptNode> getChildren(String nodeId) {
        if (!nodes.containsKey(nodeId)) {
            throw new IllegalArgumentException("node id does not exist");
        }
        List<ConceptNode> children = new ArrayList<>();
        for (Edge edge : edges) {
            if (edge.fromNodeId().equals(nodeId)) {
                children.add(nodes.get(edge.toNodeId()));
            }
        }
        return children;
    }

    public List<ConceptNode> getPrereqs(String nodeId) {
        if (!nodes.containsKey(nodeId)) {
            throw new IllegalArgumentException("node id does not exist");
        }
        List<ConceptNode> prereqs = new ArrayList<>();
        for (Edge edge : edges) {
            if (edge.toNodeId().equals(nodeId)) {
                prereqs.add(nodes.get(edge.fromNodeId()));
            }
        }
        return prereqs;
    }

    public List<ConceptNode> getDeleteNodeImpact(String nodeId) {
        List<ConceptNode> res = getChildren(nodeId);
        res.addAll(getPrereqs(nodeId));
        return res;
    }

    public void removeNode(String nodeId) {
        Collection<String> nodeIdsToDelete = new HashSet<>();
        for (ConceptNode node : getDeleteNodeImpact(nodeId)) {
            nodeIdsToDelete.add(node.getId());
            nodes.remove(node.getId());
        }

        edges = edges.stream()
                .filter(edge -> (!(nodeIdsToDelete.contains(edge.fromNodeId())
                        || nodeIdsToDelete.contains(edge.toNodeId()))))
                .toList();
    }

}
