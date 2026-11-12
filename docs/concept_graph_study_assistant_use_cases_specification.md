# Concept-Graph Study Assistant — Use Cases Specification (CSC207)

> **本文档怎么用（中文说明）**
>
> 本文件按照 Week 5 用例写作模板 + Week 6 Clean Architecture 卡片模板**两套标准融合**写成。每条用例都包含 Week 5 的七大要素（Name / Primary Actor / Preconditions / Trigger / Main Success Scenario / Extensions / Success Outcome）**以及** Week 6 的 Input / Output / Primary Course。行为文本（步骤、前置条件、扩展流）严格遵守三大铁律：不写 UI 组件名（JEditorPane / SwingWorker / JTree / SQLite / HTML）、只描述"系统做什么"而不写"底层怎么写"、每个用例独立对应一整套 Clean Architecture 类。**类名只出现在每条用例末尾的 "Clean Architecture Mapping" 一节**，与行为文本物理隔离，这样 Claire 改 Entity 方法名、Harry 改 UI，都不会让用例文本作废。
>
> 本文档已将原 Open Questions（X5 多实例隔离存储、UC-8 掌握状态单向锁、N6 网关超时与静默重试参数、N7 追问上下文截断长度、U1–U6 视图契约）**直接融合进对应的 14 个 Use Cases 中**（新增 `UC-14` 专门承接多实例并发隔离与数据库锁定逻辑），团队人数为 3 人（Member 1/2/3，填入成员姓名），每人 4–5 个独立用例 + 共享基础设施，满足"每人至少 4–6 个"的要求；分工见第 5 节，脚手架类文件清单见第 4 节。

## 1. 用例总览（14 个）

| ID | 用例名（动词短语） | Primary Actor | 主要接口 / 实体 | 建议 Lead |
| --- | --- | --- | --- | --- |
| UC-1 | Create a New Topic from a Root Concept | Student | `LLMGateway`, `TopicRepository`; `Topic`, `ConceptNode`, `Edge` | Member 1 |
| UC-2 | Expand a Concept Node (Decompose One Level) | Student | `LLMGateway`, `TopicRepository`; `ConceptNode`, `Edge` | Member 1 |
| UC-3 | Open a Concept Node (View & Mark Visited) | Student | `TopicRepository`; `ConceptNode` | Member 1 |
| UC-4 | Regenerate a Concept's Overview | Student | `LLMGateway`, `TopicRepository`; `ConceptNode` | Member 1 |
| UC-5 | Rename a Concept Node | Student | `TopicRepository`; `ConceptNode` | Member 2 |
| UC-6 | Manually Add a Child Concept | Student | `TopicRepository`; `ConceptNode`, `Edge` | Member 2 |
| UC-7 | Delete a Concept Node | Student | `TopicRepository`; `Topic`, `ConceptNode`, `Edge`, `Conversation` | Member 2 |
| UC-8 | Toggle Mastery of a Concept Node | Student | `TopicRepository`; `ConceptNode` | Member 2 |
| UC-9 | Open a Node Conversation (Load History) | Student | `TopicRepository`; `Conversation`, `Message` | Member 3 |
| UC-10 | Ask a Follow-up Question | Student | `LLMGateway`, `TopicRepository`; `Conversation`, `Message` | Member 3 |
| UC-11 | Configure API Settings | Student | (config file), `LLMGateway` | Member 3 |
| UC-12 | Persist the Topic Graph (Autosave) | System | `TopicRepository`; `Topic` | Shared |
| UC-13 | Load a Saved Topic (Resume) | Student | `TopicRepository`; `Topic` | Member 3 |
| UC-14 | Allocate Isolated Topic Storage on Startup | System | `TopicRepository`; `Topic` | Member 3 / Shared |

> * **UC-12（自动保存）**与 **UC-14（多实例隔离存储分配）**为支撑性/系统启动用例：前者在所有修改型用例成功时隐式调用，后者在启动多个应用实例时保证每个实例独占独立存储与会话锁，防止并发写入冲突。

## 2. 共享基础设施与层契约（全组统一命名）

在动手写各自用例前，先锁定以下接口和实体命名（对应 `data_structure.md` 与 MVP Spec 的技术栈）：

**实体（Entities，无 UI / 无持久化知识）**
* `Topic` — 单个孤立主题图：`id`, `name`, `rootNodeId`, `nodes: Map<String, ConceptNode>`, `edges: List<Edge>`；方法 `addNode`, `addHierarchyEdge`, `getChildren`, `getParents`, `checkDeleteImpact`, `removeEdge`, `removeNode`, `isRemovable`。
* `ConceptNode` — 单个概念：`id`, `title`, `overview`, `state` (`UNVISITED` / `VISITED` / `MASTERED`), `decomposed`；方法 `markVisited()`, `toggleMastered()`（内部强制校验不可从 `UNVISITED` 直接转为 `MASTERED`）, `rename()`, `setOverview()`, `markDecomposed()`。
* `Edge` — 值对象 `record(fromNodeId, toNodeId, type)`，`type` 目前只有 `HIERARCHY`（`RELATED_TO` 保留给未来扩展，MVP 不产生）。
* `Conversation` + `Message` — 每个节点 1:1 的对话线程；`Message(role, content, timestamp)`，提供 `getRecentMessages(10)` 截取最近 5 轮完整问答。

