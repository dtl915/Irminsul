# Concept-Graph Study Assistant — Use Cases Specification (CSC207)

> **本文档怎么用（中文说明）**
>
> 本文件按照 Week 5 用例写作模板 + Week 6 Clean Architecture 卡片模板**两套标准融合**写成。每条用例都包含 Week 5 的七大要素（Name / Primary Actor / Preconditions / Trigger / Main Success Scenario / Extensions / Success Outcome）**以及** Week 6 的 Input / Output / Primary Course。
>
> **本次重大修订摘要（对齐团队 PR Review 与 Clean Architecture 严格边界）：**
> 1. **包结构与依赖倒置（DIP）**：接口（`TopicRepository`, `ConversationRepository`, `StorageSession`, `LLMGateway`）归属 `use_case/` 内层；`Controller` / `Presenter` / `ViewModel` 归属 `interface_adapter/`；具体实现归属 `data_access/`，与仓库现有目录对齐。
> 2. **接口隔离原则（ISP）**：将原先臃肿的 `TopicRepository` 拆分为 `TopicRepository`（图操作）、`ConversationRepository`（消息操作）与 `StorageSession`（独立存储分配与 OS 文件锁）。
> 3. **DTO 彻底净化**：`InputData` 仅接收用户原始输入（如 `nodeId`, `title`, `questionText`），祖先路径与子节点列表由 `Interactor` 自行计算；`OutputData` 仅传递基础类型与纯值 DTO（严禁传递 `Topic` / `ConceptNode` 等 Entity）。
> 4. **领域命名与技术栈对齐**：统一实体属性与方法命名（`expanded` 替代 `decomposed`，状态改用 Enum，方法名统一为 `addEdge` / `deleteNodeImpact`），所有边均为层级边（无 `edgeType` 字段）；线程与渲染契约对齐 **JavaFX**（`JavaFX Task` 与 `JavaFX Application Thread`）及 `~/.irminsul` 存储根目录。
> 5. **核心业务漏洞修复**：修复启动时由用户主动选择新建或恢复主题（解决多实例打开旧图冲突）；采用 OS 级文件锁（`FileChannel.tryLock()`）防止崩溃死锁；`UC-1` 仅在 LLM 首次拆解成功后才分配持久化存储；`UC-10` 在收到回复后原子记录一问一答（避免失败重发重复提问）；`UC-7` 在单次事务中原子删除节点、边与对话；`UC-3` 移除前置条件矛盾；`UC-6` 移除不可能成环的扩展路径；行为文本彻底剥离具体路径、毫秒数与方法调用。

---

## 1. 用例总览（14 个）

| ID | 用例名（动词短语） | Primary Actor | 主要接口 / 实体 | 建议 Lead |
| --- | --- | --- | --- | --- |
| UC-1 | Create a New Topic from a Root Concept | Student | `LLMGateway`, `TopicRepository`, `StorageSession`; `Topic`, `ConceptNode`, `Edge` | Member 1 |
| UC-2 | Expand a Concept Node (Decompose One Level) | Student | `LLMGateway`, `TopicRepository`; `Topic`, `ConceptNode`, `Edge` | Member 1 |
| UC-3 | Open a Concept Node (View & Mark Visited) | Student | `TopicRepository`; `Topic`, `ConceptNode` | Member 1 |
| UC-4 | Regenerate a Concept's Overview | Student | `LLMGateway`, `TopicRepository`; `Topic`, `ConceptNode` | Member 1 |
| UC-5 | Rename a Concept Node | Student | `TopicRepository`; `Topic`, `ConceptNode` | Member 2 |
| UC-6 | Manually Add a Child Concept | Student | `TopicRepository`; `Topic`, `ConceptNode`, `Edge` | Member 2 |
| UC-7 | Delete a Concept Node | Student | `TopicRepository`; `Topic`, `ConceptNode`, `Edge` | Member 2 |
| UC-8 | Toggle Mastery of a Concept Node | Student | `TopicRepository`; `Topic`, `ConceptNode` | Member 2 |
| UC-9 | Open a Node Conversation (Load History) | Student | `ConversationRepository`; `Conversation`, `Message` | Member 3 |
| UC-10 | Ask a Follow-up Question | Student | `LLMGateway`, `TopicRepository`, `ConversationRepository`; `Topic`, `ConceptNode`, `Conversation`, `Message` | Member 3 |
| UC-11 | Configure API Settings | Student | `SettingsGateway`, `LLMGateway` | Member 3 |
| UC-12 | Persist the Topic Graph (Autosave) | System | `TopicRepository`; `Topic` | Shared |
| UC-13 | Load a Saved Topic (Resume) | Student | `TopicRepository`, `StorageSession`; `Topic`, `ConceptNode`, `Edge` | Member 3 |
| UC-14 | Initialize Application Workspace & Manage Storage Locks | System | `StorageSession`; `Topic` | Member 3 / Shared |

