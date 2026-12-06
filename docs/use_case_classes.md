# Use Case Classes

One class diagram per use case. Each diagram shows every class the use case touches, across
all layers: the controller and presenter (`interface_adapter`), the boundaries, data classes
and interactor (`use_case`), the view models and view states (`interface_adapter.view_model`),
the gateways the interactor depends on, their implementations and DAOs (`data_access`), and
the entities and DTOs involved. Use cases are numbered as in
`irminsul_use_cases_specification.md`.

Diagrams are Mermaid. The arrows from controllers, presenters and interactors follow the code
(Clean Architecture): the controller calls
the **input boundary**, the interactor implements it and reports to the **output boundary**,
and the presenter implements that and updates **view models**. Which view models a presenter
updates is derived from the `with…` methods on each `…ViewState`. Classes shared by several
use cases (DTOs, gateways, `ViewModel`, exceptions) are described in the shared sections at
the end, and are drawn in a use case diagram only by name. Views (`MainWindow`, `GraphView`,
`NodeDetailView`, `ConversationView`, `StartupView`, `SettingsDialog`) are not drawn.

Layer packages: `use_case` (interactors, boundaries, data, gateways, `share`),
`interface_adapter` (controllers, presenters, `view_model`), `data_access` (implementations,
`dao`), `entity`.

## Use cases

### UC-14 Initialize Application Workspace & Manage Storage Locks (`startup`)

```mermaid
classDiagram
    direction LR
    class StartupController
    class StartupInputBoundary { <<interface>> +execute(StartupInputData) +shutdown() }
    class StartupInteractor
    class StartupInputData { <<record>> }
    class StartupOutputBoundary { <<interface>> +prepareSuccessView(StartupOutputData) +prepareFailView(String) +prepareInstanceExistView() }
    class StartupOutputData { <<record>> List~TopicSummary~ summaries }
    class StartupPresenter
    class StartupViewModel
    class StartupViewState { <<record>> List~TopicSummary~ topics; String errorMessage; String nonFatalErrorMessage }
    class TopicSummary { <<record>> }
    class StorageSession { <<interface>> }
    class TopicRepository { <<interface>> }
    class FileStorageSession
    class JdbcTopicRepository
    class TopicDao
    class NodeDao
    class EdgeDao
    class Topic { <<entity>> }

    StartupController ..> StartupInputBoundary
    StartupInteractor ..|> StartupInputBoundary
    StartupInputBoundary ..> StartupInputData
    StartupInteractor ..> StartupOutputBoundary
    StartupPresenter ..|> StartupOutputBoundary
    StartupOutputBoundary ..> StartupOutputData
    StartupOutputData o-- TopicSummary
    StartupPresenter ..> StartupViewModel
    StartupViewModel o-- StartupViewState
    StartupInteractor ..> StorageSession
    StartupInteractor ..> TopicRepository
    FileStorageSession ..|> StorageSession
    JdbcTopicRepository ..|> TopicRepository
    JdbcTopicRepository *-- TopicDao
    JdbcTopicRepository *-- NodeDao
    JdbcTopicRepository *-- EdgeDao
    TopicRepository ..> Topic
    TopicRepository ..> TopicSummary
```

### UC-1 Create a New Topic from a Root Concept (`create_topic`)

```mermaid
classDiagram
    direction LR
    class CreateTopicController
    class CreateTopicInputBoundary { <<interface>> +execute(CreateTopicInputData) }
    class CreateTopicInteractor
    class CreateTopicInputData { <<record>> String title }
    class CreateTopicOutputBoundary { <<interface>> +prepareSuccessView(CreateTopicOutputData) +prepareFailView(String) }
    class CreateTopicOutputData { <<record>> TopicDto topic }
    class CreateTopicPresenter
    class LLMOutputBoundary { <<interface>> +prepareMissingSettingsView() }
    class TopicViewModel
    class TopicViewState { <<record>> TopicDto topic; String selectedNodeId; String errorMessage; List~DeleteConfirmationData~ pendingDelete; String pendingDeleteTargetId }
    class StartupViewModel
    class StartupViewState { <<record>> List~TopicSummary~ topics; String errorMessage; String nonFatalErrorMessage }
    class NodeDetailViewModel
    class ConversationViewModel
    class NoticeViewModel
    class NoticeViewState { <<record>> String message; boolean offerSettings }
    class TopicDto { <<record>> }
    class TopicRepository { <<interface>> }
    class LLMGateway { <<interface>> }
    class JdbcTopicRepository
    class OpenAiLlmGateway
    class TopicDao
    class NodeDao
    class EdgeDao
    class Topic { <<entity>> }
    class ExpansionResult { <<record>> }

    CreateTopicController ..> CreateTopicInputBoundary
    CreateTopicInteractor ..|> CreateTopicInputBoundary
    CreateTopicInputBoundary ..> CreateTopicInputData
    CreateTopicInteractor ..> CreateTopicOutputBoundary
    CreateTopicPresenter ..|> CreateTopicOutputBoundary
    CreateTopicOutputBoundary ..> CreateTopicOutputData
    CreateTopicOutputBoundary --|> LLMOutputBoundary
    CreateTopicOutputData o-- TopicDto
    CreateTopicPresenter ..> TopicViewModel
    TopicViewModel o-- TopicViewState
    CreateTopicPresenter ..> StartupViewModel
    StartupViewModel o-- StartupViewState
    CreateTopicPresenter ..> NodeDetailViewModel
    CreateTopicPresenter ..> ConversationViewModel
    CreateTopicPresenter ..> NoticeViewModel
    NoticeViewModel o-- NoticeViewState
    CreateTopicInteractor ..> TopicRepository
    CreateTopicInteractor ..> LLMGateway
    JdbcTopicRepository ..|> TopicRepository
    OpenAiLlmGateway ..|> LLMGateway
    JdbcTopicRepository *-- TopicDao
    JdbcTopicRepository *-- NodeDao
    JdbcTopicRepository *-- EdgeDao
    TopicRepository ..> Topic
    LLMGateway ..> Topic
    LLMGateway ..> ExpansionResult
```

