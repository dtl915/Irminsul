# Interface Adapter Layer — Class Diagrams

Package `interface_adapter`. Diagrams are Mermaid. Controllers are still empty classes;
presenters and controllers have no bodies yet, so the arrows from them to the use case
boundaries and to the view models show the intended design (Clean Architecture: the
controller calls an **input boundary**, the presenter implements an **output boundary** and
updates **view models**). Which view models a presenter updates is derived from the
`with…` methods on each `…ViewState`. Views (`GraphView`, `StartupView`) are empty and
not drawn. Use cases are numbered as in `irminsul_use_cases_specification.md`.

## 1. view_model

`ViewModel<T>` holds one immutable state and notifies listeners through
`PropertyChangeSupport`. Each screen has a view model and a record state; states are
changed only through the `with…` methods, which return a new state.

```mermaid
classDiagram
    direction LR
    class ViewModel~T~ {
        +String STATE_PROPERTY$
        -String viewName
        -T state
        +getViewName() String
        +getState() T
        +setState(T)
        +firePropertyChanged()
        +addPropertyChangeListener(PropertyChangeListener)
    }
    class StartupViewModel
    class TopicViewModel
    class NodeDetailViewModel
    class ConversationViewModel
    class SettingsViewModel
    class StartupViewState {
        <<record>>
        List~TopicSummary~ summary
        String errorMessage
        +empty()$ StartupViewState
        +withSummary(List~TopicSummary~)
        +withError(String)
    }
    class TopicViewState {
        <<record>>
        TopicDto topic
        String selectedNodeId
        String errorMessage
        DeleteConfirmationData pendingDelete
        +empty()$ TopicViewState
        +withError(String)
        +withTopic(TopicDto)
        +withNewNodes(List~NodeDto~, List~EdgeDto~)
        +withNode(NodeDto)
        +withoutNodes(Set~String~)
        +withPendingDelete(DeleteConfirmationData)
        +withSelection(String)
    }
    class NodeDetailViewState {
        <<record>>
        NodeDto openedNode
        List~NodeDto~ openedPrereqs
        List~NodeDto~ openedChildren
        String errorMessage
        +empty()$ NodeDetailViewState
        +withError(String)
        +withNode(NodeDto)
        +withAddedChildren(List~NodeDto~)
        +withAddedPrereqs(List~NodeDto~)
        +withNewOpenedNode(NodeDto, List~NodeDto~, List~NodeDto~)
        +withoutNodes(Set~String~)
    }
    class ConversationViewState {
        <<record>>
        ConversationDto conversation
        String errorMessage
        +empty()$ ConversationViewState
        +isEmpty() boolean
        +withError(String)
        +withConversation(ConversationDto)
        +withNewMessage(MessageDto)
        +withNewTurn(MessageDto, MessageDto)
        +withoutNodes(Set~String~)
    }
    class SettingsViewState {
        <<record>>
        String baseUrl
        String modelName
        boolean hasApiKey
        boolean saveConfirmed
        String errorMessage
        +empty()$ SettingsViewState
        +withLoaded(String, String, boolean)
        +withSaved(String, String, boolean)
        +withError(String)
    }
    StartupViewModel --|> ViewModel
    TopicViewModel --|> ViewModel
    NodeDetailViewModel --|> ViewModel
    ConversationViewModel --|> ViewModel
    SettingsViewModel --|> ViewModel
    StartupViewModel o-- StartupViewState
    TopicViewModel o-- TopicViewState
    NodeDetailViewModel o-- NodeDetailViewState
    ConversationViewModel o-- ConversationViewState
    SettingsViewModel o-- SettingsViewState
```

## 2. Controllers and presenters

### UC-14 Initialize Application Workspace & Manage Storage Locks (`startup`)

```mermaid
classDiagram
    direction LR
    class StartupController
    class StartupPresenter
    class StartupInputBoundary { <<interface>> }
    class StartupOutputBoundary { <<interface>> }
    StartupController ..> StartupInputBoundary
    StartupPresenter ..|> StartupOutputBoundary
    StartupPresenter ..> StartupViewModel
```

### UC-1 Create a New Topic from a Root Concept (`create_topic`)

```mermaid
classDiagram
    direction LR
    class CreateTopicController
    class CreateTopicPresentor
    class CreateTopicInputBoundary { <<interface>> }
    class CreateTopicOutputBoundary { <<interface>> }
    CreateTopicController ..> CreateTopicInputBoundary
    CreateTopicPresentor ..|> CreateTopicOutputBoundary
    class LLMOutputBoundary { <<interface>> }
    CreateTopicOutputBoundary --|> LLMOutputBoundary
    CreateTopicPresentor ..> TopicViewModel
```

### UC-13 Load a Saved Topic (Resume) (`load_topic`)

```mermaid
classDiagram
    direction LR
    class LoadTopicController
    class LoadTopicPresenter
    class LoadTopicInputBoundary { <<interface>> }
    class LoadTopicOutputBoundary { <<interface>> }
    LoadTopicController ..> LoadTopicInputBoundary
    LoadTopicPresenter ..|> LoadTopicOutputBoundary
    LoadTopicPresenter ..> TopicViewModel
```

### UC-3 Open an Expanded Concept Node (View & Mark Visited) (`open_node`)

```mermaid
classDiagram
    direction LR
    class OpenNodeController
    class OpenNodePresenter
    class OpenNodeInputBoundary { <<interface>> }
    class OpenNodeOutputBoundary { <<interface>> }
    OpenNodeController ..> OpenNodeInputBoundary
    OpenNodePresenter ..|> OpenNodeOutputBoundary
    OpenNodePresenter ..> NodeDetailViewModel
    OpenNodePresenter ..> TopicViewModel
```

