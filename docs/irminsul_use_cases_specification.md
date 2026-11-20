# Irminsul — Use Cases Specification (CSC207)

> **Document Overview & Conventions**
>
> This specification combines the Week 5 Use Case writing template with the Week 6 Clean Architecture mapping format. Every use case includes the seven core behavioral elements (Name, Primary Actor, Preconditions, Trigger, Main Success Scenario, Extensions, Success Outcome) alongside Input, Output, and Primary Course. Behavioral text strictly describes *what* the system does without referencing UI widgets, file paths, or implementation details; class names and architectural boundaries are isolated in each use case's **Clean Architecture Mapping** section.
>
> **Alignment Notes (Irminsul MVP Spec & PR Review):**
> 1. **Clean Architecture & Dependency Inversion (DIP):** Gateway interfaces (`LLMGateway`, `TopicRepository`, `ConversationRepository`, `StorageSession`, `SettingsGateway`) reside in `use_case/`; `Controller` and `Presenter` reside in `interface_adapter/<use_case>/`, the view models and view states in `interface_adapter/view_model/`; concrete implementations reside in `data_access/`.
> 2. **Interface Segregation Principle (ISP):** Persistence and session responsibilities are separated into `TopicRepository` (graph persistence & atomic deletion), `ConversationRepository` (message history), `SettingsGateway` (API provider settings), and `StorageSession` (the single-instance lock only; it does not allocate storage).
> 3. **Pure DTO Boundaries:** `InputData` carries only raw user input (e.g., `nodeId`, `title`, `questionText`), while `Interactor` queries entities for context; `OutputData` contains only primitive values and plain DTOs (`NodeDto`, `EdgeDto`, `TopicDto`, `MessageDto`, `ConversationDto`, never Entities).
> 4. **Irminsul Domain & JavaFX Stack:** Aligned with single edge type `"builds on"` (G2, G17, R1), bidirectional expansion returning **3–5 prerequisites (parents)** and **3–5 sub-concepts (children)** (R1–R3), G5 connectivity-based deletion, and the JavaFX + `WebView` + KaTeX stack.
> 5. **One Topic at a Time (G1):** One topic is open at a time. The user switches topics through the startup launcher. Only one instance of the application runs at a time.
> 6. **One Database:** All topics live in one SQLite database (see `database_design.md`). The only per-installation lock is the single-instance lock file; there are no per-topic files or per-topic locks.
> 7. **Class diagrams:** `use_case_classes.md` has one class diagram per use case showing every class it touches; this document specifies behaviour and the class names each use case needs.

---

## 1. Use Cases Overview (14 Use Cases)

| ID | Use Case Name | Primary Actor | Key Interfaces / Entities | Suggested Lead |
| --- | --- | --- | --- | --- |
| UC-1 | Create a New Topic from a Root Concept | Student | `LLMGateway`, `TopicRepository`; `Topic`, `ConceptNode`, `Edge` | Member 1 |
| UC-2 | Expand a Concept Node (One Level) | Student | `LLMGateway`, `TopicRepository`; `Topic`, `ConceptNode`, `Edge` | Member 1 |
| UC-3 | Open an Expanded Concept Node (View & Mark Visited) | Student | `TopicRepository`; `Topic`, `ConceptNode` | Member 1 |
| UC-4 | Regenerate a Concept's Overview | Student | `LLMGateway`, `TopicRepository`; `Topic`, `ConceptNode` | Member 1 |
| UC-5 | Rename a Concept Node | Student | `TopicRepository`; `Topic`, `ConceptNode` | Member 2 |
| UC-6 | Manually Add a Child Concept | Student | `TopicRepository`; `Topic`, `ConceptNode`, `Edge` | Member 2 |
| UC-7 | Delete a Concept Node | Student | `TopicRepository`; `Topic`, `ConceptNode`, `Edge` | Member 2 |
| UC-8 | Toggle Mastery of a Concept Node | Student | `TopicRepository`; `Topic`, `ConceptNode` | Member 2 |
| UC-9 | Open a Node Conversation (Load History) | Student | `ConversationRepository`; `Conversation`, `Message` | Member 3 |
| UC-10 | Ask a Follow-up Question | Student | `LLMGateway`, `TopicRepository`, `ConversationRepository`; `Topic`, `ConceptNode`, `Conversation`, `Message` | Member 3 |
| UC-11 | Configure API Settings | Student | `SettingsGateway` | Member 3 |
| UC-12 | Persist the Topic Graph (Autosave) | System | `TopicRepository`; `Topic` | Shared |
| UC-13 | Load a Saved Topic (Resume) | Student | `TopicRepository`; `Topic`, `ConceptNode`, `Edge` | Member 3 |
| UC-14 | Initialize Application Workspace & Manage Storage Locks | System | `StorageSession`, `TopicRepository` | Member 3 / Shared |

> * **Team Notes on Open / Deferred Items:** The SQLite schema is specified in `database_design.md`; whether `UNVISITED` nodes may transition directly to `MASTERED` in `UC-8` and the exact conversation history window size `n` in `UC-10` (`N7`) remain open for team confirmation.

---

## 2. Shared Infrastructure & Layer Contracts

### Package Structure (Strict Dependency Rule)
* `entity/` — Core domain entities (zero framework or persistence dependencies):
  * `Topic` — Single isolated topic DAG: `id`, `name`, `rootNodeId`, `nodes: Map<String, ConceptNode>`, `edges: List<Edge>`; core methods `addNode`, `addEdge`, `getChildren`, `getParents`, `deleteNodeImpact`, `removeNode`.
  * `ConceptNode` — Individual concept: `id`, `title`, `overview`, `state` (Enum: `UNVISITED`, `VISITED`, `MASTERED`), `expanded` (`boolean`); core methods `markVisited()`, `toggleMastered()`, `rename()`, `setOverview()`, `markExpanded()`.
  * `Edge` — Value object `record(fromNodeId, toNodeId)` representing a single directed `"builds on"` hierarchy edge (`parent -> child`, where prerequisites are parents and sub-concepts are children).
  * `Conversation` + `Message` — 1:1 chat thread per node; `Message(role, content, timestamp)` with `getRecentMessages(int n)`.