**网关 / 数据访问接口（都放接口后面，JUnit 用 fake）**
* `LLMGateway` — `decomposeConcept(...)`（拆解）、`regenerateOverview(...)`、`answerQuestion(...)`（追问）。OpenAI Java SDK，可配 base URL / model / key，JSON 模式，不流式；内置单次 30s 超时与最多 2 次静默重试（每次重试前 500ms 退避）。
* `TopicRepository` — `save(Topic)`, `loadSavedTopic()`, `hasUnlockedSavedTopic()`, `allocateIsolatedStorage(String topicId)`, `releaseLock()`, `saveConversation(...)`, `loadConversation(...)`, `deleteConversation(String nodeId)`。SQLite via JDBC（每个 Topic 独立存储为 `~/.concept-graph/topics/<topic-uuid>.db` 并附带 `.lock` 会话锁）。

**每个用例的 Clean Architecture 组件命名约定**（`<UseCase>` 换成用例名）
`<UseCase>Controller` → `<UseCase>InputBoundary` + `<UseCase>InputData` → `<UseCase>Interactor` →（调用 `TopicRepository` / `LLMGateway`）→ `<UseCase>OutputBoundary` + `<UseCase>OutputData` → `<UseCase>Presenter` → `<UseCase>ViewModel`。

**工程铁律（MVP Spec "Engineering rules" & GUI 视图契约）**：
* 视图只读 ViewModel 并调用 Controller；慢活（LLM 调用）放后台线程并显示 loading；UI 更新在事件分发线程上；视图里不得出现 LLM / 文件 / 图逻辑。
* ViewModel 向视图暴露标准的树形层级结构（按创建先后排序的同级子节点）、双编码进度状态（图标 + 颜色）、文本概述以及当前节点的对话历史，保持视图渲染层与业务层完全解耦。

## 3. 详细用例

> 每条用例的 "Main Success Scenario" 是纯业务行为文本（What），不含 Swing / SQLite / HTML / 类名 / 变量名。类名与接口只出现在 "Clean Architecture Mapping"。

### UC-1: Create a New Topic from a Root Concept

* **Primary Actor:** Student User
* **Secondary Actors (Gateways / Data Access):** `LLMGateway`, `TopicRepository`
* **Preconditions:** No topic is currently open in this application instance (one graph per app, G1).
* **Trigger:** The user chooses to start learning a new topic and enters a root concept title.
* **Input:** The root concept title.
* **Output:** The new topic's root concept, its generated overview text, up to 5 generated sub-concepts (in creation order), and the updated progress state (visited).
* **Main Success Scenario (Primary Course):**
  1. The user enters a root concept title and confirms.
  2. The system validates that the title is not blank.
  3. The system creates a new topic containing a single new root concept node (initially unvisited and not yet decomposed) and allocates an isolated persistent storage instance for it.
  4. The system requests a concept decomposition for the root concept from the external language model service, using the concept title as context.
  5. The system stores the returned overview (a few paragraphs, capped at about 800 words) on the root node and attaches up to 5 new sub-concepts as unvisited child nodes in creation order.
  6. The system marks the root node visited and records that it has been decomposed.
  7. The system saves the new topic graph to its dedicated storage.
  8. The system provides the root's overview and its child nodes for display.
* **Extensions (Alternative Courses):**
  * **2a. Blank title:** The system rejects the request and alerts the user that the concept title cannot be empty; nothing is created.
  * **4a. More than 5 sub-concepts returned (C10):** The system requests a revised response once; if it still exceeds 5, the system accepts the response as is.
  * **4b. Zero sub-concepts returned (C11):** The system marks the root node as a leaf (decomposed, no children) and provides only its overview.
  * **4c. The service fails, times out (30s limit), or returns malformed/empty content (N6):** The system silently retries the request up to 2 more times (waiting 500ms before each retry, up to 3 total attempts); if all attempts fail, the system alerts the user with an error and creates nothing (the graph remains unchanged).
* **Success Outcome (Postconditions):** A new topic exists with a decomposed root node holding an overview and up to 5 child nodes, its progress state is visited, and the graph is saved in isolated storage.
* **Clean Architecture Mapping:**
  * Controller: `CreateTopicController`
  * Input Boundary + Data: `CreateTopicInputBoundary` / `CreateTopicInputData(rootConceptTitle)`
  * Interactor: `CreateTopicInteractor`
  * Data Access Interface: `TopicRepository`, `LLMGateway`
  * Output Boundary + Data: `CreateTopicOutputBoundary` / `CreateTopicOutputData(rootNode, overview, childNodes, progressState)`
  * Presenter + ViewModel: `CreateTopicPresenter` / `ConceptGraphViewModel`
  * Entities: `Topic`, `ConceptNode`, `Edge`
* **Relevant spec IDs:** G1, C1, C2, C5, C10, C11, C12, P1, N4, N5, N6, N9, X5

### UC-2: Expand a Concept Node (Decompose One Level)

