# Use Case Layer — Class Diagrams

Package `use_case`. Diagrams are Mermaid. Every interactor implements its input boundary
(method bodies are still empty); the `uses` arrow from an interactor to its output boundary
shows the intended design. Interactor dependencies on gateways are not drawn until they exist
in code. Each use case is numbered as in `irminsul_use_cases_specification.md`.
`LLMOutputBoundary` lives in `use_case.share`; `TopicSummary` in `use_case.gateway`;
the exceptions live in `use_case.exceptions`.

## 1. share (DTOs and strategy)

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
        String rootNodeId
        List~NodeDto~ nodes
        List~EdgeDto~ edges
    }
    class MessageDto {
        <<record>>
        String role
        String content
        long time
    }
    class ConversationDto {
        <<record>>
        String nodeId
        List~MessageDto~ messages
    }
    TopicDto o-- NodeDto
    TopicDto o-- EdgeDto
    ConversationDto o-- MessageDto
    ContextBuilder ..> ConceptContext
    ContextBuilder ..> Topic
```

## 2. gateway

```mermaid
classDiagram
    direction LR
    class LLMGateway {
        <<interface>>
        +expand(ConceptContext) ExpansionResult
        +reExpand(ConceptContext, ExpansionResult) ExpansionResult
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
        +saveConversation(Conversation)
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
        long updatedAt
    }
    class RepositoryException
    class LLMException
    class MissingSettingsException
    RepositoryException --|> RuntimeException
    LLMException --|> RuntimeException
    MissingSettingsException --|> RuntimeException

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

## 3. Use cases

### UC-14 Initialize Application Workspace & Manage Storage Locks (`startup`)

```mermaid
classDiagram
    direction LR
    class StartupInputBoundary { <<interface>> +execute(StartupInputData) +shutdown() }
    class StartupInteractor
    class StartupInputData { <<record>> }
    class StartupOutputBoundary { <<interface>> +prepareSuccessView(StartupOutputData) +prepareFailView(String) +prepareInstanceExistView() }
    class StartupOutputData { <<record>> List~TopicSummary~ summaries }
    StartupInteractor ..|> StartupInputBoundary
    StartupInteractor ..> StartupOutputBoundary
    StartupInputBoundary ..> StartupInputData
    StartupOutputBoundary ..> StartupOutputData
    StartupOutputData o-- TopicSummary
```

### UC-1 Create a New Topic from a Root Concept (`create_topic`)

```mermaid
classDiagram
    direction LR
    class CreateTopicInputBoundary { <<interface>> +execute(CreateTopicInputData) }
    class CreateTopicInteractor
    class CreateTopicInputData { <<record>> String title }
    class CreateTopicOutputBoundary { <<interface>> +prepareSuccessView(CreateTopicOutputData) +prepareFailView(String) }
    class CreateTopicOutputData { <<record>> TopicDto topic }
    class LLMOutputBoundary { <<interface>> }
    CreateTopicInteractor ..|> CreateTopicInputBoundary
    CreateTopicInteractor ..> CreateTopicOutputBoundary
    CreateTopicOutputBoundary --|> LLMOutputBoundary
    CreateTopicInputBoundary ..> CreateTopicInputData
    CreateTopicOutputBoundary ..> CreateTopicOutputData
    CreateTopicOutputData o-- TopicDto
```

### UC-13 Load a Saved Topic (Resume) (`load_topic`)

```mermaid
classDiagram
    direction LR
    class LoadTopicInputBoundary { <<interface>> +execute(LoadTopicInputData) }
    class LoadTopicInteractor
    class LoadTopicInputData { <<record>> String topicId }
    class LoadTopicOutputBoundary { <<interface>> +prepareSuccessView(LoadTopicOutputData) +prepareFailView(String) }
    class LoadTopicOutputData { <<record>> TopicDto topic }
    LoadTopicInteractor ..|> LoadTopicInputBoundary
    LoadTopicInteractor ..> LoadTopicOutputBoundary
    LoadTopicInputBoundary ..> LoadTopicInputData
    LoadTopicOutputBoundary ..> LoadTopicOutputData
    LoadTopicOutputData o-- TopicDto
```

### UC-3 Open an Expanded Concept Node (View & Mark Visited) (`open_node`)

```mermaid
classDiagram
    direction LR
    class OpenNodeInputBoundary { <<interface>> +execute(OpenNodeInputData) }
    class OpenNodeInteractor
    class OpenNodeInputData { <<record>> String nodeId }
    class OpenNodeOutputBoundary { <<interface>> +prepareSuccessView(OpenNodeOutputData) +prepareFailView(String) }
    class OpenNodeOutputData { <<record>> NodeDto node; List~NodeDto~ prereqs; List~NodeDto~ children }
    OpenNodeInteractor ..|> OpenNodeInputBoundary
    OpenNodeInteractor ..> OpenNodeOutputBoundary
    OpenNodeInputBoundary ..> OpenNodeInputData
    OpenNodeOutputBoundary ..> OpenNodeOutputData
    OpenNodeOutputData o-- NodeDto
```

