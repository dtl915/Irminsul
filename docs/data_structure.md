# E1: Topic

A single graph of the app instance describing a subject, including all its nodes and edges.

Instance variables

| Name | Type | Description |
| ----- | ----- | ----- |
| id | final String | UUID string, generated at creation, never changes |
| name | String | Topic name, can be modified |
| rootNodeId | String | ID of the root node. The root can never be deleted and is the anchor for the connectivity check in delete rule (G5). |
| nodes | Map\<String, ConceptNode\> | Collection of concept nodes, keyed by conceptNode ID. Convenient for constant node lookup.  |
| edges | List\<Edge\> | Separate list so a node can have several parents. |

Methods

Construction and lookup

* Topic(String name, ConceptNode root): generates the ID, registers the root, sets rootNodeId.  
* Topic(String id, String name, String rootNodeId, Collection\<ConceptNode\> nodes, Collection\<Edge\> edges): for reconstituting the graph loaded from SQLite
* getId(), getName(), getRootNodeId()   
* getNode(String nodeId): returns the node. Throw IllegalArgumentException if no node has that ID.  
* getNodes(): read-only view (Collections.unmodifiableCollection).  
* getEdges(): read-only copy, i.e List.copyOf(edges)

Structure

* addPrereq(String nodeId, ConceptNode prereq): registers prereq and adds the edge from prereq to nodeId. Throws if nodeId does not exist or prereq's ID is already present.
* addChild(String nodeId, ConceptNode child): registers child and adds the edge node from nodeId to child. Same check as addPrereq.
* addNode(ConceptNode node) becomes private helper
* addEdge(String parentId, String childId): Verifies both nodes exist, rejects duplicates and self-edges, ensures no cycle is created, then adds the edge. Throws IllegalArgumentException with a message if it would create a cycle (G4). This becomes private helper.
* isCyclic (String parentId, String childId): Adding parent child edge creates a cycle when parentId is reachable from childId following edges downward.  
* getChildren(String nodeId): direct children in insertion order.  
* getPrereqs(String nodeId): direct parents (prerequisites) in insertion order.

Deletion

* getDeleteNodeImpact(String nodeId): return the list of nodes that would be removed if that node is deleted, including the node itself and every node that is no longer connected to the root once the node and its edges are removed. Connection is checked ignoring edge direction. Throw if node is the root or doesn’t exist.  
* removeNode(String nodeId): call getDeleteNodeImpact and removes every returned node and every edge touching them. 

Other

* setName(String newName): rejects blank names

Invariants (always true)

1. id is never null and never changes.  
2. rootNodeId never changes and root can never be removed
3. Every edge's fromNodeId and toNodeId exist in nodes.  
4. Edges contain no cycles.  
5. No duplicate edges (same from, to).  
6. name is never blank.
7. Every node is connected to the root, ignoring edge direction.

Design note: why does edge live in Topic, not ConceptNode? In conceptNode, we need outgoing edges and incoming edges to access children and parents. However every edge exists in two places, outgoing edge from parent’s perspective and incoming edge from children’s perspective. This makes adding and deleting edges difficult since we need to update both copies, especially when supporting multiple parents. 

# E2: ConceptNode

A conceptNode represents one concept in the graph. It knows facts about **itself** only (identity, title, overview, progress). Relationships to other nodes live in Topic as edges.

Instance variables

| Name | Type | Description |
| ----- | ----- | ----- |
| id | final String | UUID string, generated at creation, never changes.  |
| title  | String | The concept's name, never blank. |
| overview  | String | Empty string "" until the first decomposition fills it, so it is never null.  |
| state  | States (nested enum) | UNVISITED \-\> VISITED \-\> MASTERED, starting as UNVISITED, never null |
| expanded | boolean | True once LLM expansion completes. Only ever goes false to true. |

Methods

Construction

* ConceptNode(String title): generates id, sets state \= UNVISITED, expanded \= false, overview \= ""  
* ConceptNode(String id, String title, String overview, States state, boolean expanded): for reconstituting a node loaded from SQLite, keeping its saved ID and values.

Getters

getId(), getTitle(), getOverview(), getState(), isExpanded()

State progress

* markVisited(): sets VISITED, even if the node was MASTERED. Called automatically when an UNVISITED node is opened or expanded, and to unmark a MASTERED node (UC-8).  
* markMastered(): sets MASTERED, from UNVISITED or VISITED. Affects only this node. The toggle itself (MASTERED \-\> VISITED, otherwise \-\> MASTERED) is decided in ToggleMasteryInteractor.  
* setState(States state): restores a saved state, e.g. when a save fails. 

Content

* setTitle(String newTitle): rejects null or blank  
* setOverview(String markdown): replaces the overview. Used by expansion and by regeneration. Rejects null.   
* markExpanded(): sets expanded \= true. Called by the interactor after a successful expansion. Call last, after overview, new nodes, and edges are saved. 