* **Primary Actor:** Student User
* **Secondary Actors (Gateways / Data Access):** `LLMGateway`, `TopicRepository`
* **Preconditions:** A topic is open; the selected concept node exists in the graph and has not yet been decomposed.
* **Trigger:** The user selects an un-decomposed concept node and chooses to expand it.
* **Input:** The selected concept node and its ancestor path within the topic.
* **Output:** The concept's overview text, up to 5 generated sub-concepts (in creation order), and the updated progress state (visited and decomposed).
* **Main Success Scenario (Primary Course):**
  1. The user chooses to expand an un-decomposed concept node.
  2. The system retrieves the concept's title and its ancestor path as context.
  3. The system requests a concept decomposition for the node from the external language model service.
  4. The system stores the returned overview on the node and attaches up to 5 new sub-concepts as unvisited child nodes in creation order.
  5. The system marks the node visited and decomposed, and saves the updated graph.
  6. The system provides the overview and the new child nodes for display.
* **Extensions (Alternative Courses):**
  * **3a. More than 5 sub-concepts returned (C10):** request a revised response once; accept as is if it still exceeds 5.
  * **3b. Zero sub-concepts returned (C11):** mark the node as a leaf (decomposed, no children) and provide only its overview.
  * **3c. Service failure / timeout (30s) / malformed or empty content (N6):** silently retry up to 2 more times (with 500ms backoff between attempts); if still failing, alert the user with an error and leave the graph unchanged.
* **Success Outcome (Postconditions):** The selected node holds an overview and up to 5 child nodes, its state is visited, it is marked decomposed, and the updated graph is saved.
* **Clean Architecture Mapping:**
  * Controller: `ExpandNodeController`
  * Input Boundary + Data: `ExpandNodeInputBoundary` / `ExpandNodeInputData(nodeId, ancestorPath)`
  * Interactor: `ExpandNodeInteractor`
  * Data Access Interface: `TopicRepository`, `LLMGateway`
  * Output Boundary + Data: `ExpandNodeOutputBoundary` / `ExpandNodeOutputData(overview, childNodes, progressState)`
  * Presenter + ViewModel: `ExpandNodePresenter` / `ConceptGraphViewModel`
  * Entities: `ConceptNode`, `Edge`
* **Relevant spec IDs:** C1, C2, C3, C5, C10, C11, C12, P1, N4, N5, N6, N9

### UC-3: Open a Concept Node (View & Mark Visited)

* **Primary Actor:** Student User
* **Secondary Actors (Data Access):** `TopicRepository`
* **Preconditions:** A topic is open and the selected concept node exists and is already decomposed (or is the root).
* **Trigger:** The user selects a concept node in the graph to view it.
* **Input:** The selected concept node.
* **Output:** The node's overview, its direct child nodes (ordered by creation time), and its current progress state.
* **Main Success Scenario (Primary Course):**
  1. The user selects a concept node.
  2. The system retrieves the node's overview and its direct child nodes in creation order.
  3. If the node is unvisited, the system marks it visited and saves the graph.
  4. The system provides the overview and child nodes for display, together with the node's progress state (enabling mastery toggling).
* **Extensions (Alternative Courses):**
  * **2a. The node has no overview yet (not decomposed):** the system provides the option to expand the node instead (delegating to UC-2).
* **Success Outcome (Postconditions):** The node's overview and children are displayed, and its progress state is visited (saved when changed).
* **Clean Architecture Mapping:**
  * Controller: `OpenNodeController`
  * Input Boundary + Data: `OpenNodeInputBoundary` / `OpenNodeInputData(nodeId)`
  * Interactor: `OpenNodeInteractor`
  * Data Access Interface: `TopicRepository`
  * Output Boundary + Data: `OpenNodeOutputBoundary` / `OpenNodeOutputData(overview, childNodes, progressState)`
  * Presenter + ViewModel: `OpenNodePresenter` / `ConceptNodeViewModel`
  * Entities: `ConceptNode`
* **Relevant spec IDs:** P1, P2, C5, U5, N4

### UC-4: Regenerate a Concept's Overview

* **Primary Actor:** Student User
* **Secondary Actors (Gateways / Data Access):** `LLMGateway`, `TopicRepository`
* **Preconditions:** The selected node has been decomposed and already has an overview.
* **Trigger:** The user chooses to regenerate the overview of a concept node.
* **Input:** The selected node and the titles of its current children (as context).
* **Output:** The new overview text, replacing the old one; the children remain unchanged.
* **Main Success Scenario (Primary Course):**
  1. The user chooses to regenerate the overview of a decomposed node.
  2. The system collects the node's title and the titles of its current children as context.
  3. The system requests a new overview from the external language model service.
  4. The system replaces the node's stored overview with the new one, leaving its children untouched.
  5. The system saves the graph and provides the new overview for display.
* **Extensions (Alternative Courses):**
  * **3a. Service failure / timeout (30s) / malformed or empty content (N6):** silently retry up to 2 more times (with 500ms backoff between attempts); if still failing, alert the user and keep the existing overview unchanged.