### UC-2 Expand a Concept Node (One Level) (`expand_node`)

```mermaid
classDiagram
    direction LR
    class ExpandNodeInputBoundary { <<interface>> +execute(ExpandNodeInputData) }
    class ExpandNodeInteractor
    class ExpandNodeInputData { <<record>> String nodeId }
    class ExpandNodeOutputBoundary { <<interface>> +prepareSuccessView(ExpandNodeOutputData) +prepareFailView(String) }
    class ExpandNodeOutputData { <<record>> NodeDto node; List~NodeDto~ newNodes; List~EdgeDto~ newEdges }
    class LLMOutputBoundary { <<interface>> }
    ExpandNodeInteractor ..|> ExpandNodeInputBoundary
    ExpandNodeInteractor ..> ExpandNodeOutputBoundary
    ExpandNodeOutputBoundary --|> LLMOutputBoundary
    ExpandNodeInputBoundary ..> ExpandNodeInputData
    ExpandNodeOutputBoundary ..> ExpandNodeOutputData
    ExpandNodeOutputData o-- NodeDto
    ExpandNodeOutputData o-- EdgeDto
```

### UC-6 Manually Add a Child Concept (`add_child_node`)

```mermaid
classDiagram
    direction LR
    class AddChildNodeInputBoundary { <<interface>> +execute(AddChildNodeInputData) }
    class AddChildNodeInteractor
    class AddChildNodeInputData { <<record>> String parentId; String childTitle }
    class AddChildNodeOutputBoundary { <<interface>> +prepareSuccessView(AddChildNodeOutputData) +prepareFailView(String) }
    class AddChildNodeOutputData { <<record>> NodeDto newNode; EdgeDto newEdge }
    AddChildNodeInteractor ..|> AddChildNodeInputBoundary
    AddChildNodeInteractor ..> AddChildNodeOutputBoundary
    AddChildNodeInputBoundary ..> AddChildNodeInputData
    AddChildNodeOutputBoundary ..> AddChildNodeOutputData
    AddChildNodeOutputData o-- NodeDto
    AddChildNodeOutputData o-- EdgeDto
```

### UC-7 Delete a Concept Node (`delete_node`)

```mermaid
classDiagram
    direction LR
    class DeleteNodeInputBoundary { <<interface>> +execute(DeleteNodeInputData) }
    class DeleteNodeInteractor
    class DeleteNodeInputData { <<record>> String nodeId; boolean confirmed }
    class DeleteNodeOutputBoundary { <<interface>> +prepareSuccessView(DeleteNodeOutputData) +prepareFailView(String) +prepareConfirmationView(List~DeleteConfirmationData~) }
    class DeleteNodeOutputData { <<record>> List~String~ removedNodeIds }
    class DeleteConfirmationData { <<record>> String nodeId; String title }
    DeleteNodeInteractor ..|> DeleteNodeInputBoundary
    DeleteNodeInteractor ..> DeleteNodeOutputBoundary
    DeleteNodeInputBoundary ..> DeleteNodeInputData
    DeleteNodeOutputBoundary ..> DeleteNodeOutputData
    DeleteNodeOutputBoundary ..> DeleteConfirmationData
```

### UC-5 Rename a Concept Node (`rename_node`)

```mermaid
classDiagram
    direction LR
    class RenameNodeInputBoundary { <<interface>> +execute(RenameNodeInputData) }
    class RenameNodeInteractor
    class RenameNodeInputData { <<record>> String nodeId; String newTitle }
    class RenameNodeOutputBoundary { <<interface>> +prepareSuccessView(RenameNodeOutputData) +prepareFailView(String) }
    class RenameNodeOutputData { <<record>> String nodeId; String newTitle }
    RenameNodeInteractor ..|> RenameNodeInputBoundary
    RenameNodeInteractor ..> RenameNodeOutputBoundary
    RenameNodeInputBoundary ..> RenameNodeInputData
    RenameNodeOutputBoundary ..> RenameNodeOutputData
```

### UC-8 Toggle Mastery of a Concept Node (`toggle_mastery`)

```mermaid
classDiagram
    direction LR
    class ToggleMasteryInputBoundary { <<interface>> +execute(ToggleMasteryInputData) }
    class ToggleMasteryInteractor
    class ToggleMasteryInputData { <<record>> String nodeId }
    class ToggleMasteryOutputBoundary { <<interface>> +prepareSuccessView(ToggleMasteryOutputData) +prepareFailView(String) }
    class ToggleMasteryOutputData { <<record>> String nodeId; String newState }
    ToggleMasteryInteractor ..|> ToggleMasteryInputBoundary
    ToggleMasteryInteractor ..> ToggleMasteryOutputBoundary
    ToggleMasteryInputBoundary ..> ToggleMasteryInputData
    ToggleMasteryOutputBoundary ..> ToggleMasteryOutputData
```