### UC-13 Load a Saved Topic (Resume) (`load_topic`)

```mermaid
classDiagram
    direction LR
    class LoadTopicController
    class LoadTopicInputBoundary { <<interface>> +execute(LoadTopicInputData) }
    class LoadTopicInteractor
    class LoadTopicInputData { <<record>> String topicId }
    class LoadTopicOutputBoundary { <<interface>> +prepareSuccessView(LoadTopicOutputData) +prepareFailView(String) }
    class LoadTopicOutputData { <<record>> TopicDto topic }
    class LoadTopicPresenter
    class TopicViewModel
    class TopicViewState { <<record>> TopicDto topic; String selectedNodeId; String errorMessage; List~DeleteConfirmationData~ pendingDelete; String pendingDeleteTargetId }
    class StartupViewModel
    class StartupViewState { <<record>> List~TopicSummary~ topics; String errorMessage; String nonFatalErrorMessage }
    class NodeDetailViewModel
    class NodeDetailViewState { <<record>> NodeDto openedNode; List~NodeDto~ openedPrereqs; List~NodeDto~ openedChildren; String errorMessage }
    class ConversationViewModel
    class ConversationViewState { <<record>> ConversationDto conversation; String errorMessage }
    class TopicDto { <<record>> }
    class TopicRepository { <<interface>> }
    class JdbcTopicRepository
    class TopicDao
    class NodeDao
    class EdgeDao
    class Topic { <<entity>> }

    LoadTopicController ..> LoadTopicInputBoundary
    LoadTopicInteractor ..|> LoadTopicInputBoundary
    LoadTopicInputBoundary ..> LoadTopicInputData
    LoadTopicInteractor ..> LoadTopicOutputBoundary
    LoadTopicPresenter ..|> LoadTopicOutputBoundary
    LoadTopicOutputBoundary ..> LoadTopicOutputData
    LoadTopicOutputData o-- TopicDto
    LoadTopicPresenter ..> TopicViewModel
    TopicViewModel o-- TopicViewState
    LoadTopicPresenter ..> StartupViewModel
    StartupViewModel o-- StartupViewState
    LoadTopicPresenter ..> NodeDetailViewModel
    NodeDetailViewModel o-- NodeDetailViewState
    LoadTopicPresenter ..> ConversationViewModel
    ConversationViewModel o-- ConversationViewState
    LoadTopicInteractor ..> TopicRepository
    JdbcTopicRepository ..|> TopicRepository
    JdbcTopicRepository *-- TopicDao
    JdbcTopicRepository *-- NodeDao
    JdbcTopicRepository *-- EdgeDao
    TopicRepository ..> Topic
```

### UC-3 Open an Expanded Concept Node (View & Mark Visited) (`open_node`)

```mermaid
classDiagram
    direction LR
    class OpenNodeController
    class OpenNodeInputBoundary { <<interface>> +execute(OpenNodeInputData) }
    class OpenNodeInteractor
    class OpenNodeInputData { <<record>> String nodeId }
    class OpenNodeOutputBoundary { <<interface>> +prepareSuccessView(OpenNodeOutputData) +prepareFailView(String) }
    class OpenNodeOutputData { <<record>> NodeDto node; List~NodeDto~ prereqs; List~NodeDto~ children }
    class OpenNodePresenter
    class NodeDetailViewModel
    class NodeDetailViewState { <<record>> NodeDto openedNode; List~NodeDto~ openedPrereqs; List~NodeDto~ openedChildren; String errorMessage }
    class TopicViewModel
    class TopicViewState { <<record>> TopicDto topic; String selectedNodeId; String errorMessage; List~DeleteConfirmationData~ pendingDelete; String pendingDeleteTargetId }
    class NodeDto { <<record>> }
    class TopicRepository { <<interface>> }
    class JdbcTopicRepository
    class TopicDao
    class NodeDao
    class EdgeDao
    class Topic { <<entity>> }

    OpenNodeController ..> OpenNodeInputBoundary
    OpenNodeInteractor ..|> OpenNodeInputBoundary
    OpenNodeInputBoundary ..> OpenNodeInputData
    OpenNodeInteractor ..> OpenNodeOutputBoundary
    OpenNodePresenter ..|> OpenNodeOutputBoundary
    OpenNodeOutputBoundary ..> OpenNodeOutputData
    OpenNodeOutputData o-- NodeDto
    OpenNodePresenter ..> NodeDetailViewModel
    NodeDetailViewModel o-- NodeDetailViewState
    OpenNodePresenter ..> TopicViewModel
    TopicViewModel o-- TopicViewState
    OpenNodeInteractor ..> TopicRepository
    JdbcTopicRepository ..|> TopicRepository
    JdbcTopicRepository *-- TopicDao
    JdbcTopicRepository *-- NodeDao
    JdbcTopicRepository *-- EdgeDao
    TopicRepository ..> Topic
```