* `use_case/<use_case_name>/` — Application business rules (owns gateway interfaces for Dependency Inversion):
  * Contains `<UseCase>InputBoundary`, `<UseCase>InputData`, `<UseCase>Interactor`, `<UseCase>OutputBoundary`, and `<UseCase>OutputData`.
  * **Gateway Interfaces (`use_case/gateway/`, segregated per ISP):**
    * `LLMGateway` — `expand(ConceptContext)`, `reExpand(ConceptContext, ExpansionResult)`, `regenerate(ConceptContext)`, `askQuestion(ConceptContext, Conversation, String)`; data classes `ConceptContext(title, overview, relatedTitles)` and `ExpansionResult(overview, prereqs, children)`.
    * `TopicRepository` — `listTopics()` (returns `TopicSummary(id, name, updatedAt)`, most recent first), `loadTopic(String topicId)`, `getCurrentTopic()`, `save(Topic)`, `deleteNodes(Set<String> nodeIds)` (one atomic transaction; the nodes' edges and conversations are removed with them by the database's cascading deletes).
    * `ConversationRepository` — `loadConversation(String nodeId)` (oldest message first; empty if none), `saveConversation(Conversation)`.
    * `StorageSession` — `acquireInstanceLock()` (false if another instance holds it), `releaseInstanceLock()`.
    * `SettingsGateway` — `saveSettings(ProviderSettings)`, `loadSettings()` (`Optional<ProviderSettings>`).
  * **Shared (`use_case/share/`):** the DTOs `NodeDto`, `EdgeDto`, `TopicDto`, `MessageDto`, `ConversationDto`; the `ContextBuilder` strategy (`build(Topic, nodeId)` returns the `ConceptContext` sent to the LLM); and `LLMOutputBoundary` (`prepareMissingSettingsView()`), which the output boundaries of the four LLM use cases (UC-1, 2, 4, 10) extend.
  * **Exceptions (`use_case/exceptions/`):** `RepositoryException`, `LLMException`, `MissingSettingsException`.
* `interface_adapter/<use_case_name>/` — Interface adapters:
  * Contains `<UseCase>Controller` and `<UseCase>Presenter`. The shared view models live in `interface_adapter/view_model/`: `ViewModel<T>` (one immutable record state plus `PropertyChangeSupport`), `StartupViewModel`, `TopicViewModel` (the graph), `NodeDetailViewModel`, `ConversationViewModel`, `SettingsViewModel`, and `ViewManagerModel` (which screen is shown: launcher, graph or settings). Each has a record `…ViewState` changed only through `with…` methods.
  * **DTO Purity Rule:** `InputData` carries only raw user inputs; `OutputData` contains only primitives and plain DTOs (presenters never touch entities).
* `data_access/` — External data and gateway implementations:
  * `JdbcTopicRepository`, `JdbcConversationRepository`, `FileStorageSession` (one lock file, e.g. `~/.irminsul/irminsul.lock`, locked with the OS through `FileChannel.tryLock()`), `OpenAiLlmGateway` (OpenAI Java SDK in JSON mode, non-streaming), and `LocalSettingsGateway`.
  * `data_access/dao/` — `TopicDao`, `NodeDao`, `EdgeDao`, `MessageDao` and the row record `TopicRow`. Each DAO receives its `Connection` through its constructor; the JDBC repositories create their DAOs from the `Connection` they are given.
* `view/` & `app/` — JavaFX views and the application entry point and dependency wiring (`Main`, `IrminsulApp`):
  * Views read ViewModels (exposing the concept graph with `"builds on"` edges, icon+colour progress encoding, rendered HTML/KaTeX overviews, and chat messages) and invoke Controllers. LLM calls run in a `JavaFX Task` with a loading indicator, and UI updates run on the `JavaFX Application Thread` (`Platform.runLater`).

---

## 3. Detailed Use Cases

> Behavioral text in "Main Success Scenario" describes *what* the system does without UI widgets, file paths, or method names. Technical details are isolated in **Clean Architecture Mapping**.

---

### UC-1: Create a New Topic from a Root Concept

* **Primary Actor:** Student
* **Secondary Actors (Gateways / Data Access):** `LLMGateway`, `TopicRepository`
* **Preconditions:** No topic is currently open (G1).
* **Trigger:** The user chooses to start learning a new topic and enters a root concept title.
* **Input:** The root concept title.
* **Output:** The new topic's identifier, the root concept's details, its generated overview text, up to 5 generated prerequisites (parents), up to 5 generated sub-concepts (children), and its updated progress state (`VISITED`).
* **Main Success Scenario (Primary Course):**
  1. The user enters a root concept title and confirms.
  2. The system validates that the title is not blank.
  3. The system creates a new topic containing a single new root concept node (initially unvisited and unexpanded).
  4. The system requests a concept expansion for the root concept from the external language model service, using the concept title as context.
  5. The system stores the returned overview (a few paragraphs, capped at about 800 words) on the root node, creates up to 5 new unvisited prerequisite nodes attached as parents of the root, and creates up to 5 new unvisited sub-concept nodes attached as children of the root via `"builds on"` hierarchy edges.
  6. The system marks the root node visited and expanded.
  7. The system saves the new topic graph.
  8. The system provides the root's overview, prerequisites, and child nodes for display.