### UC-4 Regenerate a Concept's Overview (`regenerate_overview`)

```mermaid
classDiagram
    direction LR
    class RegenerateOverviewInputBoundary { <<interface>> +execute(RegenerateOverviewInputData) }
    class RegenerateOverviewInteractor
    class RegenerateOverviewInputData { <<record>> String nodeId }
    class RegenerateOverviewOutputBoundary { <<interface>> +prepareSuccessView(RegenerateOverviewOutputData) +prepareFailView(String) }
    class RegenerateOverviewOutputData { <<record>> String nodeId; String overview }
    class LLMOutputBoundary { <<interface>> }
    RegenerateOverviewInteractor ..|> RegenerateOverviewInputBoundary
    RegenerateOverviewInteractor ..> RegenerateOverviewOutputBoundary
    RegenerateOverviewOutputBoundary --|> LLMOutputBoundary
    RegenerateOverviewInputBoundary ..> RegenerateOverviewInputData
    RegenerateOverviewOutputBoundary ..> RegenerateOverviewOutputData
```

### UC-10 Ask a Follow-up Question (`ask_question`)

```mermaid
classDiagram
    direction LR
    class AskQuestionInputBoundary { <<interface>> +execute(AskQuestionInputData) }
    class AskQuestionInteractor
    class AskQuestionInputData { <<record>> String nodeId; String questionText }
    class AskQuestionOutputBoundary { <<interface>> +prepareSuccessView(AskQuestionOutputData) +prepareFailView(String) }
    class AskQuestionOutputData { <<record>> String nodeId; MessageDto question; MessageDto answer }
    class LLMOutputBoundary { <<interface>> }
    AskQuestionInteractor ..|> AskQuestionInputBoundary
    AskQuestionInteractor ..> AskQuestionOutputBoundary
    AskQuestionOutputBoundary --|> LLMOutputBoundary
    AskQuestionInputBoundary ..> AskQuestionInputData
    AskQuestionOutputBoundary ..> AskQuestionOutputData
    AskQuestionOutputData o-- MessageDto
```

### UC-9 Open a Node Conversation (Load History) (`open_conversation`)

```mermaid
classDiagram
    direction LR
    class OpenConversationInputBoundary { <<interface>> +execute(OpenConversationInputData) }
    class OpenConversationInteractor
    class OpenConversationInputData { <<record>> String nodeId }
    class OpenConversationOutputBoundary { <<interface>> +prepareSuccessView(OpenConversationOutputData) +prepareFailView(String) }
    class OpenConversationOutputData { <<record>> ConversationDto conversation }
    OpenConversationInteractor ..|> OpenConversationInputBoundary
    OpenConversationInteractor ..> OpenConversationOutputBoundary
    OpenConversationInputBoundary ..> OpenConversationInputData
    OpenConversationOutputBoundary ..> OpenConversationOutputData
    OpenConversationOutputData o-- ConversationDto
```

### UC-11 Configure API Settings (`settings`)

```mermaid
classDiagram
    direction LR
    class SettingsInputBoundary { <<interface>> +execute(SettingsInputData) +loadSavedSettings() +loadCurrentSettings() }
    class SettingsInteractor
    class SettingsInputData { <<record>> String baseUrl; String modelName; String apiKey }
    class SettingsOutputBoundary { <<interface>> +prepareSuccessView(SettingsOutputData) +prepareFailView(String) +prepareCurrentSettingsView(SettingsOutputData) }
    class SettingsOutputData { <<record>> String baseUrl; String modelName; boolean hasApiKey }
    SettingsInteractor ..|> SettingsInputBoundary
    SettingsInteractor ..> SettingsOutputBoundary
    SettingsInputBoundary ..> SettingsInputData
    SettingsOutputBoundary ..> SettingsOutputData
```

## 4. Interactor dependencies

The gateways (and `ContextBuilder`) each interactor receives through its constructor.
Each interactor also receives its own output boundary.

| Interactor | Depends on |
| --- | --- |
| Startup | StorageSession, TopicRepository |
| CreateTopic | TopicRepository, LLMGateway, a ContextBuilder |
| LoadTopic | TopicRepository |
| OpenNode | TopicRepository |
| ExpandNode | TopicRepository, LLMGateway, a ContextBuilder |
| AddChildNode, RenameNode, ToggleMastery | TopicRepository |
| DeleteNode | TopicRepository |
| RegenerateOverview | TopicRepository, LLMGateway, a ContextBuilder |
| OpenConversation | ConversationRepository |
| AskQuestion | TopicRepository, ConversationRepository, LLMGateway, a ContextBuilder |
| Settings | SettingsGateway |