> * **关于存储与状态约束的团队待定项注记**：底层数据库表结构与持久化格式（`data_access/` 实现细节）等待 Claire 的最终设计定稿；`UC-8` 中是否允许将 `UNVISITED` 节点直接标记为 `MASTERED` 待全组最终讨论决定（当前文档暂保留单向前置约束，若讨论决定放开，仅需调整 `ConceptNode` 实体规则，行为流可直接兼容）。

---

## 2. 共享基础设施与层契约（Clean Architecture 严格分层）

在动手写各自用例前，全组统一锁定仓库目录结构与层契约：

### 包目录结构（严格遵循依赖规则）
* `entity/` — 核心领域实体（零外部框架/存储依赖）：
  * `Topic` — 单个孤立主题图：`id`, `name`, `rootNodeId`, `nodes: Map<String, ConceptNode>`, `edges: List<Edge>`；核心方法 `addNode`, `addEdge`, `getChildren`, `getParents`, `deleteNodeImpact`, `removeNode`。
  * `ConceptNode` — 单个概念：`id`, `title`, `overview`, `state`（Enum: `UNVISITED`, `VISITED`, `MASTERED`）, `expanded`（boolean）；核心方法 `markVisited()`, `toggleMastered()`, `rename()`, `setOverview()`, `markExpanded()`。
  * `Edge` — 值对象 `record(fromNodeId, toNodeId)`（当前所有边均为有向层级边，暂不设 `edgeType` 字段）。
  * `Conversation` + `Message` — 每个节点 1:1 的对话线程；`Message(role, content, timestamp)`，提供 `getRecentMessages(int n)` 截取最近历史消息。
* `use_case/<use_case_name>/` — 用例业务逻辑层（拥有网关接口，实现依赖倒置）：
  * 包含 `<UseCase>InputBoundary`、`<UseCase>InputData`、`<UseCase>Interactor`、`<UseCase>OutputBoundary`、`<UseCase>OutputData`。
  * **网关接口（ISP 接口隔离拆分）**：
    * `LLMGateway` — `decomposeConcept(...)`、`regenerateOverview(...)`、`answerQuestion(...)`。
    * `TopicRepository` — `save(Topic)`, `loadTopic(String topicId)`, `deleteNodesAndConversations(Set<String> nodeIds)`（原子事务删除）。
    * `ConversationRepository` — `saveConversation(Conversation)`, `loadConversation(String nodeId)`。
    * `StorageSession` — `listSavedTopics()`, `allocateAndLock(String topicId)`, `acquireLock(String topicId)`, `releaseLock()`。
    * `SettingsGateway` — `saveSettings(...)`, `loadSettings()`。
* `interface_adapter/<use_case_name>/` — 接口适配层（连接用例与视图）：
  * 包含 `<UseCase>Controller`、`<UseCase>Presenter` 以及共享的 `<Area>ViewModel`。
  * **DTO 净化铁律**：`InputData` 仅封装用户输入的原始 ID 或文本（祖先路径、子节点标题等由 `Interactor` 从 `Topic` 实体查询）；`OutputData` 仅包含基础类型与纯值摘要（Presenter 绝不接触任何 Entity 对象）。
* `data_access/` — 外部数据与网关实现层（实现 `use_case/` 中的接口）：
  * `JdbcTopicRepository`、`JdbcConversationRepository`、`FileStorageSession`（基于 OS 级文件锁 `FileChannel.tryLock()` 管理 `~/.irminsul/topics/` 下的独立存储）、`OpenAiLlmGateway`（OpenAI Java SDK JSON 模式，内置 30s 超时与 2 次 500ms 退避静默重试）、`LocalSettingsGateway`。
* `view/` & `app/` — JavaFX 视图层与组装入口（`AppBuilder`）：
  * ViewModel 向 JavaFX 视图暴露图结构（概念节点与 `"builds on"` 层级边）、双编码进度状态（图标 + 颜色）、文本概述与对话消息列表；耗时操作在 `JavaFX Task` 后台执行，UI 刷新统一在 `JavaFX Application Thread` 上完成。

---

## 3. 详细用例

> 每条用例的 "Main Success Scenario" 为纯业务行为文本（What），不含任何 UI 组件、文件路径、毫秒数或具体代码方法名；技术细节与接口映射统一隔离在 "Clean Architecture Mapping" 中。