### UC-2 Expand a Concept Node (One Level) (`expand_node`)

```mermaid
classDiagram
    direction LR
    class ExpandNodeController
    class ExpandNodeInputBoundary { <<interface>> +execute(ExpandNodeInputData) }
    class ExpandNodeInteractor
    class ExpandNodeInputData { <<record>> String nodeId }
    class ExpandNodeOutputBoundary { <<interface>> +prepareSuccessView(ExpandNodeOutputData) +prepareFailView(String) }
    class ExpandNodeOutputData { <<record>> NodeDto node; List~NodeDto~ newNodes; List~EdgeDto~ newEdges }
    class ExpandNodePresenter
    class LLMOutputBoundary { <<interface>> +prepareMissingSettingsView() }
    class TopicViewModel
    class TopicViewState { <<record>> TopicDto topic; String selectedNodeId; String errorMessage; List~DeleteConfirmationData~ pendingDelete; String pendingDeleteTargetId }
    class NodeDetailViewModel
    class NodeDetailViewState { <<record>> NodeDto openedNode; List~NodeDto~ openedPrereqs; List~NodeDto~ openedChildren; String errorMessage }
    class NoticeViewModel
    class NoticeViewState { <<record>> String message; boolean offerSettings }
    class NodeDto { <<record>> }
    class EdgeDto { <<record>> }
    class TopicRepository { <<interface>> }
    class LLMGateway { <<interface>> }
    class JdbcTopicRepository
    class OpenAiLlmGateway
    class TopicDao
    class NodeDao
    class EdgeDao
    class Topic { <<entity>> }
    class ExpansionResult { <<record>> }

    ExpandNodeController ..> ExpandNodeInputBoundary
    ExpandNodeInteractor ..|> ExpandNodeInputBoundary
    ExpandNodeInputBoundary ..> ExpandNodeInputData
    ExpandNodeInteractor ..> ExpandNodeOutputBoundary
    ExpandNodePresenter ..|> ExpandNodeOutputBoundary
    ExpandNodeOutputBoundary ..> ExpandNodeOutputData
    ExpandNodeOutputBoundary --|> LLMOutputBoundary
    ExpandNodeOutputData o-- NodeDto
    ExpandNodeOutputData o-- EdgeDto
    ExpandNodePresenter ..> TopicViewModel
    TopicViewModel o-- TopicViewState
    ExpandNodePresenter ..> NodeDetailViewModel
    NodeDetailViewModel o-- NodeDetailViewState
    ExpandNodePresenter ..> NoticeViewModel
    NoticeViewModel o-- NoticeViewState
    ExpandNodeInteractor ..> TopicRepository
    ExpandNodeInteractor ..> LLMGateway
    JdbcTopicRepository ..|> TopicRepository
    OpenAiLlmGateway ..|> LLMGateway
    JdbcTopicRepository *-- TopicDao
    JdbcTopicRepository *-- NodeDao
    JdbcTopicRepository *-- EdgeDao
    TopicRepository ..> Topic
    LLMGateway ..> Topic
    LLMGateway ..> ExpansionResult
```

### UC-6 Manually Add a Child Concept (`add_child_node`)

```mermaid
classDiagram
    direction LR
    class AddChildNodeController
    class AddChildNodeInputBoundary { <<interface>> +execute(AddChildNodeInputData) }
    class AddChildNodeInteractor
    class AddChildNodeInputData { <<record>> String parentId; String childTitle }
    class AddChildNodeOutputBoundary { <<interface>> +prepareSuccessView(AddChildNodeOutputData) +prepareFailView(String) }
    class AddChildNodeOutputData { <<record>> NodeDto newNode; EdgeDto newEdge }
    class AddChildNodePresenter
    class TopicViewModel
    class TopicViewState { <<record>> TopicDto topic; String selectedNodeId; String errorMessage; List~DeleteConfirmationData~ pendingDelete; String pendingDeleteTargetId }
    class NodeDetailViewModel
    class NodeDetailViewState { <<record>> NodeDto openedNode; List~NodeDto~ openedPrereqs; List~NodeDto~ openedChildren; String errorMessage }
    class NodeDto { <<record>> }
    class EdgeDto { <<record>> }
    class TopicRepository { <<interface>> }
    class JdbcTopicRepository
    class TopicDao
    class NodeDao
    class EdgeDao
    class Topic { <<entity>> }

    AddChildNodeController ..> AddChildNodeInputBoundary
    AddChildNodeInteractor ..|> AddChildNodeInputBoundary
    AddChildNodeInputBoundary ..> AddChildNodeInputData
    AddChildNodeInteractor ..> AddChildNodeOutputBoundary
    AddChildNodePresenter ..|> AddChildNodeOutputBoundary
    AddChildNodeOutputBoundary ..> AddChildNodeOutputData
    AddChildNodeOutputData o-- NodeDto
    AddChildNodeOutputData o-- EdgeDto
    AddChildNodePresenter ..> TopicViewModel
    TopicViewModel o-- TopicViewState
    AddChildNodePresenter ..> NodeDetailViewModel
    NodeDetailViewModel o-- NodeDetailViewState
    AddChildNodeInteractor ..> TopicRepository
    JdbcTopicRepository ..|> TopicRepository
    JdbcTopicRepository *-- TopicDao
    JdbcTopicRepository *-- NodeDao
    JdbcTopicRepository *-- EdgeDao
    TopicRepository ..> Topic
```