* **Success Outcome (Postconditions):** The node's overview is replaced by the regenerated text, the children are unchanged, and the graph is saved.
* **Clean Architecture Mapping:**
  * Controller: `RegenerateOverviewController`
  * Input Boundary + Data: `RegenerateOverviewInputBoundary` / `RegenerateOverviewInputData(nodeId, childTitles)`
  * Interactor: `RegenerateOverviewInteractor`
  * Data Access Interface: `LLMGateway`, `TopicRepository`
  * Output Boundary + Data: `RegenerateOverviewOutputBoundary` / `RegenerateOverviewOutputData(overview)`
  * Presenter + ViewModel: `RegenerateOverviewPresenter` / `ConceptNodeViewModel`
  * Entities: `ConceptNode`
* **Relevant spec IDs:** C14, C15, C16, C17, C12, N4, N5, N6

### UC-5: Rename a Concept Node

* **Primary Actor:** Student User
* **Secondary Actors (Data Access):** `TopicRepository`
* **Preconditions:** The selected concept node exists.
* **Trigger:** The user chooses to rename a concept node and enters a new title.
* **Input:** The selected node and the new title.
* **Output:** The node with its updated title.
* **Main Success Scenario (Primary Course):**
  1. The user chooses to rename a node and enters a new title.
  2. The system validates that the new title is not blank.
  3. The system updates the node's title.
  4. The system saves the graph and provides the updated title for display.
* **Extensions (Alternative Courses):**
  * **2a. Blank title:** The system rejects the request and alerts the user that the title cannot be empty.
* **Success Outcome (Postconditions):** The node's title is updated and the graph is saved.
* **Clean Architecture Mapping:**
  * Controller: `RenameNodeController`
  * Input Boundary + Data: `RenameNodeInputBoundary` / `RenameNodeInputData(nodeId, newTitle)`
  * Interactor: `RenameNodeInteractor`
  * Data Access Interface: `TopicRepository`
  * Output Boundary + Data: `RenameNodeOutputBoundary` / `RenameNodeOutputData(nodeId, newTitle)`
  * Presenter + ViewModel: `RenameNodePresenter` / `ConceptGraphViewModel`
  * Entities: `ConceptNode`
* **Relevant spec IDs:** C6, N4

### UC-6: Manually Add a Child Concept

* **Primary Actor:** Student User
* **Secondary Actors (Data Access):** `TopicRepository`
* **Preconditions:** The selected parent concept node exists.
* **Trigger:** The user chooses to manually add a child concept under a selected node and enters the child's title.
* **Input:** The selected parent node and the new child's title.
* **Output:** A new, un-decomposed child node attached under the parent (appended in creation order).
* **Main Success Scenario (Primary Course):**
  1. The user chooses to add a child concept and enters its title.
  2. The system validates that the title is not blank.
  3. The system creates a new concept node (unvisited and not yet decomposed) and attaches it as a child of the selected parent without modifying or regenerating the parent's overview.
  4. The system saves the graph and provides the updated graph for display.
* **Extensions (Alternative Courses):**
  * **2a. Blank title:** The system rejects the request and alerts the user.
  * **3a. The new edge would create a cycle (G4):** the system rejects the edge and alerts the user.
* **Success Outcome (Postconditions):** A new un-decomposed child node is attached under the parent, the parent's overview is unchanged, and the graph is saved.
* **Clean Architecture Mapping:**
  * Controller: `AddChildNodeController`
  * Input Boundary + Data: `AddChildNodeInputBoundary` / `AddChildNodeInputData(parentNodeId, childTitle)`
  * Interactor: `AddChildNodeInteractor`
  * Data Access Interface: `TopicRepository`
  * Output Boundary + Data: `AddChildNodeOutputBoundary` / `AddChildNodeOutputData(newChildNode)`
  * Presenter + ViewModel: `AddChildNodePresenter` / `ConceptGraphViewModel`
  * Entities: `ConceptNode`, `Edge`
* **Relevant spec IDs:** C7, C17, G4, U5, N4

### UC-7: Delete a Concept Node

* **Primary Actor:** Student User
* **Secondary Actors (Data Access):** `TopicRepository`
* **Preconditions:** The selected node exists and is not the topic root.
* **Trigger:** The user chooses to delete a non-root concept node.
* **Input:** The node to delete and the user's confirmation.
* **Output:** The updated graph (with the selected node, every edge having it as an endpoint, any nodes no longer connected to the root, and their associated conversations removed) or a warning listing what will be removed.
* **Main Success Scenario (Primary Course):**
  1. The user chooses to delete a node.
  2. The system determines the deletion impact: the selected node itself and every node that would no longer be connected to the root (following edges in either direction) once the node and its incident edges are removed.
  3. The system warns the user, listing exactly what will be removed.
  4. The user confirms the deletion.
  5. The system deletes the node and every edge that has it as an endpoint (both to its parents and to its children), deletes every node that is no longer connected to the root, and deletes the associated conversations of all removed nodes.
  6. The system saves the graph and refreshes the display.
* **Extensions (Alternative Courses):**
  * **2a. Attempt to delete the root (G5):** The system rejects the request and alerts the user (the root can never be deleted).
  * **3a. The user cancels the warning:** Nothing is changed.