* **Extensions (Alternative Courses):**
  * **2a. Blank title:** The system rejects the request and alerts the user that the concept title cannot be empty; nothing is created.
  * **4a. More than 5 prerequisites or more than 5 sub-concepts returned (C10):** The system requests a revised response once; if either count still exceeds 5, the system accepts the response as is.
  * **4b. Zero prerequisites and zero sub-concepts returned (C11):** The system marks the root node as expanded with no neighbours and provides only its overview.
  * **4c. The service fails, times out, or returns malformed/empty content (N6):** The system retries the request briefly; if it still fails, the system alerts the user with an error and creates nothing.
* **Success Outcome (Postconditions):** A new topic exists with an expanded root node holding an overview, up to 5 prerequisite parent nodes, and up to 5 child nodes; its progress state is visited, and the graph is saved.
* **Clean Architecture Mapping:**
  * **Controller:** `CreateTopicController` (in `interface_adapter`)
  * **Input Boundary + Data:** `CreateTopicInputBoundary` / `CreateTopicInputData(String title)`
  * **Interactor:** `CreateTopicInteractor` (in `use_case`)
  * **Data Access Interfaces:** `LLMGateway`, `TopicRepository`, plus a `ContextBuilder`
  * **Output Boundary + Data:** `CreateTopicOutputBoundary` (extends `LLMOutputBoundary`) / `CreateTopicOutputData(TopicDto topic)`
  * **Presenter + ViewModels:** `CreateTopicPresenter` / `TopicViewModel` (shows the new graph), `ViewManagerModel` (switches from the launcher to the graph screen); `prepareMissingSettingsView()` sends the user to the settings screen
  * **Entities:** `Topic`, `ConceptNode`, `Edge`
* **Relevant spec IDs:** G1, R1, R2, C1, C2, C5, C10, C11, C12, P1, N4, N5, N6, N9, X5

---

### UC-2: Expand a Concept Node (One Level)

* **Primary Actor:** Student
* **Secondary Actors (Gateways / Data Access):** `LLMGateway`, `TopicRepository`
* **Preconditions:** A topic is open; the selected concept node exists in the graph and has not yet been expanded.
* **Trigger:** The user selects an unexpanded concept node (including any prerequisite or manually added node) to expand it.
* **Input:** The selected concept node identifier.
* **Output:** The concept's overview text, up to 5 generated prerequisites (parents), up to 5 generated sub-concepts (children), new hierarchy edges, and the updated progress state (`VISITED` and expanded).
* **Main Success Scenario (Primary Course):**
  1. The user selects an unexpanded concept node to expand.
  2. The system looks up the concept's title and gathers its local graph context within the topic.
  3. The system requests a one-level concept expansion for the node from the external language model service.
  4. The system stores the returned overview on the node, creates up to 5 new unvisited prerequisite nodes attached as parents of the node, and creates up to 5 new unvisited sub-concept nodes attached as children of the node via `"builds on"` hierarchy edges.
  5. The system marks the node visited and expanded, and saves the updated graph.
  6. The system provides the overview, new prerequisite nodes, new child nodes, and edges for display.
* **Extensions (Alternative Courses):**
  * **3a. More than 5 prerequisites or more than 5 sub-concepts returned (C10):** Request a revised response once; accept as is if either count still exceeds 5.
  * **3b. Zero sub-concepts returned (C11):** Mark the node as a leaf (expanded, no children) and provide its overview and any prerequisites.
  * **3c. Service failure / timeout / malformed or empty content (N6):** Retry briefly; if still failing, alert the user with an error and leave the graph unchanged.