### UC-7 Delete a Concept Node (`delete_node`)

```mermaid
classDiagram
    direction LR
    class DeleteNodeController
    class DeleteNodeInputBoundary { <<interface>> +execute(DeleteNodeInputData) }
    class DeleteNodeInteractor
    class DeleteNodeInputData { <<record>> String nodeId; boolean confirmed }
    class DeleteNodeOutputBoundary { <<interface>> +prepareSuccessView(DeleteNodeOutputData) +prepareFailView(String) +prepareConfirmationView(String, List~DeleteConfirmationData~) }
    class DeleteNodeOutputData { <<record>> List~String~ removedNodeIds }
    class DeleteNodePresenter
    class DeleteConfirmationData { <<record>> String nodeId; String title }
    class TopicViewModel
    class TopicViewState { <<record>> TopicDto topic; String selectedNodeId; String errorMessage; List~DeleteConfirmationData~ pendingDelete; String pendingDeleteTargetId }
    class NodeDetailViewModel
    class NodeDetailViewState { <<record>> NodeDto openedNode; List~NodeDto~ openedPrereqs; List~NodeDto~ openedChildren; String errorMessage }
    class ConversationViewModel
    class ConversationViewState { <<record>> ConversationDto conversation; String errorMessage }
    class TopicRepository { <<interface>> }
    class JdbcTopicRepository
    class TopicDao
    class NodeDao
    class EdgeDao
    class Topic { <<entity>> }

    DeleteNodeController ..> DeleteNodeInputBoundary
    DeleteNodeInteractor ..|> DeleteNodeInputBoundary
    DeleteNodeInputBoundary ..> DeleteNodeInputData
    DeleteNodeInteractor ..> DeleteNodeOutputBoundary
    DeleteNodePresenter ..|> DeleteNodeOutputBoundary
    DeleteNodeOutputBoundary ..> DeleteNodeOutputData
    DeleteNodeOutputBoundary ..> DeleteConfirmationData
    DeleteNodePresenter ..> TopicViewModel
    TopicViewModel o-- TopicViewState
    DeleteNodePresenter ..> NodeDetailViewModel
    NodeDetailViewModel o-- NodeDetailViewState
    DeleteNodePresenter ..> ConversationViewModel
    ConversationViewModel o-- ConversationViewState
    DeleteNodeInteractor ..> TopicRepository
    JdbcTopicRepository ..|> TopicRepository
    JdbcTopicRepository *-- TopicDao
    JdbcTopicRepository *-- NodeDao
    JdbcTopicRepository *-- EdgeDao
    TopicRepository ..> Topic
```

### UC-5 Rename a Concept Node (`rename_node`)

```mermaid
classDiagram
    direction LR
    class RenameNodeController
    class RenameNodeInputBoundary { <<interface>> +execute(RenameNodeInputData) }
    class RenameNodeInteractor
    class RenameNodeInputData { <<record>> String nodeId; String newTitle }
    class RenameNodeOutputBoundary { <<interface>> +prepareSuccessView(RenameNodeOutputData) +prepareFailView(String) }
    class RenameNodeOutputData { <<record>> NodeDto node }
    class RenameNodePresenter
    class TopicViewModel
    class TopicViewState { <<record>> TopicDto topic; String selectedNodeId; String errorMessage; List~DeleteConfirmationData~ pendingDelete; String pendingDeleteTargetId }
    class NodeDetailViewModel
    class NodeDetailViewState { <<record>> NodeDto openedNode; List~NodeDto~ openedPrereqs; List~NodeDto~ openedChildren; String errorMessage }
    class TopicRepository { <<interface>> }
    class JdbcTopicRepository
    class TopicDao
    class NodeDao
    class EdgeDao
    class Topic { <<entity>> }

    RenameNodeController ..> RenameNodeInputBoundary
    RenameNodeInteractor ..|> RenameNodeInputBoundary
    RenameNodeInputBoundary ..> RenameNodeInputData
    RenameNodeInteractor ..> RenameNodeOutputBoundary
    RenameNodePresenter ..|> RenameNodeOutputBoundary
    RenameNodeOutputBoundary ..> RenameNodeOutputData
    RenameNodePresenter ..> TopicViewModel
    TopicViewModel o-- TopicViewState
    RenameNodePresenter ..> NodeDetailViewModel
    NodeDetailViewModel o-- NodeDetailViewState
    RenameNodeInteractor ..> TopicRepository
    JdbcTopicRepository ..|> TopicRepository
    JdbcTopicRepository *-- TopicDao
    JdbcTopicRepository *-- NodeDao
    JdbcTopicRepository *-- EdgeDao
    TopicRepository ..> Topic
```

### UC-8 Toggle Mastery of a Concept Node (`toggle_mastery`)