* **Success Outcome (Postconditions):** The selected node, all edges incident to it, any nodes disconnected from the root, and their associated conversations are removed from the graph, and the graph is saved.
* **Clean Architecture Mapping:**
  * Controller: `DeleteNodeController`
  * Input Boundary + Data: `DeleteNodeInputBoundary` / `DeleteNodeInputData(nodeId, confirmed)`
  * Interactor: `DeleteNodeInteractor`
  * Data Access Interface: `TopicRepository` (calls `deleteConversation(removedNodeId)` for each removed node)
  * Output Boundary + Data: `DeleteNodeOutputBoundary` / `DeleteNodeOutputData(updatedGraph)`（以及 `prepareConfirmationView(nodesToBeDeleted)`）
  * Presenter + ViewModel: `DeleteNodePresenter` / `ConceptGraphViewModel`
  * Entities: `Topic`, `ConceptNode`, `Edge`, `Conversation`
* **Relevant spec IDs:** G5, R2, G23, N4

### UC-8: Toggle Mastery of a Concept Node

* **Primary Actor:** Student User
* **Secondary Actors (Data Access):** `TopicRepository`
* **Preconditions:** The selected concept node exists and has already been visited (`state` is `VISITED` or `MASTERED`).
* **Trigger:** The user chooses to mark a visited node as mastered, or to unmark a mastered node.
* **Input:** The selected node and the requested mastery action.
* **Output:** The node's updated progress state and its dual visual progress indicator (icon + colour).
* **Main Success Scenario (Primary Course):**
  1. The user chooses to mark a visited node mastered (or to unmark it).
  2. The system verifies the node is not unvisited and toggles the node's state strictly between visited and mastered without cascading to parents or children.
  3. The system saves the graph.
  4. The system updates the node's progress indicator (dual icon and colour encoding) and provides it for display.
* **Extensions (Alternative Courses):**
  * **2a. Attempt to toggle an unvisited node:** The system rejects the transition (`ConceptNode.toggleMastered()` enforces that `UNVISITED` cannot jump directly to `MASTERED`) and alerts the user that the concept must be visited first.
* **Success Outcome (Postconditions):** Only the selected node's state changed between visited and mastered; no parent or child was affected, and the graph is saved.
* **Clean Architecture Mapping:**
  * Controller: `ToggleMasteryController`
  * Input Boundary + Data: `ToggleMasteryInputBoundary` / `ToggleMasteryInputData(nodeId)`
  * Interactor: `ToggleMasteryInteractor`
  * Data Access Interface: `TopicRepository`
  * Output Boundary + Data: `ToggleMasteryOutputBoundary` / `ToggleMasteryOutputData(nodeId, progressState)`
  * Presenter + ViewModel: `ToggleMasteryPresenter` / `ConceptGraphViewModel`
  * Entities: `ConceptNode`
* **Relevant spec IDs:** P1, P2, P4, P5, N4

### UC-9: Open a Node Conversation (Load History)

* **Primary Actor:** Student User
* **Secondary Actors (Data Access):** `TopicRepository`
* **Preconditions:** The selected concept node exists; it may have an empty or non-empty conversation.
* **Trigger:** The user opens the conversation panel for a concept node.
* **Input:** The selected node.
* **Output:** The node's conversation history, in chronological order (or an "empty" state).
* **Main Success Scenario (Primary Course):**
  1. The user opens the conversation for a concept node.
  2. The system lazily retrieves the node's stored conversation messages in chronological order.
  3. The system provides the messages for display, or an empty state if there are none.
* **Extensions (Alternative Courses):** (none required)
* **Success Outcome (Postconditions):** The node's conversation history is displayed.
* **Clean Architecture Mapping:**
  * Controller: `OpenConversationController`
  * Input Boundary + Data: `OpenConversationInputBoundary` / `OpenConversationInputData(nodeId)`
  * Interactor: `OpenConversationInteractor`
  * Data Access Interface: `TopicRepository`
  * Output Boundary + Data: `OpenConversationOutputBoundary` / `OpenConversationOutputData(messages)`
  * Presenter + ViewModel: `OpenConversationPresenter` / `ConversationViewModel`
  * Entities: `Conversation`, `Message`
* **Relevant spec IDs:** Q4

### UC-10: Ask a Follow-up Question

* **Primary Actor:** Student User
* **Secondary Actors (Gateways / Data Access):** `LLMGateway`, `TopicRepository`
* **Preconditions:** The concept node's conversation is open.
* **Trigger:** The user submits a follow-up question about the concept node.
* **Input:** The selected node and the question text.
* **Output:** The assistant's answer, formatted for display.
* **Main Success Scenario (Primary Course):**
  1. The user submits a follow-up question about the node.
  2. The system records the user's question in the node's conversation.
  3. The system requests an answer from the external language model service, anchoring the prompt with the node's title and overview and truncating history to the most recent 10 messages (5 turns) to stay within context-window limits.
  4. The system records the answer in the conversation and saves it.
  5. The system provides the answer for display.
* **Extensions (Alternative Courses):**
  * **3a. Service failure / timeout (30s) / malformed or empty content (N6):** silently retry up to 2 more times (with 500ms backoff between attempts); if still failing, alert the user and preserve their question text in the input.