---

### UC-1: Create a New Topic from a Root Concept

* **Primary Actor:** Student
* **Secondary Actors (Gateways / Data Access):** `LLMGateway`, `TopicRepository`, `StorageSession`
* **Preconditions:** No topic is currently open in this application instance (one graph per app, G1).
* **Trigger:** The user chooses to start learning a new topic and enters a root concept title.
* **Input:** The root concept title.
* **Output:** The new topic's identifier, the root concept's details, its generated overview text, up to 5 generated sub-concepts, and its updated progress state (`VISITED`).
* **Main Success Scenario (Primary Course):**
  1. The user enters a root concept title and confirms.
  2. The system validates that the title is not blank.
  3. The system creates a new topic containing a single new root concept node (initially unvisited and unexpanded).
  4. The system requests a concept decomposition for the root concept from the external language model service, using the concept title as context.
  5. The system stores the returned overview (a few paragraphs, capped at about 800 words) on the root node and attaches up to 5 new sub-concepts as unvisited child nodes.
  6. The system marks the root node visited and expanded.
  7. The system allocates isolated persistent storage locked to this session and saves the new topic graph.
  8. The system provides the root's overview and its child nodes for display.
* **Extensions (Alternative Courses):**
  * **2a. Blank title:** The system rejects the request and alerts the user that the concept title cannot be empty; nothing is created.
  * **4a. More than 5 sub-concepts returned (C10):** The system requests a revised response once; if it still exceeds 5, the system accepts the response as is.
  * **4b. Zero sub-concepts returned (C11):** The system marks the root node as a leaf (expanded, no children) and provides only its overview.
  * **4c. The service fails, times out, or returns malformed/empty content (N6):** The system retries the request briefly; if it still fails, the system alerts the user with an error and allocates no storage (leaving no orphaned files behind).
* **Success Outcome (Postconditions):** A new topic exists with an expanded root node holding an overview and up to 5 child nodes, its progress state is visited, and the graph is saved in isolated storage.
* **Clean Architecture Mapping:**
  * **Controller:** `CreateTopicController` (in `interface_adapter`)
  * **Input Boundary + Data:** `CreateTopicInputBoundary` / `CreateTopicInputData(String rootConceptTitle)`
  * **Interactor:** `CreateTopicInteractor` (in `use_case`)
  * **Data Access Interfaces:** `LLMGateway`, `TopicRepository`, `StorageSession`
  * **Output Boundary + Data:** `CreateTopicOutputBoundary` / `CreateTopicOutputData(String topicId, String rootNodeId, String rootTitle, String overviewHtml, List<NodeSummary> childNodes, ProgressState state)`
  * **Presenter + ViewModel:** `CreateTopicPresenter` / `ConceptGraphViewModel`
  * **Entities:** `Topic`, `ConceptNode`, `Edge`
* **Relevant spec IDs:** G1, C1, C2, C5, C10, C11, C12, P1, N4, N5, N6, N9, X5

---

### UC-2: Expand a Concept Node (Decompose One Level)

* **Primary Actor:** Student
* **Secondary Actors (Gateways / Data Access):** `LLMGateway`, `TopicRepository`
* **Preconditions:** A topic is open; the selected concept node exists in the graph and has not yet been expanded.
* **Trigger:** The user selects an unexpanded concept node and chooses to expand it.
* **Input:** The selected concept node identifier.
* **Output:** The concept's overview text, up to 5 generated sub-concepts, and the updated progress state (`VISITED` and expanded).
* **Main Success Scenario (Primary Course):**
  1. The user chooses to expand an unexpanded concept node.
  2. The system looks up the concept's title and determines its ancestor path within the topic as context.
  3. The system requests a concept decomposition for the node from the external language model service.
  4. The system stores the returned overview on the node, creates up to 5 new unvisited child nodes in the topic, and connects them via directed hierarchy edges.
  5. The system marks the node visited and expanded, and saves the updated graph.
  6. The system provides the overview and the new child nodes for display.
* **Extensions (Alternative Courses):**
  * **3a. More than 5 sub-concepts returned (C10):** Request a revised response once; accept as is if it still exceeds 5.
  * **3b. Zero sub-concepts returned (C11):** Mark the node as a leaf (expanded, no children) and provide only its overview.
  * **3c. Service failure / timeout / malformed or empty content (N6):** Retry briefly; if still failing, alert the user with an error and leave the graph unchanged.