```mermaid
classDiagram
    direction LR
    class ToggleMasteryController
    class ToggleMasteryInputBoundary { <<interface>> +execute(ToggleMasteryInputData) }
    class ToggleMasteryInteractor
    class ToggleMasteryInputData { <<record>> String nodeId }
    class ToggleMasteryOutputBoundary { <<interface>> +prepareSuccessView(ToggleMasteryOutputData) +prepareFailView(String) }
    class ToggleMasteryOutputData { <<record>> String nodeId; String newState }
    class ToggleMasteryPresenter
    class TopicViewModel
    class TopicViewState { <<record>> TopicDto topic; String selectedNodeId; String errorMessage; List~DeleteConfirmationData~ pendingDelete; String pendingDeleteTargetId }
    class NodeDetailViewModel
    class NodeDetailViewState { <<record>> NodeDto openedNode; List~NodeDto~ openedPrereqs; List~NodeDto~ openedChildren; String errorMessage }
    class TopicRepository { <<interface>> }
    class JdbcTopicRepository
    class TopicDao
    class NodeDao
    class EdgeDao
    class Topic { <<entity>> }

    ToggleMasteryController ..> ToggleMasteryInputBoundary
    ToggleMasteryInteractor ..|> ToggleMasteryInputBoundary
    ToggleMasteryInputBoundary ..> ToggleMasteryInputData
    ToggleMasteryInteractor ..> ToggleMasteryOutputBoundary
    ToggleMasteryPresenter ..|> ToggleMasteryOutputBoundary
    ToggleMasteryOutputBoundary ..> ToggleMasteryOutputData
    ToggleMasteryPresenter ..> TopicViewModel
    TopicViewModel o-- TopicViewState
    ToggleMasteryPresenter ..> NodeDetailViewModel
    NodeDetailViewModel o-- NodeDetailViewState
    ToggleMasteryInteractor ..> TopicRepository
    JdbcTopicRepository ..|> TopicRepository
    JdbcTopicRepository *-- TopicDao
    JdbcTopicRepository *-- NodeDao
    JdbcTopicRepository *-- EdgeDao
    TopicRepository ..> Topic
```

### UC-4 Regenerate a Concept's Overview (`regenerate_overview`)

```mermaid
classDiagram
    direction LR
    class RegenerateOverviewController
    class RegenerateOverviewInputBoundary { <<interface>> +execute(RegenerateOverviewInputData) }
    class RegenerateOverviewInteractor
    class RegenerateOverviewInputData { <<record>> String nodeId }
    class RegenerateOverviewOutputBoundary { <<interface>> +prepareSuccessView(RegenerateOverviewOutputData) +prepareFailView(String) }
    class RegenerateOverviewOutputData { <<record>> String nodeId; String overview }
    class RegenerateOverviewPresenter
    class LLMOutputBoundary { <<interface>> +prepareMissingSettingsView() }
    class NodeDetailViewModel
    class NodeDetailViewState { <<record>> NodeDto openedNode; List~NodeDto~ openedPrereqs; List~NodeDto~ openedChildren; String errorMessage }
    class TopicViewModel
    class TopicViewState { <<record>> TopicDto topic; String selectedNodeId; String errorMessage; List~DeleteConfirmationData~ pendingDelete; String pendingDeleteTargetId }
    class NoticeViewModel
    class NoticeViewState { <<record>> String message; boolean offerSettings }
    class TopicRepository { <<interface>> }
    class LLMGateway { <<interface>> }
    class ContextBuilder { <<interface>> }
    class ChildTitlesContextBuilder
    class JdbcTopicRepository
    class OpenAiLlmGateway
    class TopicDao
    class NodeDao
    class EdgeDao
    class Topic { <<entity>> }
    class ConceptContext { <<record>> }

    RegenerateOverviewController ..> RegenerateOverviewInputBoundary
    RegenerateOverviewInteractor ..|> RegenerateOverviewInputBoundary
    RegenerateOverviewInputBoundary ..> RegenerateOverviewInputData
    RegenerateOverviewInteractor ..> RegenerateOverviewOutputBoundary
    RegenerateOverviewPresenter ..|> RegenerateOverviewOutputBoundary
    RegenerateOverviewOutputBoundary ..> RegenerateOverviewOutputData
    RegenerateOverviewOutputBoundary --|> LLMOutputBoundary
    RegenerateOverviewPresenter ..> NodeDetailViewModel
    NodeDetailViewModel o-- NodeDetailViewState
    RegenerateOverviewPresenter ..> TopicViewModel
    TopicViewModel o-- TopicViewState
    RegenerateOverviewInteractor ..> TopicRepository
    RegenerateOverviewInteractor ..> LLMGateway
    RegenerateOverviewPresenter ..> NoticeViewModel
    NoticeViewModel o-- NoticeViewState
    RegenerateOverviewInteractor ..> ContextBuilder
    ChildTitlesContextBuilder ..|> ContextBuilder
    JdbcTopicRepository ..|> TopicRepository
    OpenAiLlmGateway ..|> LLMGateway
    JdbcTopicRepository *-- TopicDao
    JdbcTopicRepository *-- NodeDao
    JdbcTopicRepository *-- EdgeDao
    ContextBuilder ..> Topic
    TopicRepository ..> Topic
    LLMGateway ..> ConceptContext
    ContextBuilder ..> ConceptContext
```

### UC-10 Ask a Follow-up Question (`ask_question`)