Invariants (always true)

1. id is never null and never changes.  
2. title is never null or blank.  
3. overview is never null (empty string means "not generated yet").  
4. state is never null.  
5. expanded never goes from true back to false.  
6. A state change affects only this node.

   

   

   

   

   

   

   

   

   

   

   

   

   

   

   

   

   

   

   

   

   

   

   

# E3: Edge 

A connection between two nodes in the same topic. An edge is a **value object**: it is defined by its contents (from, to), has no id of its own, and never changes after creation. It lives in Topic.edges.

Instance variables

| Name | Type | Description |
| ----- | ----- | ----- |
| fromNodeId  | final String | ConceptNode.id where the edge starts, acting as the **parent (prerequisite)**.  |
| toNodeId  | final String | ConceptNode.id where the edge ends, acting as the **child(build-on concept)**. |

Java shape: A record is the natural fit: immutable, no setters, automatic equals.

java

```java
public record Edge(String fromNodeId, String toNodeId) {
    public Edge {
        if (fromNodeId == null || fromNodeId.isBlank()
                || toNodeId == null || toNodeId.isBlank()) {
            throw new IllegalArgumentException("Edge endpoints cannot be null or blank");
        }
        if (fromNodeId.equals(toNodeId)) {
            throw new IllegalArgumentException("Edge cannot connect a node to itself");
        }
    }
}
```

Methods

The record generates fromNodeId(), toNodeId(), equals(), hashCode() and toString(). There are **no setters**. Optional helpers:

* isEndpoint(String nodeId): true if the node is either endpoint. Useful for deleting a node's edges.

Invariants (always true)

1. fromNodeId and toNodeId are non-null and non-blank.  
2. fromNodeId is not equal to toNodeId (no self-edges).  
3. The edge never changes after creation.  
4. fromNodeId is the parent and toNodeId is the child, always.

Notes: For Database mapping**,** suggest table: edges(from\_node\_id, to\_node\_id) with a composite primary key over two columns, so SQLite also blocks duplicates.

# E4: Conversation

The chat thread attached to one concept node (Q4): the multi-turn follow-up questions a student asks about that concept, and the model's answers. It is linked to its conceptNode by nodeId. Its contents, Message, are immutable **value objects**.

Instance variables

| Name | Type | Description |
| ----- | ----- | ----- |
| nodeId  | final String | ConceptNode.id this conversation belongs to. Never changes. Because each node has exactly one conversation (1:1), nodeId also serves as the conversation's identity. |
| messages  | List\<Message\> | All messages in order, oldest first. Private ArrayList changed only through addMessage. |

Methods

Construction

* Conversation(String nodeId): creates an empty conversation. Rejects a null nodeId.  
* Conversation(String nodeId, List\<Message\> messages): for **reconstituting** from SQLite. Copies the list (new ArrayList\<\>(messages)) so the caller cannot keep a reference to the internal list.

Getters

* getNodeId()   
* getMessages(): returns List.copyOf(messages), an immutable snapshot.  
* isEmpty() : convenience for the presenter ("no messages yet" state).

Adding messages

* addMessage(Role role, String content, Instant timestamp): rejects null or blank content, then appends new Message(role, content, timestamp). The entity stamps the time itself. 

Context for the LLM

* The entity has no getRecentMessages: OpenAiLlmGateway keeps only the most recent messages, up to about 24,000 characters (N7), when it sends a question. 

Invariants

1. nodeId is non-null and never changes.  
2. messages are never null and are in chronological order (append-only).  
3. Every message has a non-null role and a non-null timestamp.  
4. The internal list is never exposed; callers only see copies.

Notes and questions for the team

**Lazy loading.** The graph and overview do not need chat history. Load the conversation only when the chat panel opens.

**Lifecycle rules:**

1. Deleting a node must also delete its conversation.

**Database mapping.** Suggested table: messages(node\_id, position, role, content, created\_at), ordered by position (an auto-increment sequence). Role is saved as text with role.name() and read back with Role.valueOf(text). Keep lowercase mapping in the gateway. created\_at can be stored as epoch milliseconds.

# E5: Message

Message is a plain immutable record with no id. Two messages with the same role, content, and timestamp are interchangeable.

java

```java
package entity;

import java.time.Instant;

public record Message(Role role, String content, Instant timestamp) {

    public enum Role {USER, ASSISTANT};            // matches the API's role names

    public Message {
        if (role == null) {
            throw new IllegalArgumentException("Invalid role: " + role);
        }
        if (content == null || content.isBlank() || timestamp == null) {
            throw new IllegalArgumentException("content and timestamp cannot be null");
        }
    }
}
```

Notes on Message:

* content is raw markdown from the user or model.  
* timestamp is the moment the message was created in memory, not when it was saved.
* Topic does not hold conversations. When nodes are removed, the repository deletes conversations in the same database transaction as the nodes and edges