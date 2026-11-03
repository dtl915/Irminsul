# E1: Topic

One isolated graph about a subject, including all its nodes and edges.

Instance variables

| Name | Type | Description |
| ----- | ----- | ----- |
| id | final String | UUID string, generated at creation, never changes |
| name | String | Topic name, can be modified |
| rootNodeId | String | ID of the root node. Needed for the "not the topic root" delete rule (G5). |
| nodes | Map\<String, ConceptNode\> | Collection of concept nodes, keyed by conceptNode ID. Convenient for constant node lookup.  |
| edges | List\<Edge\> | Separate list so a node can have several parents (for extra features). |
| createdAt | Instant | Useful for sidebar sorting |

Methods

Construction and lookup

* Topic(String name, ConceptNode root): generates the ID, registers the root, sets rootNodeId.  
* getId(), getName(), getRootNodeId()   
* getNode(String nodeId): returns the node, or throws / returns empty if absent.  
* getNodes(): read-only view (Collections.unmodifiableCollection).  
* getEdges(): read-only copy, i.e List.copyOf(edges)

Structure

* addNode(ConceptNode node)  
* addHierarchyEdge(String parentId, String childId): Verifies both nodes exist, rejects duplicates and self-edges, ensure no cycle is created, then adds the edge. Throws CycleException with a message (G4).  
* wouldCreateCycle(String parentId, String childId): Adding parent child edge creates a cycle when parentId is reachable from childId following hierarchy edges downward.  
* getChildren(String nodeId): direct children in creation order.  
* getParents(String nodeId): direct parents for DAG-correct deletion.

Deletion

* checkDeleteImpact(String parentId, String childId): returns the set of node IDs that would be removed if that edge is deleted (the child if orphaned, then recursively any descendants that become orphaned).   
* removeEdge(String parentId, String childId): removes the edge, then removes the child (and cascading orphans) if it has no parents left and is not the root.  
* removeNode(String nodeId): deletes a node and removes its edges to its children. The root can never be deleted; throw if attempted.  
* isRemovable(String nodeId): true when the node is not the root and getParents(nodeId) is empty.

Other

* rename(String newName): rejects blank names  
* detach(String subtreeRootId): splits a subtree into a new topic and removes the moved nodes/edges from this one.

Invariants (always true)

1. id is never null and never changes.  
2. rootNodeId never changes  
3. Every edge's fromNodeId and toNodeId exist in nodes.  
4. Hierarchy edges contain no cycles.  
5. No duplicate edges (same from, to, type).  
6. name is never blank.

Design note: why does edge live in Topic, not ConceptNode? In conceptNode, we need outgoing edges and incoming edges to access children and parents. However every edge exists in two places, outgoing edge from parent’s perspective and incoming edge from children’s perspective. This makes adding and deleting edges difficult since we need to update both copies, especially if we support DAG with multiple parents. 

# E2: ConceptNode

A conceptNode represents one concept in the graph. It knows facts about **itself** only (identity, title, overview, progress). Relationships to other nodes live in Topic as edges.

Instance variables

| Name | Type | Description |
| ----- | ----- | ----- |
| id | final String | UUID string, generated at creation, never changes.  |
| title  | String | The concept's name, never blank. |
| overview  | String | Empty string "" until the first decomposition fills it, so it is never null.  |
| state  | String | UNVISITED \-\> VISITED \-\> MASTERED all defined as public static final String |
| decomposed | boolean | True once LLM is called. Only ever goes false to true. |

Methods

Construction

* ConceptNode(String title): generates id, sets state \= UNVISITED, decomposed \= false, overview \= ""  
* ConceptNode(String id, String title, String overview, String state, boolean decomposed): for reconstituting a node loaded from SQLite, keeping its saved ID and values.

Getters

getId(), getTitle(), getOverview(), getState(), isDecomposed(), getCreatedAt()

State progress

* markVisited(): UNVISITED \-\> VISITED. Does nothing if already VISITED or MASTERED. Called automatically when a node is opened.  
* toggleMastered(): MASTERED \-\> VISITED; otherwise \-\> MASTERED. Affects only this node. 

Content

* rename(String newTitle): rejects null or blank. Applies to this topic only (G6).  
* setOverview(String markdown): replaces the overview. Used by decomposition and by regeneration. Rejects null.   
* markDecomposed(): sets decomposed \= true. Called by the interactor after a successful decomposition.

Invariants (always true)

1. id is never null and never changes.  
2. title is never null or blank.  
3. overview is never null (empty string means "not generated yet").  
4. state is never null.  
5. decomposed never goes from true back to false.  
6. A state change affects only this node.

   

   

   

   

   

   

   

   

   

   

   

   

   

   

   

   

   

   

   

   

   

   

   

# E3: Edge 

A connection between two nodes in the same topic. An edge is a **value object**: it is defined by its contents (from, to, type), has no id of its own, and never changes after creation. It lives in Topic.edges, not inside ConceptNode.

Instance variables

| Name | Type | Description |
| ----- | ----- | ----- |
| fromNodeId  | final String | ConceptNode.id where the edge starts. For a HIERARCHY edge this is the **parent**.  |
| toNodeId  | final String | ConceptNode.id where the edge ends. For a HIERARCHY edge this is the **child**. |
| type  | final String | Edge type, restricted to "HIERARCHY" or "RELATED\_TO" (constants below), defined as public static final String.  |

