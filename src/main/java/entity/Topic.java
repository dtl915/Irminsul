package entity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A topic: a connected, acyclic graph of concept nodes, grown from a root node,
 * with the
 * edges that link prerequisites to the concepts that depend on them.
 */
public class Topic {

    /** The topic's id. */
    private final String id;
    /** The topic's name, which is its root concept's title. */
    private String name;
    /** The id of the concept the topic started from. */
    private String rootNodeId;
    /** The topic's concepts, by id, in the order they were added. */
    private Map<String, ConceptNode> nodes = new LinkedHashMap<>();
    /** The prerequisite links between the concepts. */
    private List<Edge> edges = new ArrayList<>();

    /**
     * Creates a new topic with a random id and the root node as its only node.
     *
     * @param name the topic's name
     * @param root the root node
     * @throws IllegalArgumentException if the name is null or blank, or the root is
     *                                  null
     */
    public Topic(String name, ConceptNode root) {
        if (name == null || name.isBlank() || root == null) {
            throw new IllegalArgumentException("name or root is empty");
        }
        this.id = UUID.randomUUID().toString();
        this.name = name;
        this.rootNodeId = root.getId();
        this.nodes.put(this.rootNodeId, root);
    }

    /**
     * Recreates an existing topic.
     *
     * @param id         the topic's id
     * @param name       the topic's name
     * @param rootNodeId the id of the root node
     * @param nodes      all the topic's nodes
     * @param edges      all the topic's edges
     * @throws IllegalArgumentException if a field is null or blank, or the graph is
     *                                  not connected
     */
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

    /**
     * Returns the topic's id.
     *
     * @return the id
     */
    public String getId() {
        return id;
    }

    /**
     * Returns the topic's name.
     *
     * @return the name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the id of the root node.
     *
     * @return the root node's id
     */
    public String getRootNodeId() {
        return rootNodeId;
    }

    /**
     * Renames the topic.
     *
     * @param name the new name
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Returns a node of the topic.
     *
     * @param nodeId the id of the node
     * @return the node
     * @throws IllegalArgumentException if no node has that id
     */
    public ConceptNode getNode(String nodeId) {
        if (!nodes.containsKey(nodeId)) {
            throw new IllegalArgumentException("node id does not exist");
        }
        return nodes.get(nodeId);
    }

    /**
     * Returns all the topic's nodes.
     *
     * @return a copy of the list of nodes
     */
    public List<ConceptNode> getNodes() {
        return new ArrayList<>(nodes.values());
    }

    /**
     * Stores a node in the topic, replacing any node with the same id.
     *
     * @param node the node to store
     */
    private void addNode(ConceptNode node) {
        nodes.put(node.getId(), node);
    }

    /**
     * Returns all the topic's edges.
     *
     * @return an unmodifiable copy of the list of edges
     */
    public List<Edge> getEdges() {
        return List.copyOf(edges);
    }

    /**
     * Adds an edge from a prerequisite to the concept that builds on it.
     *
     * @param parentId the id of the node the edge starts at
     * @param childId  the id of the node the edge points to
     * @throws IllegalArgumentException if the edge would create a cycle
     */
    private void addEdge(String parentId, String childId) {
        if (isCyclic(parentId, childId)) {
            throw new IllegalArgumentException("adding this edge would create a cycle");
        }
        edges.add(new Edge(parentId, childId));
    }

    /**
     * Adds a new node as a prerequisite of an existing node.
     *
     * @param childId the id of the existing node
     * @param prereq  the new prerequisite node
     * @throws IllegalArgumentException if the node doesn't exist, the prerequisite
     *                                  is already
     *                                  in the topic, or the edge would create a
     *                                  cycle
     */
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

    /**
     * Adds a new node as a child of an existing node.
     *
     * @param parentId the id of the existing node
     * @param child    the new child node
     * @throws IllegalArgumentException if the node doesn't exist, the child is
     *                                  already in the
     *                                  topic, or the edge would create a cycle
     */
    public void addChild(String parentId, ConceptNode child) {
        if (!nodes.containsKey(parentId)) {
            throw new IllegalArgumentException("node id does not exist");
        }
        if (nodes.containsKey(child.getId())) {
            throw new IllegalArgumentException("child already exists");
        }
        addNode(child);
        addEdge(parentId, child.getId());
    }