* **Success Outcome (Postconditions):** The selected node holds an overview and up to 5 child nodes connected by hierarchy edges, its state is visited, it is marked expanded, and the updated graph is saved.
* **Clean Architecture Mapping:**
  * **Controller:** `ExpandNodeController`
  * **Input Boundary + Data:** `ExpandNodeInputBoundary` / `ExpandNodeInputData(String nodeId)` *(Interactor computes ancestor path internally)*
  * **Interactor:** `ExpandNodeInteractor`
  * **Data Access Interfaces:** `TopicRepository`, `LLMGateway`
  * **Output Boundary + Data:** `ExpandNodeOutputBoundary` / `ExpandNodeOutputData(String nodeId, String overviewHtml, List<NodeSummary> childNodes, ProgressState state)`
  * **Presenter + ViewModel:** `ExpandNodePresenter` / `ConceptGraphViewModel`
  * **Entities:** `Topic`, `ConceptNode`, `Edge`
* **Relevant spec IDs:** C1, C2, C3, C5, C10, C11, C12, P1, N4, N5, N6, N9

---

### UC-3: Open a Concept Node (View & Mark Visited)

* **Primary Actor:** Student
* **Secondary Actors (Data Access):** `TopicRepository`
* **Preconditions:** A topic is open and the selected concept node exists in the graph.
* **Trigger:** The user selects a concept node in the graph to view its details.
* **Input:** The selected concept node identifier.
* **Output:** The node's overview (or an unexpanded prompt state), its direct child nodes, and its current progress state.
* **Main Success Scenario (Primary Course):**
  1. The user selects a concept node.
  2. The system retrieves the node's overview, expansion status, and direct child nodes.
  3. If the node is unvisited, the system marks it visited and saves the graph.
  4. The system provides the overview, child nodes, and progress state for display.
* **Extensions (Alternative Courses):**
  * **2a. The node has not been expanded yet:** The system still marks the node visited if needed, displays an empty overview placeholder with an option to expand the node (triggering UC-2), and shows any manually added children.
* **Success Outcome (Postconditions):** The node's current details are displayed, and its progress state is at least visited (saved when changed).
* **Clean Architecture Mapping:**
  * **Controller:** `OpenNodeController`
  * **Input Boundary + Data:** `OpenNodeInputBoundary` / `OpenNodeInputData(String nodeId)`
  * **Interactor:** `OpenNodeInteractor`
  * **Data Access Interface:** `TopicRepository`
  * **Output Boundary + Data:** `OpenNodeOutputBoundary` / `OpenNodeOutputData(String nodeId, String title, String overviewHtml, boolean isExpanded, List<NodeSummary> childNodes, ProgressState state)`
  * **Presenter + ViewModel:** `OpenNodePresenter` / `ConceptNodeViewModel`
  * **Entities:** `Topic`, `ConceptNode`
* **Relevant spec IDs:** P1, P2, C5, N4

---

### UC-4: Regenerate a Concept's Overview

* **Primary Actor:** Student
* **Secondary Actors (Gateways / Data Access):** `LLMGateway`, `TopicRepository`
* **Preconditions:** The selected node has been expanded and already has an overview.
* **Trigger:** The user chooses to regenerate the overview of a concept node.
* **Input:** The selected concept node identifier.
* **Output:** The new overview text, replacing the old one; the children remain unchanged.
* **Main Success Scenario (Primary Course):**
  1. The user chooses to regenerate the overview of an expanded node.
  2. The system retrieves the node's title and collects the titles of its current direct children from the topic as context.
  3. The system requests a new overview from the external language model service.
  4. The system replaces the node's stored overview with the new one, leaving its children untouched.
  5. The system saves the graph and provides the new overview for display.
* **Extensions (Alternative Courses):**
  * **3a. Service failure / timeout / malformed or empty content (N6):** Retry briefly; if still failing, alert the user and keep the existing overview unchanged.
* **Success Outcome (Postconditions):** The node's overview is replaced by the regenerated text, the children are unchanged, and the graph is saved.
* **Clean Architecture Mapping:**
  * **Controller:** `RegenerateOverviewController`
  * **Input Boundary + Data:** `RegenerateOverviewInputBoundary` / `RegenerateOverviewInputData(String nodeId)` *(Interactor retrieves child titles from `Topic`)*
  * **Interactor:** `RegenerateOverviewInteractor`
  * **Data Access Interfaces:** `LLMGateway`, `TopicRepository`
  * **Output Boundary + Data:** `RegenerateOverviewOutputBoundary` / `RegenerateOverviewOutputData(String nodeId, String overviewHtml)`
  * **Presenter + ViewModel:** `RegenerateOverviewPresenter` / `ConceptNodeViewModel`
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
  * **Presenter + ViewModel:** `RenameNodePresenter` / `ConceptGraphViewModel`
  * **Entities:** `Topic`, `ConceptNode`