```mermaid
classDiagram
    direction LR
    class AskQuestionController
    class AskQuestionInputBoundary { <<interface>> +execute(AskQuestionInputData) }
    class AskQuestionInteractor
    class AskQuestionInputData { <<record>> String nodeId; String questionText }
    class AskQuestionOutputBoundary { <<interface>> +prepareSuccessView(AskQuestionOutputData) +prepareFailView(String) }
    class AskQuestionOutputData { <<record>> String nodeId; MessageDto question; MessageDto answer }
    class AskQuestionPresenter
    class LLMOutputBoundary { <<interface>> +prepareMissingSettingsView() }
    class ConversationViewModel
    class ConversationViewState { <<record>> ConversationDto conversation; String errorMessage }
    class NoticeViewModel
    class NoticeViewState { <<record>> String message; boolean offerSettings }
    class MessageDto { <<record>> }
    class TopicRepository { <<interface>> }
    class ConversationRepository { <<interface>> }
    class LLMGateway { <<interface>> }
    class ContextBuilder { <<interface>> }
    class TitleOverviewContextBuilder
    class JdbcTopicRepository
    class JdbcConversationRepository
    class OpenAiLlmGateway
    class TopicDao
    class NodeDao
    class EdgeDao
    class MessageDao
    class Topic { <<entity>> }
    class Conversation { <<entity>> }
    class Message { <<entity>> }
    class ConceptContext { <<record>> }

    AskQuestionController ..> AskQuestionInputBoundary
    AskQuestionInteractor ..|> AskQuestionInputBoundary
    AskQuestionInputBoundary ..> AskQuestionInputData
    AskQuestionInteractor ..> AskQuestionOutputBoundary
    AskQuestionPresenter ..|> AskQuestionOutputBoundary
    AskQuestionOutputBoundary ..> AskQuestionOutputData
    AskQuestionOutputBoundary --|> LLMOutputBoundary
    AskQuestionOutputData o-- MessageDto
    AskQuestionPresenter ..> ConversationViewModel
    ConversationViewModel o-- ConversationViewState
    AskQuestionInteractor ..> TopicRepository
    AskQuestionInteractor ..> ConversationRepository
    AskQuestionInteractor ..> LLMGateway
    AskQuestionPresenter ..> NoticeViewModel
    NoticeViewModel o-- NoticeViewState
    AskQuestionInteractor ..> ContextBuilder
    TitleOverviewContextBuilder ..|> ContextBuilder
    JdbcTopicRepository ..|> TopicRepository
    JdbcConversationRepository ..|> ConversationRepository
    OpenAiLlmGateway ..|> LLMGateway
    JdbcTopicRepository *-- TopicDao
    JdbcTopicRepository *-- NodeDao
    JdbcTopicRepository *-- EdgeDao
    JdbcConversationRepository *-- TopicDao
    JdbcConversationRepository *-- NodeDao
    JdbcConversationRepository *-- MessageDao
    ContextBuilder ..> Topic
    TopicRepository ..> Topic
    ConversationRepository ..> Conversation
    LLMGateway ..> ConceptContext
    LLMGateway ..> Conversation
    ContextBuilder ..> ConceptContext
    AskQuestionInteractor ..> Message
```

### UC-9 Open a Node Conversation (Load History) (`open_conversation`)

```mermaid
classDiagram
    direction LR
    class OpenConversationController
    class OpenConversationInputBoundary { <<interface>> +execute(OpenConversationInputData) }
    class OpenConversationInteractor
    class OpenConversationInputData { <<record>> String nodeId }
    class OpenConversationOutputBoundary { <<interface>> +prepareSuccessView(OpenConversationOutputData) +prepareFailView(String) }
    class OpenConversationOutputData { <<record>> ConversationDto conversation }
    class OpenConversationPresenter
    class ConversationViewModel
    class ConversationViewState { <<record>> ConversationDto conversation; String errorMessage }
    class ConversationDto { <<record>> }
    class ConversationRepository { <<interface>> }
    class JdbcConversationRepository
    class TopicDao
    class NodeDao
    class MessageDao
    class Conversation { <<entity>> }

    OpenConversationController ..> OpenConversationInputBoundary
    OpenConversationInteractor ..|> OpenConversationInputBoundary
    OpenConversationInputBoundary ..> OpenConversationInputData
    OpenConversationInteractor ..> OpenConversationOutputBoundary
    OpenConversationPresenter ..|> OpenConversationOutputBoundary
    OpenConversationOutputBoundary ..> OpenConversationOutputData
    OpenConversationOutputData o-- ConversationDto
    OpenConversationPresenter ..> ConversationViewModel
    ConversationViewModel o-- ConversationViewState
    OpenConversationInteractor ..> ConversationRepository
    JdbcConversationRepository ..|> ConversationRepository
    JdbcConversationRepository *-- TopicDao
    JdbcConversationRepository *-- NodeDao
    JdbcConversationRepository *-- MessageDao
    ConversationRepository ..> Conversation
```

### UC-11 Configure API Settings (`settings`)

```mermaid
classDiagram
    direction LR
    class SettingsController
    class SettingsInputBoundary { <<interface>> +execute(SettingsInputData) +loadSettings() }
    class SettingsInteractor
    class SettingsInputData { <<record>> String baseUrl; String modelName; String apiKey }
    class SettingsOutputBoundary { <<interface>> +prepareSuccessView(SettingsOutputData) +prepareFailView(String) +prepareCurrentSettingsView(SettingsOutputData) }
    class SettingsOutputData { <<record>> String baseUrl; String modelName; boolean hasApiKey }
    class SettingsPresenter
    class SettingsViewModel
    class SettingsViewState { <<record>> String baseUrl; String modelName; boolean hasApiKey; boolean saveConfirmed; String errorMessage }
    class SettingsGateway { <<interface>> }
    class LocalSettingsGateway
    class ProviderSettings { <<record>> }

    SettingsController ..> SettingsInputBoundary
    SettingsInteractor ..|> SettingsInputBoundary
    SettingsInputBoundary ..> SettingsInputData
    SettingsInteractor ..> SettingsOutputBoundary
    SettingsPresenter ..|> SettingsOutputBoundary
    SettingsOutputBoundary ..> SettingsOutputData
    SettingsPresenter ..> SettingsViewModel
    SettingsViewModel o-- SettingsViewState
    SettingsInteractor ..> SettingsGateway
    LocalSettingsGateway ..|> SettingsGateway
    SettingsGateway ..> ProviderSettings
```