Java shape: A record is the natural fit: immutable, no setters, automatic equals.

java

```java
public record Edge(String fromNodeId, String toNodeId, String type) {
    public static final String HIERARCHY  = "HIERARCHY";
    public static final String RELATED_TO = "RELATED_TO";

    public Edge {
        if (fromNodeId == null || fromNodeId.isBlank()
                || toNodeId == null || toNodeId.isBlank()) {
            throw new IllegalArgumentException("Edge endpoints cannot be blank");
        }
        if (fromNodeId.equals(toNodeId)) {
            throw new IllegalArgumentException("Edge cannot connect a node to itself");
        }
        if (!HIERARCHY.equals(type) && !RELATED_TO.equals(type)) {
            throw new IllegalArgumentException("Invalid edge type: " + type);
        }
        // RELATED_TO is undirected: store endpoints in a fixed order so that
        // (A,B) and (B,A) are the same edge and record equality just works.
        if (RELATED_TO.equals(type) && fromNodeId.compareTo(toNodeId) > 0) {
            String tmp = fromNodeId;
            fromNodeId = toNodeId;
            toNodeId = tmp;
        }
    }
}
```

Methods

The record generates fromNodeId(), toNodeId(), type(), equals(), hashCode() and toString(). There are **no setters**. Optional helpers:

* isHierarchy(): HIERARCHY.equals(type).  
* isDirected(): true for HIERARCHY, false for RELATED\_TO.  
* involves(String nodeId): true if the node is either endpoint. Useful for deleting a node's edges and for RELATED\_TO lookups.  
* otherEnd(String nodeId): returns the endpoint that is not nodeId (throws if the node is not part of the edge). Useful for undirected links where "from/to" has no meaning.

Invariants (always true)

1. fromNodeId and toNodeId are non-null and non-blank.  
2. fromNodeId is not equal to toNodeId (no self-edges).  
3. type is exactly HIERARCHY or RELATED\_TO.  
4. The edge never changes after creation.  
5. For RELATED\_TO, (A, B) and (B, A) are the same edge   
6. For HIERARCHY, fromNodeId is the parent and toNodeId is the child, always.

Notes: For Database mapping**,** suggest table: edges(topic\_id, from\_node\_id, to\_node\_id, type) with a composite primary key over all four columns, so SQLite also blocks duplicates.

# E4: Conversation

The chat thread attached to one concept node (Q4): the multi-turn follow-up questions a student asks about that concept, and the model's answers. It is linked to its conceptNode by nodeId. Its contents, Message, are small immutable **value objects**.

Instance variables

| Name | Type | Description |
| ----- | ----- | ----- |
| nodeId  | final String | ConceptNode.id this conversation belongs to. Never changes. Because each node has exactly one conversation (1:1), nodeId also serves as the conversation's identity. |
| messages  | List\<Message\> | All messages in order, oldest first. Private ArrayList changed only through addMessage. |

Methods

Construction

* Conversation(String nodeId): creates an empty conversation. Rejects a null or blank nodeId.  
* Conversation(String nodeId, List\<Message\> messages): for **reconstituting** from SQLite. Copies the list (new ArrayList\<\>(messages)) so the caller cannot keep a reference to the internal list.

Getters

* getNodeId()   
* getMessages(): returns List.copyOf(messages), an immutable snapshot.  
* isEmpty() : convenience for the presenter ("no messages yet" state).

Adding messages

* addMessage(String role, String content): validates the role (Message.USER or Message.ASSISTANT) and rejects null or blank content, then appends new Message(role, content, Instant.now()). The entity stamps the time itself. 

Context for the LLM (optional)

* getRecentMessages(int n): returns the last n messages. Handy later for context-window limits, so the interactor can send only recent history. 

Invariants

1. nodeId is non-null, non-blank, and never changes.  
2. messages are never null and are in chronological order (append-only).  
3. Every message has a valid role (user or assistant) and a non-null timestamp.  
4. The internal list is never exposed; callers only see copies.

Notes and questions for the team

**Lazy loading.** The tree and overview do not need chat history. Load the conversation only when the chat panel opens.

**Lifecycle rules:**

1. Deleting a node must also delete its conversation.  
2. Detaching a subtree (G14) must move the conversations of **every** node in that subtree.

**Database mapping.** Suggested table: messages(node\_id, position, role, content, created\_at), ordered by position (an auto-increment sequence), with role stored as "user" / "assistant", which is exactly what OpenAI-compatible APIs expect. created\_at can be stored as epoch milliseconds.

# E4: Message

Message is a plain immutable record with no id. Two messages with the same role, content, and timestamp are interchangeable.

java

```java
package entity;

import java.time.Instant;

public record Message(String role, String content, Instant timestamp) {

    public static final String USER = "user";            // matches the API's role names
    public static final String ASSISTANT = "assistant";

    public Message {
        if (role == null || !(role.equals(USER) || role.equals(ASSISTANT))) {
            throw new IllegalArgumentException("Invalid role: " + role);
        }
        if (content == null || timestamp == null) {
            throw new IllegalArgumentException("content and timestamp cannot be null");
        }
    }
}
```

Notes on Message:

* content is raw markdown from the user or model.  
* timestamp is the moment the message was created in memory, not when it was saved.