* **Relevant spec IDs:** C6, N4

---

### UC-6: Manually Add a Child Concept

* **Primary Actor:** Student
* **Secondary Actors (Data Access):** `TopicRepository`
* **Preconditions:** The selected parent concept node exists.
* **Trigger:** The user chooses to manually add a child concept under a selected node and enters the child's title.
* **Input:** The selected parent node identifier and the new child's title.
* **Output:** The newly created child node's details attached under the parent.
* **Main Success Scenario (Primary Course):**
  1. The user chooses to add a child concept and enters its title.
  2. The system validates that the title is not blank.
  3. The system creates a new concept node (unvisited and unexpanded) and attaches it via a directed hierarchy edge under the selected parent without modifying or regenerating the parent's overview.
  4. The system saves the graph and provides the updated graph structure for display.
* **Extensions (Alternative Courses):**
  * **2a. Blank title:** The system rejects the request and alerts the user.
* **Success Outcome (Postconditions):** A new unexpanded child node is attached under the parent, the parent's overview is unchanged, and the graph is saved.
* **Clean Architecture Mapping:**
  * **Controller:** `AddChildNodeController`
  * **Input Boundary + Data:** `AddChildNodeInputBoundary` / `AddChildNodeInputData(String parentNodeId, String childTitle)`
  * **Interactor:** `AddChildNodeInteractor`
  * **Data Access Interface:** `TopicRepository`
  * **Output Boundary + Data:** `AddChildNodeOutputBoundary` / `AddChildNodeOutputData(String parentNodeId, String childNodeId, String childTitle, ProgressState state)`
  * **Presenter + ViewModel:** `AddChildNodePresenter` / `ConceptGraphViewModel`
  * **Entities:** `Topic`, `ConceptNode`, `Edge`
* **Relevant spec IDs:** C7, C17, N4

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
  * **Data Access Interface:** `TopicRepository` (executes `deleteNodesAndConversations(Set<String> removedNodeIds)` atomically)
  * **Output Boundary + Data:** `DeleteNodeOutputBoundary` / `DeleteNodeOutputData(Set<String> removedNodeIds)` (and `prepareConfirmationView(List<String> titlesToBeDeleted)`)
  * **Presenter + ViewModel:** `DeleteNodePresenter` / `ConceptGraphViewModel`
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
  2. The system verifies the node is not unvisited and toggles the node's state strictly between visited and mastered without cascading to parents or children.
  3. The system saves the graph.
  4. The system provides the updated progress state for dual visual encoding (icon and colour).
* **Extensions (Alternative Courses):**
  * **2a. Attempt to toggle an unvisited node:** The system rejects the transition and alerts the user that the concept must be visited first. *(Note: Whether unvisited nodes may jump directly to mastered remains open for final team confirmation.)*
* **Success Outcome (Postconditions):** Only the selected node's state changed between visited and mastered; no parent or child was affected, and the graph is saved.
* **Clean Architecture Mapping:**
  * **Controller:** `ToggleMasteryController`
  * **Input Boundary + Data:** `ToggleMasteryInputBoundary` / `ToggleMasteryInputData(String nodeId)`
  * **Interactor:** `ToggleMasteryInteractor`
  * **Data Access Interface:** `TopicRepository`
  * **Output Boundary + Data:** `ToggleMasteryOutputBoundary` / `ToggleMasteryOutputData(String nodeId, ProgressState newState)`
  * **Presenter + ViewModel:** `ToggleMasteryPresenter` / `ConceptGraphViewModel`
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
  * **Output Boundary + Data:** `OpenConversationOutputBoundary` / `OpenConversationOutputData(String nodeId, List<MessageDto> messages)`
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
  * **Data Access Interfaces:** `LLMGateway`, `TopicRepository`, `ConversationRepository`
  * **Output Boundary + Data:** `AskQuestionOutputBoundary` / `AskQuestionOutputData(String nodeId, MessageDto userMessage, MessageDto assistantMessage)`
  * **Presenter + ViewModel:** `AskQuestionPresenter` / `ConversationViewModel`
  * **Entities:** `Topic`, `ConceptNode`, `Conversation` (calls `getRecentMessages(10)`), `Message`
* **Relevant spec IDs:** Q4, N5, N6, N7

---

### UC-11: Configure API Settings