    /**
     * Whether an edge from the parent to the child would create a cycle.
     *
     * @param parentId the id of the edge's start
     * @param childId  the id of the edge's end
     * @return true if it would
     */
    public boolean isCyclic(String parentId, String childId) {
        if (parentId.equals(childId)) {
            return true;
        }
        for (Edge edge : edges) {
            if (edge.fromNodeId().equals(childId) && isCyclic(parentId, edge.toNodeId())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether every node can be reached from the root, ignoring the edges'
     * direction.
     *
     * @param rootNodeId the id of the root node
     * @param nodes      the nodes
     * @param edges      the edges
     * @return true if the graph is connected
     */
    public static boolean isConnected(String rootNodeId, Collection<ConceptNode> nodes, Collection<Edge> edges) {
        return reachableFromRoot(rootNodeId, edges).size() == nodes.size();
    }

    /**
     * Returns the nodes that depend on a node.
     *
     * @param nodeId the id of the node
     * @return its child nodes
     * @throws IllegalArgumentException if no node has that id
     */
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

    /**
     * Returns the nodes a node depends on.
     *
     * @param nodeId the id of the node
     * @return its prerequisite nodes
     * @throws IllegalArgumentException if no node has that id
     */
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

    /**
     * Returns the nodes that deleting a node would remove: the node itself, its
     * children and its prerequisites.
     *
     * @param nodeId the id of the node
     * @return the node, its children and its prerequisites
     * @throws IllegalArgumentException if no node has that id
     */
    public List<ConceptNode> getDeleteNodeImpact(String nodeId) {
        if (!nodes.containsKey(nodeId)) {
            throw new IllegalArgumentException("node id does not exist");
        }
        if (nodeId.equals(rootNodeId)) {
            throw new IllegalArgumentException("The root concept can't be deleted ");
        }
        List<Edge> remainingEdges = new ArrayList<>();
        for (Edge edge : edges) {
            if (!edge.fromNodeId().equals(nodeId) && !edge.toNodeId().equals(nodeId)) {
                remainingEdges.add(edge);
            }
        }

        Set<String> connected = reachableFromRoot(rootNodeId, remainingEdges);

        List<ConceptNode> removed = new ArrayList<>();
        for (ConceptNode node : nodes.values()) {
            if (!connected.contains(node.getId())) {
                removed.add(node);
            }
        }
        return removed;
    }

    /**
     * Finds the nodes still connected to the root by the given edges, following
     * each edge in either direction.
     *
     * @param rootNodeId the id of the root node
     * @param edges      the edges to follow
     * @return the ids of the root and every node connected to it
     */
    private static Set<String> reachableFromRoot(String rootNodeId, Collection<Edge> edges) {
        Set<String> visited = new HashSet<>();
        visited.add(rootNodeId);
        boolean newNodeAdded = true;
        while (newNodeAdded) {
            newNodeAdded = false;
            for (Edge edge : edges) {
                if (visited.contains(edge.fromNodeId()) && visited.add(edge.toNodeId())) {
                    newNodeAdded = true;
                }
                if (visited.contains(edge.toNodeId()) && visited.add(edge.fromNodeId())) {
                    newNodeAdded = true;
                }
            }
        }
        return visited;
    }

    /**
     * Removes a node, its children and its prerequisites, and every edge touching
     * them.
     *
     * @param nodeId the id of the node to remove
     * @throws IllegalArgumentException if no node has that id
     */
    public void removeNode(String nodeId) {
        Set<String> removedIds = new HashSet<>();
        for (ConceptNode node : getDeleteNodeImpact(nodeId)) {
            removedIds.add(node.getId());
        }
        for (String removedId : removedIds) {
            nodes.remove(removedId);
        }
        edges.removeIf(edge -> removedIds.contains(edge.fromNodeId()) || removedIds.contains(edge.toNodeId()));
    }

}