* **Success Outcome (Postconditions):** The question and the answer are appended to the node's conversation and saved.
* **Clean Architecture Mapping:**
  * Controller: `AskQuestionController`
  * Input Boundary + Data: `AskQuestionInputBoundary` / `AskQuestionInputData(nodeId, questionText)`
  * Interactor: `AskQuestionInteractor`
  * Data Access Interface: `LLMGateway`, `TopicRepository`
  * Output Boundary + Data: `AskQuestionOutputBoundary` / `AskQuestionOutputData(answer)`
  * Presenter + ViewModel: `AskQuestionPresenter` / `ConversationViewModel`
  * Entities: `Conversation` (calls `getRecentMessages(10)`), `Message`
* **Relevant spec IDs:** Q4, N5, N6, N7

### UC-11: Configure API Settings

* **Primary Actor:** Student User
* **Secondary Actors (Data Access):** local configuration file (in the user's home folder)
* **Preconditions:** None.
* **Trigger:** The user opens the settings and enters or updates their API provider credentials.
* **Input:** The base URL, model name, and API key.
* **Output:** A confirmation that the settings were saved and the active provider configuration was updated.
* **Main Success Scenario (Primary Course):**
  1. The user enters the base URL, model name, and API key and confirms.
  2. The system validates that the required values are not blank.
  3. The system stores the credentials in the local configuration file (without ever logging the API key).
  4. The system updates the active language model client configuration.
  5. The system confirms the settings were saved.
* **Extensions (Alternative Courses):**
  * **2a. Missing API key or base URL:** the system alerts the user to provide the missing value.
  * **3a. Failed to write the configuration file:** the system alerts the user with a clear error and does not crash.
* **Success Outcome (Postconditions):** The credentials are stored in the user's home folder and the active provider configuration reflects them.
* **Clean Architecture Mapping:**
  * Controller: `SettingsController`
  * Input Boundary + Data: `SettingsInputBoundary` / `SettingsInputData(baseUrl, modelName, apiKey)`
  * Interactor: `SettingsInteractor`
  * Data Access Interface: (config-file gateway), `LLMGateway`
  * Output Boundary + Data: `SettingsOutputBoundary` / `SettingsOutputData(confirmation)`
  * Presenter + ViewModel: `SettingsPresenter` / `SettingsViewModel`
  * Entities: none
* **Relevant spec IDs:** N1, N2, N10, N9

### UC-12: Persist the Topic Graph (Autosave)

* **Primary Actor:** System (invoked implicitly by every mutating use case)
* **Secondary Actors (Data Access):** `TopicRepository`
* **Preconditions:** A topic is open and has just been changed by another use case; this application instance holds the active session lock for the topic's storage.
* **Trigger:** Any successful change to the topic graph (create, expand, open/mark-visited, regenerate, rename, add child, delete, toggle mastery, or a saved conversation turn).
* **Input:** The current topic graph (and, when relevant, a node's conversation).
* **Output:** A confirmed, durable write of the graph to the topic's isolated local database file.
* **Main Success Scenario (Primary Course):**
  1. A mutating use case completes its changes.
  2. The system serializes the topic's nodes, edges, progress states, and any changed conversation.
  3. The system writes them atomically to the active topic's dedicated storage file (`~/.concept-graph/topics/<topic-uuid>.db`), surviving application restarts.
* **Extensions (Alternative Courses):**
  * **3a. Write failure:** the system alerts the user and keeps the in-memory graph intact.
* **Success Outcome (Postconditions):** The topic graph (and conversations) are durably saved after every change and persist across application sessions.
* **Clean Architecture Mapping:**
  * Interface: `TopicRepository` (`save(Topic)`, `saveConversation(...)`)
  * Implemented by: `JdbcTopicRepository` (SQLite via JDBC, per-topic `.db` file)
  * Called by: the interactors of UC-1, 2, 3, 4, 5, 6, 7, 8, 10
* **Relevant spec IDs:** N3, N4, X5

### UC-13: Load a Saved Topic (Resume)

* **Primary Actor:** Student User
* **Secondary Actors (Data Access):** `TopicRepository`
* **Preconditions:** At least one unlocked saved topic database exists in local storage (`~/.concept-graph/topics/<topic-uuid>.db`).
* **Trigger:** The user opens the application and resumes the most recently saved unlocked topic (invoked after UC-14 acquires the storage lock).
* **Input:** Request to load the locked topic database assigned to this application instance (no topic selection required under G1).
* **Output:** The reconstructed topic graph (nodes, hierarchy edges, and progress states).
* **Main Success Scenario (Primary Course):**
  1. The user opens the application to resume a saved topic.
  2. The system reads the unlocked saved topic assigned to this instance from local storage.
  3. The system reconstructs the nodes, hierarchy edges, and progress states (conversations remain lazy-loaded per UC-9).
  4. The system provides the reconstructed graph for display.
* **Extensions (Alternative Courses):**
  * **2a. No unlocked saved topic exists (or all saved topic files are currently locked by other running instances):** The system starts with an empty workspace ready for UC-1 (Create a New Topic).
  * **2b. Corrupted saved data:** The system alerts the user, releases the corrupted file lock, and offers to start a new topic instead of crashing.
* **Success Outcome (Postconditions):** The saved topic graph is loaded and ready to navigate.
* **Clean Architecture Mapping:**
  * Controller: `LoadTopicController`
  * Input Boundary + Data: `LoadTopicInputBoundary` / `LoadTopicInputData()`
  * Interactor: `LoadTopicInteractor`
  * Data Access Interface: `TopicRepository` (`loadSavedTopic()`, `hasUnlockedSavedTopic()`)
  * Output Boundary + Data: `LoadTopicOutputBoundary` / `LoadTopicOutputData(topic)`
  * Presenter + ViewModel: `LoadTopicPresenter` / `ConceptGraphViewModel`
  * Entities: `Topic`, `ConceptNode`, `Edge`
* **Relevant spec IDs:** G1, N3, N4, X5

### UC-14: Allocate Isolated Topic Storage on Startup

* **Primary Actor:** System (invoked at application startup and shutdown)
* **Secondary Actors (Data Access):** `TopicRepository`
* **Preconditions:** The application is launching (one graph per running app instance, G1).
* **Trigger:** Application startup (and cleanup upon application exit).
* **Input:** Local storage directory path (`~/.concept-graph/topics/`).
* **Output:** Exclusive session lock on an existing topic database (for UC-13) or a newly allocated database path (for UC-1), preventing concurrent write conflicts across multiple running instances.
* **Main Success Scenario (Primary Course):**
  1. On startup, the system scans the local topics directory for existing topic databases.
  2. If an unlocked topic database exists, the system creates a session lock file (`.lock`) for the most recent one and binds this application instance to it (delegating to UC-13 to load).
  3. When the user exits the application, the system closes the database connection and removes the session lock file so future sessions can resume it.
* **Extensions (Alternative Courses):**
  * **2a. All existing topic databases are already locked by other running instances (or none exist yet):** The system does not touch any locked database; instead, it prepares a clean empty workspace and allocates a fresh `<topic-uuid>.db` + `.lock` pair when the user creates a new topic in UC-1.
* **Success Outcome (Postconditions):** Multiple running instances of the app operate on strictly isolated database files with zero concurrent write contention, while saved topics persist across restarts.
* **Clean Architecture Mapping:**
  * Controller: `StartupStorageController` (or invoked during `AppBuilder` initialization)
  * Input Boundary + Data: `AllocateStorageInputBoundary` / `AllocateStorageInputData(storageDir)`
  * Interactor: `AllocateStorageInteractor`
  * Data Access Interface: `TopicRepository` (`hasUnlockedSavedTopic()`, `allocateIsolatedStorage(...)`, `releaseLock()`)
  * Output Boundary + Data: `AllocateStorageOutputBoundary` / `AllocateStorageOutputData(hasExistingTopic)`
  * Presenter + ViewModel: `StartupPresenter` / `ConceptGraphViewModel`
  * Entities: `Topic`
* **Relevant spec IDs:** G1, N3, N4, X5

## 4. 每个用例 → Clean Architecture 类文件清单（脚手架）

> 默认包结构：`entity/`（实体）、`gateway/`（`LLMGateway`、`TopicRepository` 接口与实现）、`usecase/<UseCase>/`（每个用例自己的 Controller / Interactor / Boundary / Data / Presenter）、`viewmodel/`（共享 ViewModel）、`ui/`（视图，只读 ViewModel、只调 Controller）。下面的类名都省略包前缀；带 `.java` 后缀即可当文件清单直接建脚手架。

| Use Case | 需要新建的类文件（Clean Architecture） |
| --- | --- |
| UC-1 Create a New Topic | `CreateTopicController` · `CreateTopicInputBoundary` · `CreateTopicInputData` · `CreateTopicInteractor` · `CreateTopicOutputBoundary` · `CreateTopicOutputData` · `CreateTopicPresenter`（ViewModel 共用 `ConceptGraphViewModel`） |
| UC-2 Expand a Concept Node | `ExpandNodeController` · `ExpandNodeInputBoundary` · `ExpandNodeInputData` · `ExpandNodeInteractor` · `ExpandNodeOutputBoundary` · `ExpandNodeOutputData` · `ExpandNodePresenter`（`ConceptGraphViewModel`） |
| UC-3 Open a Concept Node | `OpenNodeController` · `OpenNodeInputBoundary` · `OpenNodeInputData` · `OpenNodeInteractor` · `OpenNodeOutputBoundary` · `OpenNodeOutputData` · `OpenNodePresenter`（`ConceptNodeViewModel`） |
| UC-4 Regenerate Overview | `RegenerateOverviewController` · `RegenerateOverviewInputBoundary` · `RegenerateOverviewInputData` · `RegenerateOverviewInteractor` · `RegenerateOverviewOutputBoundary` · `RegenerateOverviewOutputData` · `RegenerateOverviewPresenter`（`ConceptNodeViewModel`） |
| UC-5 Rename a Concept Node | `RenameNodeController` · `RenameNodeInputBoundary` · `RenameNodeInputData` · `RenameNodeInteractor` · `RenameNodeOutputBoundary` · `RenameNodeOutputData` · `RenameNodePresenter`（`ConceptGraphViewModel`） |
| UC-6 Manually Add a Child | `AddChildNodeController` · `AddChildNodeInputBoundary` · `AddChildNodeInputData` · `AddChildNodeInteractor` · `AddChildNodeOutputBoundary` · `AddChildNodeOutputData` · `AddChildNodePresenter`（`ConceptGraphViewModel`） |
| UC-7 Delete a Concept Node | `DeleteNodeController` · `DeleteNodeInputBoundary` · `DeleteNodeInputData` · `DeleteNodeInteractor` · `DeleteNodeOutputBoundary` · `DeleteNodeOutputData` · `DeleteNodePresenter`（`ConceptGraphViewModel`） |
| UC-8 Toggle Mastery | `ToggleMasteryController` · `ToggleMasteryInputBoundary` · `ToggleMasteryInputData` · `ToggleMasteryInteractor` · `ToggleMasteryOutputBoundary` · `ToggleMasteryOutputData` · `ToggleMasteryPresenter`（`ConceptGraphViewModel`） |
| UC-9 Open a Node Conversation | `OpenConversationController` · `OpenConversationInputBoundary` · `OpenConversationInputData` · `OpenConversationInteractor` · `OpenConversationOutputBoundary` · `OpenConversationOutputData` · `OpenConversationPresenter`（`ConversationViewModel`） |
| UC-10 Ask a Follow-up Question | `AskQuestionController` · `AskQuestionInputBoundary` · `AskQuestionInputData` · `AskQuestionInteractor` · `AskQuestionOutputBoundary` · `AskQuestionOutputData` · `AskQuestionPresenter`（`ConversationViewModel`） |
| UC-11 Configure API Settings | `SettingsController` · `SettingsInputBoundary` · `SettingsInputData` · `SettingsInteractor` · `SettingsOutputBoundary` · `SettingsOutputData` · `SettingsPresenter`（`SettingsViewModel`） |
| UC-12 Persist (Autosave) | 无 Controller / Presenter；接口 `TopicRepository` + 实现 `JdbcTopicRepository` |
| UC-13 Load a Saved Topic | `LoadTopicController` · `LoadTopicInputBoundary` · `LoadTopicInputData` · `LoadTopicInteractor` · `LoadTopicOutputBoundary` · `LoadTopicOutputData` · `LoadTopicPresenter`（`ConceptGraphViewModel`） |
| UC-14 Allocate Isolated Storage | `StartupStorageController` · `AllocateStorageInputBoundary` · `AllocateStorageInputData` · `AllocateStorageInteractor` · `AllocateStorageOutputBoundary` · `AllocateStorageOutputData` · `StartupPresenter`（`ConceptGraphViewModel`） |

**共享类文件（全组共同维护，只建一次，不重复新建）**
* 实体（`entity/`）：`Topic`, `ConceptNode`, `Edge`, `Conversation`, `Message`
* 网关（`gateway/`）：`LLMGateway`（接口）+ `OpenAiLlmGateway`（实现，含 30s 超时 + 2 次 500ms 退避重试）；`TopicRepository`（接口，含 `loadSavedTopic`, `hasUnlockedSavedTopic`, `allocateIsolatedStorage`, `releaseLock`, `deleteConversation`）+ `JdbcTopicRepository`（实现）
* 共享 ViewModel（`viewmodel/`）：`ConceptGraphViewModel`, `ConceptNodeViewModel`, `ConversationViewModel`, `SettingsViewModel`

## 5. 建议分工（3 人，每人 4–5 个用例 + 共享）

| 成员 | 负责用例 | 数量 | 主题 |
| --- | --- | --- | --- |
| **Member 1 — Concept Construction & Decomposition** | UC-1, UC-2, UC-3, UC-4 | 4 | 建图、拆解、打开节点、重生成概述（全部 LLM 拆解/概述逻辑） |
| **Member 2 — Curation & Progress** | UC-5, UC-6, UC-7, UC-8 | 4 | 重命名、手动加子节点、删除、掌握状态（纯图结构与进度，无 LLM） |
| **Member 3 — Conversation, Settings & Persistence** | UC-9, UC-10, UC-11, UC-13, UC-14 | 5 | 节点对话、追问、API 配置、多实例存储隔离与加载（LLM 对话 + 基础设施） |
| **Shared / Co-led by all** | UC-12 (+ 实体类 + `TopicRepository` / `LLMGateway` 接口) | 1 | 持久化自动保存底座 |

* 每人**独立**用例 ≥ 4（Member 1/2 各 4 个，Member 3 为 5 个），加上共享的 UC-12 后每人参与 5–6 个用例，完美符合"每人 4–6 个"的要求。
* **共享拆解逻辑**：UC-1 与 UC-2 都调用 `LLMGateway.decomposeConcept(...)`，建议 Member 1 把拆解 + 失败重试封装成可复用逻辑，避免两处重复。
* Member 1/2/3 是占位符，请把成员姓名填入后再分配；第 4 节的类文件清单可直接当作各自脚手架。