Notes:

- Presenters of the four LLM use cases (UC-1, UC-2, UC-4, UC-10) also implement
  `prepareMissingSettingsView()` from `LLMOutputBoundary`; it sets the missing-settings notice
  in `NoticeViewModel`, which the main window shows as a banner with "Open Settings".
- Presenters never switch screens: the main window decides which screen is shown from the
  view models it observes. `AppBuilder` wraps every input boundary except UC-14's in a proxy
  (`app/BackgroundUseCases`) that runs the interactor on one background thread.
- `SettingsPresenter` handles `prepareCurrentSettingsView(...)` in addition to success and fail.
- `StartupPresenter` handles `prepareInstanceExistView()` for the already-running case.

## Shared: DTOs and strategy (`use_case.share`)

```mermaid
classDiagram
    direction LR
    class LLMOutputBoundary {
        <<interface>>
        +prepareMissingSettingsView()
    }
    class ContextBuilder {
        <<interface>>
        +build(Topic, String nodeId) ConceptContext
    }
    class ChildTitlesContextBuilder
    class TitleOverviewContextBuilder
    class NodeDto {
        <<record>>
        String nodeId
        String title
        String overview
        String state
        boolean expanded
    }
    class EdgeDto {
        <<record>>
        String fromNodeId
        String toNodeId
    }
    class TopicDto {
        <<record>>
        String topicId
        String rootNodeId
        List~NodeDto~ nodes
        List~EdgeDto~ edges
    }
    class MessageDto {
        <<record>>
        String role
        String content
        Instant timeStamp
    }
    class ConversationDto {
        <<record>>
        String nodeId
        List~MessageDto~ messages
    }
    TopicDto o-- NodeDto
    TopicDto o-- EdgeDto
    ConversationDto o-- MessageDto
    ChildTitlesContextBuilder ..|> ContextBuilder
    TitleOverviewContextBuilder ..|> ContextBuilder
    ContextBuilder ..> ConceptContext
    ContextBuilder ..> Topic
```

## Shared: gateways (`use_case.gateway`)

```mermaid
classDiagram
    direction LR
    class LLMGateway {
        <<interface>>
        +expand(Topic, String nodeId) ExpansionResult
        +regenerate(ConceptContext) String
        +askQuestion(ConceptContext, Conversation, String) String
    }
    class TopicRepository {
        <<interface>>
        +listTopics() List~TopicSummary~
        +loadTopic(String topicId) Topic
        +getCurrentTopic() Topic
        +save(Topic)
        +deleteNodes(Set~String~ nodeIds)
    }
    class ConversationRepository {
        <<interface>>
        +loadConversation(String nodeId) Conversation
        +appendMessage(String nodeId, Message)
    }
    class SettingsGateway {
        <<interface>>
        +saveSettings(ProviderSettings)
        +loadSettings() Optional~ProviderSettings~
    }
    class StorageSession {
        <<interface>>
        +acquireInstanceLock() boolean
        +releaseInstanceLock()
    }
    class ConceptContext {
        <<record>>
        String title
        String overview
        List~String~ relatedTitles
    }
    class ExpansionResult {
        <<record>>
        String overview
        List~String~ prereqs
        List~String~ children
    }
    class ProviderSettings {
        <<record>>
        String baseUrl
        String modelName
        String apiKey
    }
    class TopicSummary {
        <<record>>
        String id
        String name
        Instant updatedAt
    }
    class RepositoryException
    class LLMException
    class MissingSettingsException
    RepositoryException --|> RuntimeException
    LLMException --|> RuntimeException
    MissingSettingsException --|> RuntimeException

    LLMGateway ..> Topic
    LLMGateway ..> ConceptContext
    LLMGateway ..> ExpansionResult
    LLMGateway ..> Conversation
    LLMGateway ..> LLMException
    LLMGateway ..> MissingSettingsException
    TopicRepository ..> TopicSummary
    TopicRepository ..> Topic
    ConversationRepository ..> Conversation
    SettingsGateway ..> ProviderSettings
    TopicRepository ..> RepositoryException
    ConversationRepository ..> RepositoryException
    SettingsGateway ..> RepositoryException
    StorageSession ..> RepositoryException
```