* **Success Outcome (Postconditions):** The selected node holds an overview, up to 5 new prerequisite parent nodes, and up to 5 new child nodes connected by `"builds on"` hierarchy edges; its state is visited, it is marked expanded, and the updated graph is saved.
* **Clean Architecture Mapping:**
  * **Controller:** `ExpandNodeController`
  * **Input Boundary + Data:** `ExpandNodeInputBoundary` / `ExpandNodeInputData(String nodeId)` *(Interactor retrieves graph context internally)*
  * **Interactor:** `ExpandNodeInteractor`
  * **Data Access Interfaces:** `TopicRepository`, `LLMGateway`, plus a `ContextBuilder`
  * **Output Boundary + Data:** `ExpandNodeOutputBoundary` (extends `LLMOutputBoundary`) / `ExpandNodeOutputData(NodeDto node, List<NodeDto> newNodes, List<EdgeDto> newEdges)`
  * **Presenter + ViewModels:** `ExpandNodePresenter` / `TopicViewModel` (adds the new nodes and edges, replaces the expanded node), `NodeDetailViewModel` (shows the node's details)
  * **Entities:** `Topic`, `ConceptNode`, `Edge`
* **Relevant spec IDs:** R1, R2, R3, C1, C2, C3, C5, C10, C11, C12, P1, N4, N5, N6, N9

---

### UC-3: Open an Expanded Concept Node (View & Mark Visited)

* **Primary Actor:** Student
* **Secondary Actors (Data Access):** `TopicRepository`
* **Preconditions:** A topic is open, and the selected concept node exists in the graph and **has already been expanded** (selecting an unexpanded node triggers UC-2 instead).
* **Trigger:** The user selects an already-expanded concept node in the graph to view its details.
* **Input:** The selected concept node identifier.
* **Output:** The node's overview, its direct prerequisites (parents), its direct sub-concepts (children), and its current progress state.
* **Main Success Scenario (Primary Course):**
  1. The user selects an expanded concept node.
  2. The system retrieves the node's overview, its direct prerequisite nodes, and its direct child nodes.
  3. If the node is unvisited, the system marks it visited and saves the graph.
  4. The system provides the overview, prerequisites, child nodes, and progress state for display.
* **Extensions (Alternative Courses):** (none — selecting an unexpanded node triggers UC-2 rather than entering UC-3)
* **Success Outcome (Postconditions):** The expanded node's overview and neighbours are displayed, and its progress state is at least visited (saved when changed).
* **Clean Architecture Mapping:**
  * **Controller:** `OpenNodeController`
  * **Input Boundary + Data:** `OpenNodeInputBoundary` / `OpenNodeInputData(String nodeId)`
  * **Interactor:** `OpenNodeInteractor`
  * **Data Access Interface:** `TopicRepository`
  * **Output Boundary + Data:** `OpenNodeOutputBoundary` / `OpenNodeOutputData(NodeDto node, List<NodeDto> prereqs, List<NodeDto> children)`
  * **Presenter + ViewModels:** `OpenNodePresenter` / `NodeDetailViewModel` (shows the node), `TopicViewModel` (updates the node's visited state)
  * **Entities:** `Topic`, `ConceptNode`
* **Relevant spec IDs:** P1, P2, C5, N4

---

### UC-4: Regenerate a Concept's Overview

* **Primary Actor:** Student
* **Secondary Actors (Gateways / Data Access):** `LLMGateway`, `TopicRepository`
* **Preconditions:** The selected node has been expanded and already has an overview.
* **Trigger:** The user chooses to regenerate the overview of a concept node.
* **Input:** The selected concept node identifier.
* **Output:** The new overview text, replacing the old one; all prerequisites and children remain unchanged.
* **Main Success Scenario (Primary Course):**
  1. The user chooses to regenerate the overview of an expanded node.
  2. The system retrieves the node's title and collects the titles of its current direct children (only) from the topic as context.
  3. The system requests a new overview from the external language model service.
  4. The system replaces the node's stored overview with the new one, leaving its prerequisites and children untouched.
  5. The system saves the graph and provides the new overview for display.
* **Extensions (Alternative Courses):**
  * **3a. Service failure / timeout / malformed or empty content (N6):** Retry briefly; if still failing, alert the user and keep the existing overview unchanged.
* **Success Outcome (Postconditions):** The node's overview is replaced by the regenerated text, its neighbours are unchanged, and the graph is saved.
* **Clean Architecture Mapping:**
  * **Controller:** `RegenerateOverviewController`
  * **Input Boundary + Data:** `RegenerateOverviewInputBoundary` / `RegenerateOverviewInputData(String nodeId)` *(Interactor retrieves current children's titles from `Topic`)*
  * **Interactor:** `RegenerateOverviewInteractor`
  * **Data Access Interfaces:** `LLMGateway`, `TopicRepository`, plus a `ContextBuilder`
  * **Output Boundary + Data:** `RegenerateOverviewOutputBoundary` (extends `LLMOutputBoundary`) / `RegenerateOverviewOutputData(String nodeId, String overview)`
  * **Presenter + ViewModels:** `RegenerateOverviewPresenter` / `NodeDetailViewModel` (shows the new overview), `TopicViewModel` (the graph's copy of the node)
  * **Entities:** `Topic`, `ConceptNode`
* **Relevant spec IDs:** C14, C15, C16, C17, C12, N4, N5, N6

---

### UC-5: Rename a Concept Node

* **Primary Actor:** Student
* **Secondary Actors (Data Access):** `TopicRepository`
* **Preconditions:** The selected concept node exists.
* **Trigger:** The user chooses to rename a concept node and enters a new title.
* **Input:** The selected node identifier and the new title.
* **Output:** The node's identifier and updated title.
* **Main Success Scenario (Primary Course):**
  1. The user chooses to rename a node and enters a new title.
  2. The system validates that the new title is not blank.
  3. The system updates the node's title.
  4. The system saves the graph and provides the updated title for display.
* **Extensions (Alternative Courses):**
  * **2a. Blank title:** The system rejects the request and alerts the user that the title cannot be empty.
* **Success Outcome (Postconditions):** The node's title is updated and the graph is saved.
* **Clean Architecture Mapping:**
  * **Controller:** `RenameNodeController`
  * **Input Boundary + Data:** `RenameNodeInputBoundary` / `RenameNodeInputData(String nodeId, String newTitle)`
  * **Interactor:** `RenameNodeInteractor`
  * **Data Access Interface:** `TopicRepository`
  * **Output Boundary + Data:** `RenameNodeOutputBoundary` / `RenameNodeOutputData(String nodeId, String newTitle)`
  * **Presenter + ViewModels:** `RenameNodePresenter` / `TopicViewModel`, `NodeDetailViewModel`
  * **Entities:** `Topic`, `ConceptNode`
* **Relevant spec IDs:** C6, N4

---

### UC-6: Manually Add a Child Concept

* **Primary Actor:** Student
* **Secondary Actors (Data Access):** `TopicRepository`
* **Preconditions:** The selected parent concept node exists.
* **Trigger:** The user chooses to manually add a child concept under a selected node and enters the child's title.
* **Input:** The selected parent node identifier and the new child's title.
* **Output:** The newly created child node's details and `"builds on"` edge attached under the parent.
* **Main Success Scenario (Primary Course):**
  1. The user chooses to add a child concept and enters its title.
  2. The system validates that the title is not blank.
  3. The system creates a new concept node (unvisited and unexpanded) and attaches it via a directed `"builds on"` hierarchy edge under the selected parent without modifying or regenerating the parent's overview.
  4. The system saves the graph and provides the updated graph structure for display.
* **Extensions (Alternative Courses):**
  * **2a. Blank title:** The system rejects the request and alerts the user.
* **Success Outcome (Postconditions):** A new unexpanded child node is attached under the parent, the parent's overview is unchanged, and the graph is saved.
* **Clean Architecture Mapping:**
  * **Controller:** `AddChildNodeController`
  * **Input Boundary + Data:** `AddChildNodeInputBoundary` / `AddChildNodeInputData(String parentId, String childTitle)`
  * **Interactor:** `AddChildNodeInteractor`
  * **Data Access Interface:** `TopicRepository`
  * **Output Boundary + Data:** `AddChildNodeOutputBoundary` / `AddChildNodeOutputData(NodeDto newNode, EdgeDto newEdge)`
  * **Presenter + ViewModels:** `AddChildNodePresenter` / `TopicViewModel`, `NodeDetailViewModel`
  * **Entities:** `Topic`, `ConceptNode`, `Edge`
* **Relevant spec IDs:** R1, R2, C7, C17, N4

---

### UC-7: Delete a Concept Node

* **Primary Actor:** Student
* **Secondary Actors (Data Access):** `TopicRepository`
* **Preconditions:** The selected node exists and is not the topic root.
* **Trigger:** The user chooses to delete a non-root concept node.
* **Input:** The node identifier to delete and the user's confirmation flag.
* **Output:** The identifiers of all removed nodes (and updated graph structure) or a warning listing the titles of nodes that will be removed.
* **Main Success Scenario (Primary Course):**
  1. The user chooses to delete a node.
  2. The system determines the deletion impact: the selected node itself and every node that would no longer be connected to the root (following edges in either direction) once the node and its incident edges are removed.
  3. The system warns the user, listing exactly what will be removed.
  4. The user confirms the deletion.
  5. The system deletes the node, all edges having it as an endpoint (both to its parents and to its children), every node no longer connected to the root, and their associated conversations in a single atomic transaction.
  6. The system refreshes the display.
* **Extensions (Alternative Courses):**
  * **2a. Attempt to delete the root (G5):** The system rejects the request and alerts the user (the root can never be deleted).
  * **3a. The user cancels the warning:** Nothing is changed.
* **Success Outcome (Postconditions):** The selected node, all edges incident to it, any nodes disconnected from the root, and their associated conversations are atomically removed from the graph and persistent storage.
* **Clean Architecture Mapping:**
  * **Controller:** `DeleteNodeController`
  * **Input Boundary + Data:** `DeleteNodeInputBoundary` / `DeleteNodeInputData(String nodeId, boolean confirmed)`
  * **Interactor:** `DeleteNodeInteractor`
  * **Data Access Interface:** `TopicRepository` (executes `deleteNodes(Set<String> nodeIds)` atomically; the nodes' edges and conversations go with them through the database's cascading deletes)
  * **Output Boundary + Data:** `DeleteNodeOutputBoundary` / `DeleteNodeOutputData(List<String> removedNodeIds)`; `prepareConfirmationView(String targetNodeId, List<DeleteConfirmationData> nodesToRemove)` with `DeleteConfirmationData(String nodeId, String title)`
  * **Presenter + ViewModels:** `DeleteNodePresenter` / `TopicViewModel` (removes the nodes, or holds the pending confirmation and its target id), `NodeDetailViewModel` and `ConversationViewModel` (drop what belonged to removed nodes)
  * **Entities:** `Topic`, `ConceptNode`, `Edge`
* **Relevant spec IDs:** G5, R2, G23, N4

---

### UC-8: Toggle Mastery of a Concept Node

* **Primary Actor:** Student
* **Secondary Actors (Data Access):** `TopicRepository`
* **Preconditions:** The selected concept node exists and has already been visited (`state` is `VISITED` or `MASTERED`).
* **Trigger:** The user chooses to mark a visited node as mastered, or to unmark a mastered node.
* **Input:** The selected node identifier.
* **Output:** The node's identifier and updated progress state (`VISITED` or `MASTERED`).
* **Main Success Scenario (Primary Course):**
  1. The user chooses to mark a visited node mastered (or to unmark it).
  2. The system verifies the node is not unvisited and toggles the node's state strictly between visited and mastered without cascading up or down.
  3. The system saves the graph.
  4. The system provides the updated progress state for dual visual encoding (icon and colour).
* **Extensions (Alternative Courses):**
  * **2a. Attempt to toggle an unvisited node:** The system rejects the transition and alerts the user that the concept must be visited first. *(Note: Whether unvisited nodes may transition directly to mastered remains open for final team confirmation.)*
* **Success Outcome (Postconditions):** Only the selected node's state changed between visited and mastered; no parent or child was affected, and the graph is saved.
* **Clean Architecture Mapping:**
  * **Controller:** `ToggleMasteryController`
  * **Input Boundary + Data:** `ToggleMasteryInputBoundary` / `ToggleMasteryInputData(String nodeId)`
  * **Interactor:** `ToggleMasteryInteractor`
  * **Data Access Interface:** `TopicRepository`
  * **Output Boundary + Data:** `ToggleMasteryOutputBoundary` / `ToggleMasteryOutputData(String nodeId, String newState)`
  * **Presenter + ViewModels:** `ToggleMasteryPresenter` / `TopicViewModel`, `NodeDetailViewModel`
  * **Entities:** `Topic`, `ConceptNode`
* **Relevant spec IDs:** P1, P2, P4, P5, N4

---

### UC-9: Open a Node Conversation (Load History)

* **Primary Actor:** Student
* **Secondary Actors (Data Access):** `ConversationRepository`
* **Preconditions:** The selected concept node exists; it may have an empty or non-empty conversation.
* **Trigger:** The user opens the conversation panel for a concept node.
* **Input:** The selected concept node identifier.
* **Output:** The node's conversation messages as plain DTOs in chronological order (or an empty list).
* **Main Success Scenario (Primary Course):**
  1. The user opens the conversation for a concept node.
  2. The system lazily retrieves the node's stored conversation messages in chronological order.
  3. The system provides the messages for display, or an empty state if there are none.
* **Extensions (Alternative Courses):** (none required)
* **Success Outcome (Postconditions):** The node's conversation history is displayed.
* **Clean Architecture Mapping:**
  * **Controller:** `OpenConversationController`
  * **Input Boundary + Data:** `OpenConversationInputBoundary` / `OpenConversationInputData(String nodeId)`
  * **Interactor:** `OpenConversationInteractor`
  * **Data Access Interface:** `ConversationRepository`
  * **Output Boundary + Data:** `OpenConversationOutputBoundary` / `OpenConversationOutputData(ConversationDto conversation)`
  * **Presenter + ViewModel:** `OpenConversationPresenter` / `ConversationViewModel`
  * **Entities:** `Conversation`, `Message`
* **Relevant spec IDs:** Q4

---

### UC-10: Ask a Follow-up Question

* **Primary Actor:** Student
* **Secondary Actors (Gateways / Data Access):** `LLMGateway`, `TopicRepository`, `ConversationRepository`
* **Preconditions:** The concept node's conversation is open.
* **Trigger:** The user submits a follow-up question about the concept node.
* **Input:** The selected node identifier and the question text.
* **Output:** Both the user message and the formatted assistant answer for display.
* **Main Success Scenario (Primary Course):**
  1. The user submits a follow-up question about the node.
  2. The system validates that the question is not blank and retrieves the node's title, overview, and recent conversation history (truncated to fit context-window limits).
  3. The system requests an answer from the external language model service, anchored with the node's concept and overview.
  4. Once the answer is received, the system appends both the user's question and the assistant's answer together to the node's conversation and saves it.
  5. The system provides the new question-and-answer turn for display.
* **Extensions (Alternative Courses):**
  * **2a. Blank question:** The system ignores or rejects the empty submission without calling the service.
  * **3a. Service failure / timeout / malformed or empty content (N6):** The system retries briefly; if still failing, the system alerts the user, records nothing in the conversation history (preventing duplicate messages on retry), and preserves the user's question text in the input field.
* **Success Outcome (Postconditions):** The question and the answer are atomically appended to the node's conversation and saved.
* **Clean Architecture Mapping:**
  * **Controller:** `AskQuestionController`
  * **Input Boundary + Data:** `AskQuestionInputBoundary` / `AskQuestionInputData(String nodeId, String questionText)`
  * **Interactor:** `AskQuestionInteractor`
  * **Data Access Interfaces:** `LLMGateway`, `TopicRepository`, `ConversationRepository`, plus a `ContextBuilder`
  * **Output Boundary + Data:** `AskQuestionOutputBoundary` (extends `LLMOutputBoundary`) / `AskQuestionOutputData(String nodeId, MessageDto question, MessageDto answer)`
  * **Presenter + ViewModel:** `AskQuestionPresenter` / `ConversationViewModel`
  * **Entities:** `Topic`, `ConceptNode`, `Conversation` (calls `getRecentMessages(n)`), `Message`
* **Relevant spec IDs:** Q4, N5, N6, N7

---

### UC-11: Configure API Settings

* **Primary Actor:** Student
* **Secondary Actors (Data Access):** `SettingsGateway`
* **Preconditions:** None.
* **Trigger:** The user opens the settings to view or update their API provider settings.
* **Input:** The base URL, model name, and (optionally) a new API key.
* **Output:** The saved base URL and model name and whether an API key is saved (never the key itself), and a confirmation once the settings are saved.
* **Main Success Scenario (Primary Course):**
  1. The user opens the settings.
  2. The system shows the saved base URL and model name, and whether an API key is saved (never the key itself).
  3. The user updates the base URL, model name and, optionally, the API key, and confirms.
  4. The system validates that the base URL and model name are not blank, and that an API key is available: either the newly entered one, or the saved one if the key field was left blank.
  5. The system stores the settings in local configuration storage, keeping the saved API key if no new one was entered, and never logging the API key.
  6. The new settings apply to all subsequent requests to the language model service.
  7. The system confirms that the settings were saved.
* **Extensions (Alternative Courses):**
  * **2a. No settings have been saved yet:** The system shows an empty form and indicates that no API key is saved.
  * **2b. The saved settings cannot be read:** The system alerts the user and shows an empty form.
  * **4a. The base URL or model name is blank, or no API key is available:** The system alerts the user to provide the missing value; nothing is saved.
  * **5a. The settings cannot be written:** The system alerts the user with a clear error and does not crash.
* **Success Outcome (Postconditions):** The settings are stored locally, the API key is kept or replaced as entered, and all subsequent language model requests use the new settings.
* **Clean Architecture Mapping:**
  * **Controller:** `SettingsController`
  * **Input Boundary + Data:** `SettingsInputBoundary` (`loadSettings()`, `execute(SettingsInputData)`) / `SettingsInputData(String baseUrl, String modelName, String apiKey)` (`apiKey` may be blank to keep the saved key)
  * **Interactor:** `SettingsInteractor`
  * **Data Access Interface:** `SettingsGateway` (`loadSettings()`, `saveSettings(ProviderSettings)`)
  * **Output Boundary + Data:** `SettingsOutputBoundary` (`prepareCurrentSettingsView`, `prepareSuccessView`, `prepareFailView`) / `SettingsOutputData(String baseUrl, String modelName, boolean hasApiKey)`
  * **Presenter + ViewModel:** `SettingsPresenter` / `SettingsViewModel`
  * **Entities:** none

* **Relevant spec IDs:** N1, N2, N10, N9

---

### UC-12: Persist the Topic Graph (Autosave)

* **Primary Actor:** System (invoked implicitly by every mutating use case)
* **Secondary Actors (Data Access):** `TopicRepository`
* **Preconditions:** A topic is open and has just been changed by another use case.
* **Trigger:** Any successful change to the topic graph (create, expand, open/mark-visited, regenerate, rename, add child, delete, or toggle mastery).
* **Input:** The current topic graph.
* **Output:** A confirmed, durable write of the graph to local storage.
* **Main Success Scenario (Primary Course):**
  1. A mutating use case completes its changes.
  2. The system serializes the topic's nodes, edges, and progress states.
  3. The system writes them durably to local storage.
* **Extensions (Alternative Courses):**
  * **3a. Write failure:** The system alerts the user and keeps the in-memory graph intact.
* **Success Outcome (Postconditions):** The topic graph is durably saved after every change and persists across application sessions.
* **Clean Architecture Mapping:**
  * **Interface:** `TopicRepository` (`save(Topic)`)
  * **Implemented by:** `JdbcTopicRepository` (in `data_access/`)
  * **Called by:** The interactors of UC-1, 2, 3, 4, 5, 6, 7, 8
* **Relevant spec IDs:** N3, N4, X5

---

### UC-13: Load a Saved Topic (Resume)

* **Primary Actor:** Student
* **Secondary Actors (Data Access):** `TopicRepository`
* **Preconditions:** At least one saved topic exists, and the startup launcher is shown.
* **Trigger:** The user selects a saved topic from the startup launcher.
* **Input:** The selected topic identifier.
* **Output:** The reconstructed topic graph as a `TopicDto` (plain node and edge DTOs) for display.
* **Main Success Scenario (Primary Course):**
  1. The user selects a saved topic.
  2. The system reads the topic and reconstructs its concepts, `"builds on"` edges and progress states (conversations are loaded later, when opened).
  3. The system provides the reconstructed graph for display.
* **Extensions (Alternative Courses):**
  * **2a. The saved data is corrupted or cannot be read:** The system alerts the user on the startup launcher, which stays on screen, without crashing.
  * **3a. Another topic was open:** The node details and conversation shown for the previous topic are cleared.
* **Success Outcome (Postconditions):** The selected saved topic graph is loaded and ready to navigate.
* **Clean Architecture Mapping:**
  * **Controller:** `LoadTopicController`
  * **Input Boundary + Data:** `LoadTopicInputBoundary` / `LoadTopicInputData(String topicId)`
  * **Interactor:** `LoadTopicInteractor`
  * **Data Access Interface:** `TopicRepository`
  * **Output Boundary + Data:** `LoadTopicOutputBoundary` / `LoadTopicOutputData(TopicDto topic)`
  * **Presenter + ViewModels:** `LoadTopicPresenter` / `TopicViewModel` (shows the graph), `NodeDetailViewModel` and `ConversationViewModel` (reset to empty), `StartupViewModel` (error message), `ViewManagerModel` (switches to the graph screen)
  * **Entities:** `Topic`, `ConceptNode`, `Edge`
* **Relevant spec IDs:** G1, N3, N4, X5

---

### UC-14: Initialize Application Workspace & Manage Storage Locks

* **Primary Actor:** System (invoked at application startup and shutdown)
* **Secondary Actors (Data Access):** `StorageSession`, `TopicRepository`
* **Preconditions:** The application is launching.
* **Trigger:** Application startup and exit.
* **Input:** None.
* **Output:** A startup launcher view model offering "New Topic" alongside all saved topics.
* **Main Success Scenario (Primary Course):**
  1. On startup, the system checks that no other instance of the application is running and claims the single-instance lock.
  2. The system lists all saved topics.
  3. The system presents the startup launcher: create a new topic (UC-1), or resume a saved topic (UC-13).
  4. When the user exits, the system releases the single-instance lock.
* **Extensions (Alternative Courses):**
  * **1a. Another instance is already running:** The system tells the user that Irminsul is already running, and exits.
  * **1b. A previous instance crashed:** Its lock was released automatically, so startup continues normally.
  * **2a. No saved topics exist:** The launcher offers only "create a new topic."
* **Success Outcome (Postconditions):** Exactly one instance runs, and the user can reach every saved topic.
* **Clean Architecture Mapping:**
  * **Controller:** `StartupController`
  * **Input Boundary + Data:** `StartupInputBoundary` (`execute(StartupInputData)`, `shutdown()`) / `StartupInputData()`
  * **Interactor:** `StartupInteractor`
  * **Data Access Interfaces:** `StorageSession` (`acquireInstanceLock()`, `releaseInstanceLock()`), `TopicRepository` (`listTopics()`)
  * **Output Boundary + Data:** `StartupOutputBoundary` (`prepareSuccessView`, `prepareFailView`, `prepareInstanceExistView()` for the already-running case) / `StartupOutputData(List<TopicSummary> summaries)`
  * **Presenter + ViewModel:** `StartupPresenter` / `StartupViewModel`
  * **Entities:** none
* **Relevant spec IDs:** G1, N3, N4, X5

---

## 4. Clean Architecture Package Layout & Class Checklist

> **Repository Package Conventions (Strict Dependency Rule):**
> * `entity/`: Domain entities
> * `use_case/<use_case>/`: Interactor, Input/Output Boundaries, Input/Output Data, and Gateway Interfaces (`use_case/gateway/`)
> * `interface_adapter/<use_case>/`: Controller and Presenter; `interface_adapter/view_model/`: shared view models and view states
> * `data_access/`: Repository and external service implementations (`JdbcTopicRepository`, `JdbcConversationRepository`, `FileStorageSession`, `OpenAiLlmGateway`, `LocalSettingsGateway`)
> * `view/` & `app/`: JavaFX views and dependency wiring (`Main`, `IrminsulApp`)

| Use Case | `use_case/` Layer Classes | `interface_adapter/` Layer Classes |
| --- | --- | --- |
| **UC-1 Create Topic** | `CreateTopicInputBoundary` · `CreateTopicInputData` · `CreateTopicInteractor` · `CreateTopicOutputBoundary` · `CreateTopicOutputData` | `CreateTopicController` · `CreateTopicPresenter` (`TopicViewModel`, `ViewManagerModel`) |
| **UC-2 Expand Node** | `ExpandNodeInputBoundary` · `ExpandNodeInputData` · `ExpandNodeInteractor` · `ExpandNodeOutputBoundary` · `ExpandNodeOutputData` | `ExpandNodeController` · `ExpandNodePresenter` (`TopicViewModel`, `NodeDetailViewModel`) |
| **UC-3 Open Expanded Node** | `OpenNodeInputBoundary` · `OpenNodeInputData` · `OpenNodeInteractor` · `OpenNodeOutputBoundary` · `OpenNodeOutputData` | `OpenNodeController` · `OpenNodePresenter` (`NodeDetailViewModel`, `TopicViewModel`) |
| **UC-4 Regenerate Overview** | `RegenerateOverviewInputBoundary` · `RegenerateOverviewInputData` · `RegenerateOverviewInteractor` · `RegenerateOverviewOutputBoundary` · `RegenerateOverviewOutputData` | `RegenerateOverviewController` · `RegenerateOverviewPresenter` (`NodeDetailViewModel`, `TopicViewModel`) |
| **UC-5 Rename Node** | `RenameNodeInputBoundary` · `RenameNodeInputData` · `RenameNodeInteractor` · `RenameNodeOutputBoundary` · `RenameNodeOutputData` | `RenameNodeController` · `RenameNodePresenter` (`TopicViewModel`, `NodeDetailViewModel`) |
| **UC-6 Add Child Node** | `AddChildNodeInputBoundary` · `AddChildNodeInputData` · `AddChildNodeInteractor` · `AddChildNodeOutputBoundary` · `AddChildNodeOutputData` | `AddChildNodeController` · `AddChildNodePresenter` (`TopicViewModel`, `NodeDetailViewModel`) |
| **UC-7 Delete Node** | `DeleteNodeInputBoundary` · `DeleteNodeInputData` · `DeleteNodeInteractor` · `DeleteNodeOutputBoundary` · `DeleteNodeOutputData` | `DeleteNodeController` · `DeleteNodePresenter` (`TopicViewModel`, `NodeDetailViewModel`, `ConversationViewModel`) |
| **UC-8 Toggle Mastery** | `ToggleMasteryInputBoundary` · `ToggleMasteryInputData` · `ToggleMasteryInteractor` · `ToggleMasteryOutputBoundary` · `ToggleMasteryOutputData` | `ToggleMasteryController` · `ToggleMasteryPresenter` (`TopicViewModel`, `NodeDetailViewModel`) |
| **UC-9 Open Conversation** | `OpenConversationInputBoundary` · `OpenConversationInputData` · `OpenConversationInteractor` · `OpenConversationOutputBoundary` · `OpenConversationOutputData` | `OpenConversationController` · `OpenConversationPresenter` (`ConversationViewModel`) |
| **UC-10 Ask Question** | `AskQuestionInputBoundary` · `AskQuestionInputData` · `AskQuestionInteractor` · `AskQuestionOutputBoundary` · `AskQuestionOutputData` | `AskQuestionController` · `AskQuestionPresenter` (`ConversationViewModel`) |
| **UC-11 Configure Settings** | `SettingsInputBoundary` · `SettingsInputData` · `SettingsInteractor` · `SettingsOutputBoundary` · `SettingsOutputData` | `SettingsController` · `SettingsPresenter` (`SettingsViewModel`) |
| **UC-12 Persist (Autosave)** | Gateway interface `TopicRepository` (in `use_case/gateway/`) | `data_access/JdbcTopicRepository` (invoked by UC-1–8 interactors) |
| **UC-13 Load Saved Topic** | `LoadTopicInputBoundary` · `LoadTopicInputData` · `LoadTopicInteractor` · `LoadTopicOutputBoundary` · `LoadTopicOutputData` | `LoadTopicController` · `LoadTopicPresenter` (`TopicViewModel`, `StartupViewModel`, `NodeDetailViewModel`, `ConversationViewModel`, `ViewManagerModel`) |
| **UC-14 Startup Workspace** | `StartupInputBoundary` · `StartupInputData` · `StartupInteractor` · `StartupOutputBoundary` · `StartupOutputData` | `StartupController` · `StartupPresenter` (`StartupViewModel`) |

**Shared Infrastructure Files (Maintained Once Across the Team)**
* `entity/`: `Topic`, `ConceptNode` (with the nested enum `States`), `Edge`, `Conversation`, `Message`
* `use_case/gateway/` (segregated per ISP): `LLMGateway`, `TopicRepository`, `ConversationRepository`, `StorageSession`, `SettingsGateway`
* `data_access/`: `OpenAiLlmGateway`, `JdbcTopicRepository`, `JdbcConversationRepository`, `FileStorageSession` (one lock file + `FileChannel.tryLock()`), `LocalSettingsGateway`; `data_access/dao/`: `TopicDao`, `NodeDao`, `EdgeDao`, `MessageDao`, `TopicRow`
* `use_case/share/`: `NodeDto`, `EdgeDto`, `TopicDto`, `MessageDto`, `ConversationDto`, `ContextBuilder`, `LLMOutputBoundary`; `use_case/exceptions/`: `RepositoryException`, `LLMException`, `MissingSettingsException`
* `interface_adapter/view_model/` shared view models: `ViewModel<T>`, `StartupViewModel`, `TopicViewModel`, `NodeDetailViewModel`, `ConversationViewModel`, `SettingsViewModel`, `ViewManagerModel`, each with a `…ViewState` record

---

## 5. Team Allocation (3 Members, 4–5 Use Cases Each + Shared)

| Member | Assigned Use Cases | Count | Focus Area |
| --- | --- | --- | --- |
| **Member 1 — Concept Construction & Expansion** | UC-1, UC-2, UC-3, UC-4 | 4 | Topic creation, one-level expansion (prerequisites + sub-concepts), viewing expanded nodes, overview regeneration |
| **Member 2 — Curation & Progress** | UC-5, UC-6, UC-7, UC-8 | 4 | Renaming, manually adding children, connectivity-based deletion, mastery state toggling |
| **Member 3 — Conversation, Settings & Persistence** | UC-9, UC-10, UC-11, UC-13, UC-14 | 5 | Node conversations, follow-up Q&A, API settings, startup workspace launcher & single-instance lock |
| **Shared / Co-led by all** | UC-12 (+ Entities + Segregated Gateway Interfaces) | 1 | Core domain model & autosave persistence foundation |