### UC-2 Expand a Concept Node (One Level) (`expand_node`)

```mermaid
classDiagram
    direction LR
    class ExpandNodeController
    class ExpandNodePresenter
    class ExpandNodeInputBoundary { <<interface>> }
    class ExpandNodeOutputBoundary { <<interface>> }
    ExpandNodeController ..> ExpandNodeInputBoundary
    ExpandNodePresenter ..|> ExpandNodeOutputBoundary
    class LLMOutputBoundary { <<interface>> }
    ExpandNodeOutputBoundary --|> LLMOutputBoundary
    ExpandNodePresenter ..> TopicViewModel
    ExpandNodePresenter ..> NodeDetailViewModel
```

### UC-6 Manually Add a Child Concept (`add_child_node`)

```mermaid
classDiagram
    direction LR
    class AddChildNodeController
    class AddChildNodePresenter
    class AddChildNodeInputBoundary { <<interface>> }
    class AddChildNodeOutputBoundary { <<interface>> }
    AddChildNodeController ..> AddChildNodeInputBoundary
    AddChildNodePresenter ..|> AddChildNodeOutputBoundary
    AddChildNodePresenter ..> TopicViewModel
    AddChildNodePresenter ..> NodeDetailViewModel
```

### UC-7 Delete a Concept Node (`delete_node`)

```mermaid
classDiagram
    direction LR
    class DeleteNodeController
    class DeleteNodePresenter
    class DeleteNodeInputBoundary { <<interface>> }
    class DeleteNodeOutputBoundary { <<interface>> }
    DeleteNodeController ..> DeleteNodeInputBoundary
    DeleteNodePresenter ..|> DeleteNodeOutputBoundary
    DeleteNodePresenter ..> TopicViewModel
    DeleteNodePresenter ..> NodeDetailViewModel
    DeleteNodePresenter ..> ConversationViewModel
```

### UC-5 Rename a Concept Node (`rename_node`)

```mermaid
classDiagram
    direction LR
    class RenameNodeController
    class RenameNodePresenter
    class RenameNodeInputBoundary { <<interface>> }
    class RenameNodeOutputBoundary { <<interface>> }
    RenameNodeController ..> RenameNodeInputBoundary
    RenameNodePresenter ..|> RenameNodeOutputBoundary
    RenameNodePresenter ..> TopicViewModel
    RenameNodePresenter ..> NodeDetailViewModel
```

### UC-8 Toggle Mastery of a Concept Node (`toggle_mastery`)

```mermaid
classDiagram
    direction LR
    class ToggleMasteryController
    class ToggleMasteryPresenter
    class ToggleMasteryInputBoundary { <<interface>> }
    class ToggleMasteryOutputBoundary { <<interface>> }
    ToggleMasteryController ..> ToggleMasteryInputBoundary
    ToggleMasteryPresenter ..|> ToggleMasteryOutputBoundary
    ToggleMasteryPresenter ..> TopicViewModel
    ToggleMasteryPresenter ..> NodeDetailViewModel
```

### UC-4 Regenerate a Concept's Overview (`regenerate_overview`)

```mermaid
classDiagram
    direction LR
    class RegenerateOverviewController
    class RegenerateOverviewPresentor
    class RegenerateOverviewInputBoundary { <<interface>> }
    class RegenerateOverviewOutputBoundary { <<interface>> }
    RegenerateOverviewController ..> RegenerateOverviewInputBoundary
    RegenerateOverviewPresentor ..|> RegenerateOverviewOutputBoundary
    class LLMOutputBoundary { <<interface>> }
    RegenerateOverviewOutputBoundary --|> LLMOutputBoundary
    RegenerateOverviewPresentor ..> NodeDetailViewModel
```

### UC-10 Ask a Follow-up Question (`ask_question`)

```mermaid
classDiagram
    direction LR
    class AskQuestionController
    class AskQuestionPresenter
    class AskQuestionInputBoundary { <<interface>> }
    class AskQuestionOutputBoundary { <<interface>> }
    AskQuestionController ..> AskQuestionInputBoundary
    AskQuestionPresenter ..|> AskQuestionOutputBoundary
    class LLMOutputBoundary { <<interface>> }
    AskQuestionOutputBoundary --|> LLMOutputBoundary
    AskQuestionPresenter ..> ConversationViewModel
```

### UC-9 Open a Node Conversation (Load History) (`open_conversation`)

```mermaid
classDiagram
    direction LR
    class OpenConversationController
    class OpenConversationPresenter
    class OpenConversationInputBoundary { <<interface>> }
    class OpenConversationOutputBoundary { <<interface>> }
    OpenConversationController ..> OpenConversationInputBoundary
    OpenConversationPresenter ..|> OpenConversationOutputBoundary
    OpenConversationPresenter ..> ConversationViewModel
```

### UC-11 Configure API Settings (`settings`)

```mermaid
classDiagram
    direction LR
    class SettingsController
    class SettingsPresenter
    class SettingsInputBoundary { <<interface>> }
    class SettingsOutputBoundary { <<interface>> }
    SettingsController ..> SettingsInputBoundary
    SettingsPresenter ..|> SettingsOutputBoundary
    SettingsPresenter ..> SettingsViewModel
```

Notes:

- `CreateTopicPresentor` and `RegenerateOverviewPresentor` keep the spelling used in the source.
- Presenters of the four LLM use cases (UC-1, UC-2, UC-4, UC-10) also implement
  `prepareMissingSettingsView()` from `LLMOutputBoundary`.
- `SettingsPresenter` handles `prepareCurrentSettingsView(...)` in addition to success and fail.
- `StartupPresenter` handles `prepareInstanceExistView()` for the already-running case.