* **Primary Actor:** Student
* **Secondary Actors (Data Access):** `SettingsGateway`, `LLMGateway`
* **Preconditions:** None.
* **Trigger:** The user opens the settings and enters or updates their API provider credentials.
* **Input:** The base URL, model name, and API key.
* **Output:** A confirmation that the settings were saved and the active provider configuration was updated.
* **Main Success Scenario (Primary Course):**
  1. The user enters the base URL, model name, and API key and confirms.
  2. The system validates that the required values are not blank.
  3. The system stores the credentials in local configuration storage (without ever logging the API key).
  4. The system updates the active language model client configuration.
  5. The system confirms the settings were saved.
* **Extensions (Alternative Courses):**
  * **2a. Missing API key or base URL:** The system alerts the user to provide the missing value.
  * **3a. Failed to write the configuration:** The system alerts the user with a clear error and does not crash.
* **Success Outcome (Postconditions):** The credentials are stored locally and the active provider configuration reflects them.
* **Clean Architecture Mapping:**
  * **Controller:** `SettingsController`
  * **Input Boundary + Data:** `SettingsInputBoundary` / `SettingsInputData(String baseUrl, String modelName, String apiKey)`
  * **Interactor:** `SettingsInteractor`
  * **Data Access Interfaces:** `SettingsGateway`, `LLMGateway`
  * **Output Boundary + Data:** `SettingsOutputBoundary` / `SettingsOutputData(String confirmationMessage)`
  * **Presenter + ViewModel:** `SettingsPresenter` / `SettingsViewModel`
  * **Entities:** none
* **Relevant spec IDs:** N1, N2, N10, N9

---

### UC-12: Persist the Topic Graph (Autosave)

* **Primary Actor:** System (invoked implicitly by every mutating use case)
* **Secondary Actors (Data Access):** `TopicRepository`
* **Preconditions:** A topic is open and has just been changed by another use case; this application instance holds the active exclusive lock for the topic's storage.
* **Trigger:** Any successful change to the topic graph (create, expand, open/mark-visited, regenerate, rename, add child, delete, or toggle mastery).
* **Input:** The current topic graph.
* **Output:** A confirmed, durable write of the graph to isolated local storage.
* **Main Success Scenario (Primary Course):**
  1. A mutating use case completes its changes.
  2. The system serializes the topic's nodes, edges, and progress states.
  3. The system writes them durably to the active topic's dedicated storage.
* **Extensions (Alternative Courses):**
  * **3a. Write failure:** The system alerts the user and keeps the in-memory graph intact.