## Shared: view models (`interface_adapter.view_model`)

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
    class NoticeViewModel
    class StartupViewState {
        <<record>>
        List~TopicSummary~ topics
        String errorMessage
        String nonFatalErrorMessage
        +empty()$ StartupViewState
        +withTopics(List~TopicSummary~)
        +withError(String)
        +withNonFatalErrorMessage(String)
    }
    class TopicViewState {
        <<record>>
        TopicDto topic
        String selectedNodeId
        String errorMessage
        List~DeleteConfirmationData~ pendingDelete
        String pendingDeleteTargetId
        +empty()$ TopicViewState
        +withError(String)
        +withTopic(TopicDto)
        +withNewNodes(List~NodeDto~, List~EdgeDto~)
        +withNode(NodeDto)
        +withoutNodes(Set~String~)
        +withPendingDelete(String, List~DeleteConfirmationData~)
        +withoutPendingDelete()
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
    class NoticeViewState {
        <<record>>
        String message
        boolean offerSettings
        +empty()$ NoticeViewState
        +withMissingSettings()
        +withMessage(String)
        +cleared()
    }
    StartupViewModel --|> ViewModel
    TopicViewModel --|> ViewModel
    NodeDetailViewModel --|> ViewModel
    ConversationViewModel --|> ViewModel
    SettingsViewModel --|> ViewModel
    NoticeViewModel --|> ViewModel
    StartupViewModel o-- StartupViewState
    TopicViewModel o-- TopicViewState
    NodeDetailViewModel o-- NodeDetailViewState
    ConversationViewModel o-- ConversationViewState
    SettingsViewModel o-- SettingsViewState
    NoticeViewModel o-- NoticeViewState
```

`NoticeController` (`interface_adapter/notice`) dismisses the notice, and lets a view report
an error of its own through it. `ViewManagerModel` is still in the package but is no longer
used: the main window decides which screen is shown.

## Shared: data access (`data_access`)

```mermaid
classDiagram
    direction LR
    class TopicRepository { <<interface>> }
    class ConversationRepository { <<interface>> }
    class LLMGateway { <<interface>> }
    class SettingsGateway { <<interface>> }
    class StorageSession { <<interface>> }
    class JdbcTopicRepository
    class JdbcConversationRepository
    class SqliteDatabase {
        +openConnection() Connection
    }
    class OpenAiLlmGateway
    class ChatClient { <<interface>> +complete(List~ChatMessage~, boolean jsonOutput) String }
    class OpenAiChatClient
    class LlmPrompts
    class ExpansionJsonParser
    class LocalSettingsGateway
    class FileStorageSession {
        +acquireInstanceLock() boolean
        +releaseInstanceLock()
    }
    class TopicDao {
        +upsertTopic(Connection, Topic, Instant updatedAt)
        +getTopic(Connection, String) Optional~TopicRow~
        +getTopics(Connection) List~TopicRow~
        +deleteTopic(Connection, String)
        +touch(Connection, String, Instant)
    }
    class NodeDao {
        +upsertNode(Connection, String topicId, ConceptNode)
        +getNode(Connection, String) Optional~ConceptNode~
        +getTopicIdByNode(Connection, String) Optional~String~
        +getNodesByTopic(Connection, String) List~ConceptNode~
        +deleteNode(Connection, String)
    }
    class EdgeDao {
        +addEdge(Connection, String topicId, Edge)
        +getEdgesByTopic(Connection, String) List~Edge~
    }
    class MessageDao {
        +appendMessage(Connection, String nodeId, Message)
        +getMessagesByNode(Connection, String) List~Message~
        +countMessagesByNode(Connection, String) int
    }
    class TopicRow { <<record>> String id; String name; String rootNodeId; Instant updatedAt }
    JdbcTopicRepository ..|> TopicRepository
    JdbcConversationRepository ..|> ConversationRepository
    OpenAiLlmGateway ..|> LLMGateway
    LocalSettingsGateway ..|> SettingsGateway
    FileStorageSession ..|> StorageSession
    JdbcTopicRepository *-- TopicDao
    JdbcTopicRepository *-- NodeDao
    JdbcTopicRepository *-- EdgeDao
    JdbcConversationRepository *-- TopicDao
    JdbcConversationRepository *-- NodeDao
    JdbcConversationRepository *-- MessageDao
    JdbcTopicRepository ..> SqliteDatabase
    JdbcConversationRepository ..> SqliteDatabase
    OpenAiLlmGateway ..> ChatClient
    OpenAiChatClient ..|> ChatClient
    OpenAiChatClient ..> SettingsGateway
    OpenAiLlmGateway ..> LlmPrompts
    OpenAiLlmGateway ..> ExpansionJsonParser
    TopicDao ..> TopicRow
    TopicDao ..> Topic
    NodeDao ..> ConceptNode
    EdgeDao ..> Edge
    MessageDao ..> Message
```

Each repository creates the DAOs it needs and owns them (composition). For every operation it
opens a `Connection` from `SqliteDatabase` and passes it to each DAO method, so the statements of
one operation run in one transaction.
`EdgeDao.addEdge` skips an edge that is already stored (`ON CONFLICT DO NOTHING`).


## Interactor dependencies

The gateways (and `ContextBuilder`) each interactor receives through its constructor.
Each interactor also receives its own output boundary.

| Interactor | Depends on |
| --- | --- |
| Startup | StorageSession, TopicRepository |
| CreateTopic | TopicRepository, LLMGateway |
| LoadTopic | TopicRepository |
| OpenNode | TopicRepository |
| ExpandNode | TopicRepository, LLMGateway |
| AddChildNode, RenameNode, ToggleMastery | TopicRepository |
| DeleteNode | TopicRepository |
| RegenerateOverview | TopicRepository, LLMGateway, ChildTitlesContextBuilder |
| OpenConversation | ConversationRepository |
| AskQuestion | TopicRepository, ConversationRepository, LLMGateway, TitleOverviewContextBuilder |
| Settings | SettingsGateway |