* **Success Outcome (Postconditions):** The topic graph is durably saved after every change and persists across application sessions.
* **Clean Architecture Mapping:**
  * **Interface:** `TopicRepository` (`save(Topic)`)
  * **Implemented by:** `JdbcTopicRepository` (in `data_access/`, schema finalized per Claire's persistence design)
  * **Called by:** The interactors of UC-1, 2, 3, 4, 5, 6, 7, 8
* **Relevant spec IDs:** N3, N4, X5

---

### UC-13: Load a Saved Topic (Resume)

* **Primary Actor:** Student
* **Secondary Actors (Data Access):** `TopicRepository`, `StorageSession`
* **Preconditions:** At least one saved topic exists in local storage, and the user has selected an unlocked topic from the startup launcher.
* **Trigger:** The user selects an unlocked saved topic from the startup list to resume studying.
* **Input:** The selected topic identifier.
* **Output:** The reconstructed topic graph's plain node and edge DTOs for display.
* **Main Success Scenario (Primary Course):**
  1. The user selects an unlocked saved topic from the startup list.
  2. The system acquires an exclusive session lock on that topic's storage so no other running instance can open it concurrently.
  3. The system reads the saved topic from local storage and reconstructs the nodes, hierarchy edges, and progress states (conversations remain lazy-loaded per UC-9).
  4. The system provides the reconstructed graph data for display.
* **Extensions (Alternative Courses):**
  * **2a. The topic became locked by another instance just before selection:** The system alerts the user and refreshes the startup topic list.
  * **3a. Corrupted saved data:** The system alerts the user, releases the lock, and returns to the startup launcher without crashing.
* **Success Outcome (Postconditions):** The selected saved topic graph is locked to this instance, loaded, and ready to navigate.
* **Clean Architecture Mapping:**
  * **Controller:** `LoadTopicController`
  * **Input Boundary + Data:** `LoadTopicInputBoundary` / `LoadTopicInputData(String topicId)`
  * **Interactor:** `LoadTopicInteractor`
  * **Data Access Interfaces:** `StorageSession`, `TopicRepository`
  * **Output Boundary + Data:** `LoadTopicOutputBoundary` / `LoadTopicOutputData(String topicId, String topicName, String rootNodeId, List<NodeSummary> nodes, List<EdgeDto> edges)`
  * **Presenter + ViewModel:** `LoadTopicPresenter` / `ConceptGraphViewModel`
  * **Entities:** `Topic`, `ConceptNode`, `Edge`
* **Relevant spec IDs:** G1, N3, N4, X5

---

### UC-14: Initialize Application Workspace & Manage Storage Locks

* **Primary Actor:** System (invoked at application startup and shutdown)
* **Secondary Actors (Data Access):** `StorageSession`
* **Preconditions:** The application is launching (one graph per running app instance, G1).
* **Trigger:** Application startup (and cleanup upon application exit).
* **Input:** Local storage root location.
* **Output:** A startup launcher view model listing "New Topic" alongside all saved topics (with topics currently locked by other active instances marked as locked/disabled).
* **Main Success Scenario (Primary Course):**
  1. On startup, the system scans local storage for existing saved topics and checks which ones hold active OS-level locks.
  2. The system presents the startup launcher offering the option to create a new topic (UC-1) or resume any unlocked saved topic (UC-13), while displaying currently locked topics as unavailable.
  3. When the user exits the application, the system closes the storage connection and releases the active session lock so future sessions can resume that topic.
* **Extensions (Alternative Courses):**
  * **1a. Stale lock from a previously crashed process:** Because OS-level file locks are automatically released by the operating system when a process terminates, the system detects the topic as unlocked and allows the user to resume it normally without manual cleanup.
  * **1b. No saved topics exist yet:** The system presents the startup launcher ready to create a new topic (UC-1).
* **Success Outcome (Postconditions):** Users retain predictable access to every saved topic across multiple instances without concurrent write conflicts or permanent stale locks.
* **Clean Architecture Mapping:**
  * **Controller:** `StartupController`
  * **Input Boundary + Data:** `StartupInputBoundary` / `StartupInputData()`
  * **Interactor:** `StartupInteractor`
  * **Data Access Interface:** `StorageSession` (`listSavedTopics()`, `releaseLock()`)
  * **Output Boundary + Data:** `StartupOutputBoundary` / `StartupOutputData(List<SavedTopicSummary> savedTopics)`
  * **Presenter + ViewModel:** `StartupPresenter` / `StartupViewModel`
  * **Entities:** none
* **Relevant spec IDs:** G1, N3, N4, X5

---

## 4. Clean Architecture 包结构与类文件清单（脚手架）

> **仓库包结构约定（严格遵循 Dependency Rule）**：
> * `entity/`：领域实体
> * `use_case/<use_case>/`：Interactor、Input/Output Boundary、Input/Output Data、以及网关接口（`use_case/gateway/`）
> * `interface_adapter/<use_case>/`：Controller、Presenter、ViewModel
> * `data_access/`：仓储与外部服务实现（`JdbcTopicRepository`、`JdbcConversationRepository`、`FileStorageSession`、`OpenAiLlmGateway`、`LocalSettingsGateway`）
> * `view/` & `app/`：JavaFX 界面视图与 `AppBuilder` 依赖注入组装

| Use Case | `use_case/` 层类文件 | `interface_adapter/` 层类文件 |
| --- | --- | --- |
| **UC-1 Create Topic** | `CreateTopicInputBoundary` · `CreateTopicInputData` · `CreateTopicInteractor` · `CreateTopicOutputBoundary` · `CreateTopicOutputData` | `CreateTopicController` · `CreateTopicPresenter`（共用 `ConceptGraphViewModel`） |
| **UC-2 Expand Node** | `ExpandNodeInputBoundary` · `ExpandNodeInputData` · `ExpandNodeInteractor` · `ExpandNodeOutputBoundary` · `ExpandNodeOutputData` | `ExpandNodeController` · `ExpandNodePresenter`（`ConceptGraphViewModel`） |
| **UC-3 Open Node** | `OpenNodeInputBoundary` · `OpenNodeInputData` · `OpenNodeInteractor` · `OpenNodeOutputBoundary` · `OpenNodeOutputData` | `OpenNodeController` · `OpenNodePresenter`（`ConceptNodeViewModel`） |
| **UC-4 Regenerate Overview** | `RegenerateOverviewInputBoundary` · `RegenerateOverviewInputData` · `RegenerateOverviewInteractor` · `RegenerateOverviewOutputBoundary` · `RegenerateOverviewOutputData` | `RegenerateOverviewController` · `RegenerateOverviewPresenter`（`ConceptNodeViewModel`） |
| **UC-5 Rename Node** | `RenameNodeInputBoundary` · `RenameNodeInputData` · `RenameNodeInteractor` · `RenameNodeOutputBoundary` · `RenameNodeOutputData` | `RenameNodeController` · `RenameNodePresenter`（`ConceptGraphViewModel`） |
| **UC-6 Add Child Node** | `AddChildNodeInputBoundary` · `AddChildNodeInputData` · `AddChildNodeInteractor` · `AddChildNodeOutputBoundary` · `AddChildNodeOutputData` | `AddChildNodeController` · `AddChildNodePresenter`（`ConceptGraphViewModel`） |
| **UC-7 Delete Node** | `DeleteNodeInputBoundary` · `DeleteNodeInputData` · `DeleteNodeInteractor` · `DeleteNodeOutputBoundary` · `DeleteNodeOutputData` | `DeleteNodeController` · `DeleteNodePresenter`（`ConceptGraphViewModel`） |
| **UC-8 Toggle Mastery** | `ToggleMasteryInputBoundary` · `ToggleMasteryInputData` · `ToggleMasteryInteractor` · `ToggleMasteryOutputBoundary` · `ToggleMasteryOutputData` | `ToggleMasteryController` · `ToggleMasteryPresenter`（`ConceptGraphViewModel`） |
| **UC-9 Open Conversation** | `OpenConversationInputBoundary` · `OpenConversationInputData` · `OpenConversationInteractor` · `OpenConversationOutputBoundary` · `OpenConversationOutputData` | `OpenConversationController` · `OpenConversationPresenter`（`ConversationViewModel`） |
| **UC-10 Ask Question** | `AskQuestionInputBoundary` · `AskQuestionInputData` · `AskQuestionInteractor` · `AskQuestionOutputBoundary` · `AskQuestionOutputData` | `AskQuestionController` · `AskQuestionPresenter`（`ConversationViewModel`） |
| **UC-11 Configure Settings** | `SettingsInputBoundary` · `SettingsInputData` · `SettingsInteractor` · `SettingsOutputBoundary` · `SettingsOutputData` | `SettingsController` · `SettingsPresenter`（`SettingsViewModel`） |
| **UC-12 Persist (Autosave)** | 网关接口 `TopicRepository`（位于 `use_case/gateway/`） | `data_access/JdbcTopicRepository`（由 UC-1~8 Interactor 调用） |
| **UC-13 Load Saved Topic** | `LoadTopicInputBoundary` · `LoadTopicInputData` · `LoadTopicInteractor` · `LoadTopicOutputBoundary` · `LoadTopicOutputData` | `LoadTopicController` · `LoadTopicPresenter`（`ConceptGraphViewModel`） |
| **UC-14 Startup Workspace** | `StartupInputBoundary` · `StartupInputData` · `StartupInteractor` · `StartupOutputBoundary` · `StartupOutputData` | `StartupController` · `StartupPresenter`（`StartupViewModel`） |

**共享基础设施文件（全组共同维护，只建一次）**
* `entity/`：`Topic`, `ConceptNode`, `Edge`, `Conversation`, `Message`, `ProgressState` (Enum)
* `use_case/gateway/`（遵循 ISP 接口隔离原则）：`LLMGateway`, `TopicRepository`, `ConversationRepository`, `StorageSession`, `SettingsGateway`
* `data_access/`：`OpenAiLlmGateway`（内置 30s 超时 + 2 次 500ms 退避重试）, `JdbcTopicRepository`, `JdbcConversationRepository`, `FileStorageSession`（`~/.irminsul/topics/` + `FileChannel.tryLock()`）, `LocalSettingsGateway`
* `interface_adapter/` 共享 ViewModel：`StartupViewModel`, `ConceptGraphViewModel`, `ConceptNodeViewModel`, `ConversationViewModel`, `SettingsViewModel`

---

## 5. 建议分工（3 人，每人 4–5 个用例 + 共享）

| 成员 | 负责用例 | 数量 | 主题 |
| --- | --- | --- | --- |
| **Member 1 — Concept Construction & Decomposition** | UC-1, UC-2, UC-3, UC-4 | 4 | 建图、拆解、打开节点、重生成概述（全部 LLM 拆解/概述逻辑） |
| **Member 2 — Curation & Progress** | UC-5, UC-6, UC-7, UC-8 | 4 | 重命名、手动加子节点、删除、掌握状态（纯图结构与进度，无 LLM） |
| **Member 3 — Conversation, Settings & Persistence** | UC-9, UC-10, UC-11, UC-13, UC-14 | 5 | 节点对话、追问、API 配置、启动工作区列表与存储锁加载 |
| **Shared / Co-led by all** | UC-12 (+ 实体类 + 拆分后的网关接口) | 1 | 持久化自动保存底座 |