# Project Structure

Generated from the working tree (`.git`, `.github`, `target`, `.vscode` and compiled output omitted).

```text
Irminsul/
├── .mvn/
│   └── wrapper/
│       └── maven-wrapper.properties
├── docs/
│   ├── sequence_diagrams/
│   │   ├── SequenceDiagramUC1.svg
│   │   ├── SequenceDiagramUC10.svg
│   │   ├── SequenceDiagramUC11.svg
│   │   ├── SequenceDiagramUC12.svg
│   │   ├── SequenceDiagramUC13.svg
│   │   ├── SequenceDiagramUC14.svg
│   │   ├── SequenceDiagramUC2.svg
│   │   ├── SequenceDiagramUC3.svg
│   │   ├── SequenceDiagramUC4.svg
│   │   ├── SequenceDiagramUC5.svg
│   │   ├── SequenceDiagramUC6.svg
│   │   ├── SequenceDiagramUC7.svg
│   │   ├── SequenceDiagramUC8.svg
│   │   └── SequenceDiagramUC9.svg
│   ├── Concept-Graph Study Assistant — MVP Spec.md
│   ├── data_structure.md
│   ├── database_design.md
│   ├── irminsul_use_cases_specification.md
│   └── use_case_classes.md
├── src/
│   ├── main/
│   │   └── java/
│   │       ├── app/
│   │       │   ├── IrminsulApp.java
│   │       │   └── Main.java
│   │       ├── data_access/
│   │       │   ├── dao/
│   │       │   │   ├── EdgeDao.java
│   │       │   │   ├── MessageDao.java
│   │       │   │   ├── NodeDao.java
│   │       │   │   ├── TopicDao.java
│   │       │   │   └── TopicRow.java
│   │       │   ├── FileStorageSession.java
│   │       │   ├── JdbcConversationRepository.java
│   │       │   ├── JdbcTopicRepository.java
│   │       │   ├── LocalSettingsGateway.java
│   │       │   └── OpenAiLlmGateway.java
│   │       ├── entity/
│   │       │   ├── ConceptNode.java
│   │       │   ├── Conversation.java
│   │       │   ├── Edge.java
│   │       │   ├── Message.java
│   │       │   └── Topic.java
│   │       ├── interface_adapter/
│   │       │   ├── add_child_node/
│   │       │   │   ├── AddChildNodeController.java
│   │       │   │   └── AddChildNodePresenter.java
│   │       │   ├── ask_question/
│   │       │   │   ├── AskQuestionController.java
│   │       │   │   └── AskQuestionPresenter.java
│   │       │   ├── create_topic/
│   │       │   │   ├── CreateTopicController.java
│   │       │   │   └── CreateTopicPresenter.java
│   │       │   ├── delete_node/
│   │       │   │   ├── DeleteNodeController.java
│   │       │   │   └── DeleteNodePresenter.java
│   │       │   ├── expand_node/
│   │       │   │   ├── ExpandNodeController.java
│   │       │   │   └── ExpandNodePresenter.java
│   │       │   ├── load_topic/
│   │       │   │   ├── LoadTopicController.java
│   │       │   │   └── LoadTopicPresenter.java
│   │       │   ├── open_conversation/
│   │       │   │   ├── OpenConversationController.java
│   │       │   │   └── OpenConversationPresenter.java
│   │       │   ├── open_node/
│   │       │   │   ├── OpenNodeController.java
│   │       │   │   └── OpenNodePresenter.java
│   │       │   ├── regenerate_overview/
│   │       │   │   ├── RegenerateOverviewController.java
│   │       │   │   └── RegenerateOverviewPresenter.java
│   │       │   ├── rename_node/
│   │       │   │   ├── RenameNodeController.java
│   │       │   │   └── RenameNodePresenter.java
│   │       │   ├── settings/
│   │       │   │   ├── SettingsController.java
│   │       │   │   └── SettingsPresenter.java
│   │       │   ├── startup/
│   │       │   │   ├── StartupController.java
│   │       │   │   └── StartupPresenter.java
│   │       │   ├── toggle_mastery/
│   │       │   │   ├── ToggleMasteryController.java
│   │       │   │   └── ToggleMasteryPresenter.java
│   │       │   └── view_model/
│   │       │       ├── conversation/
│   │       │       │   ├── ConversationViewModel.java
│   │       │       │   └── ConversationViewState.java
│   │       │       ├── graph/
│   │       │       │   ├── TopicViewModel.java
│   │       │       │   └── TopicViewState.java
│   │       │       ├── node_detail/
│   │       │       │   ├── NodeDetailViewModel.java
│   │       │       │   └── NodeDetailViewState.java
│   │       │       ├── settings/
│   │       │       │   ├── SettingsViewModel.java
│   │       │       │   └── SettingsViewState.java
│   │       │       ├── startup/
│   │       │       │   ├── StartupViewModel.java
│   │       │       │   └── StartupViewState.java
│   │       │       ├── ViewManagerModel.java
│   │       │       └── ViewModel.java
│   │       ├── use_case/
│   │       │   ├── add_child_node/
│   │       │   │   ├── AddChildNodeInputBoundary.java
│   │       │   │   ├── AddChildNodeInputData.java
│   │       │   │   ├── AddChildNodeInteractor.java
│   │       │   │   ├── AddChildNodeOutputBoundary.java
│   │       │   │   └── AddChildNodeOutputData.java
│   │       │   ├── ask_question/
│   │       │   │   ├── AskQuestionInputBoundary.java
│   │       │   │   ├── AskQuestionInputData.java
│   │       │   │   ├── AskQuestionInteractor.java
│   │       │   │   ├── AskQuestionOutputBoundary.java
│   │       │   │   └── AskQuestionOutputData.java
│   │       │   ├── create_topic/
│   │       │   │   ├── CreateTopicInputBoundary.java
│   │       │   │   ├── CreateTopicInputData.java
│   │       │   │   ├── CreateTopicInteractor.java
│   │       │   │   ├── CreateTopicOutputBoundary.java
│   │       │   │   └── CreateTopicOutputData.java
│   │       │   ├── delete_node/
│   │       │   │   ├── DeleteConfirmationData.java
│   │       │   │   ├── DeleteNodeInputBoundary.java
│   │       │   │   ├── DeleteNodeInputData.java
│   │       │   │   ├── DeleteNodeInteractor.java
│   │       │   │   ├── DeleteNodeOutputBoundary.java
│   │       │   │   └── DeleteNodeOutputData.java
│   │       │   ├── exceptions/
│   │       │   │   ├── LLMException.java
│   │       │   │   ├── MissingSettingsException.java
│   │       │   │   └── RepositoryException.java
│   │       │   ├── expand_node/
│   │       │   │   ├── ExpandNodeInputBoundary.java
│   │       │   │   ├── ExpandNodeInputData.java
│   │       │   │   ├── ExpandNodeInteractor.java
│   │       │   │   ├── ExpandNodeOutputBoundary.java
│   │       │   │   └── ExpandNodeOutputData.java
│   │       │   ├── gateway/
│   │       │   │   ├── ConceptContext.java
│   │       │   │   ├── ConversationRepository.java
│   │       │   │   ├── ExpansionResult.java
│   │       │   │   ├── LLMGateway.java
│   │       │   │   ├── ProviderSettings.java
│   │       │   │   ├── SettingsGateway.java
│   │       │   │   ├── StorageSession.java
│   │       │   │   ├── TopicRepository.java
│   │       │   │   └── TopicSummary.java
│   │       │   ├── load_topic/
│   │       │   │   ├── LoadTopicInputBoundary.java
│   │       │   │   ├── LoadTopicInputData.java
│   │       │   │   ├── LoadTopicInteractor.java
│   │       │   │   ├── LoadTopicOutputBoundary.java
│   │       │   │   └── LoadTopicOutputData.java
│   │       │   ├── open_conversation/
│   │       │   │   ├── OpenConversationInputBoundary.java
│   │       │   │   ├── OpenConversationInputData.java
│   │       │   │   ├── OpenConversationInteractor.java
│   │       │   │   ├── OpenConversationOutputBoundary.java
│   │       │   │   └── OpenConversationOutputData.java
│   │       │   ├── open_node/
│   │       │   │   ├── OpenNodeInputBoundary.java
│   │       │   │   ├── OpenNodeInputData.java
│   │       │   │   ├── OpenNodeInteractor.java
│   │       │   │   ├── OpenNodeOutputBoundary.java
│   │       │   │   └── OpenNodeOutputData.java
│   │       │   ├── regenerate_overview/
│   │       │   │   ├── RegenerateOverviewInputBoundary.java
│   │       │   │   ├── RegenerateOverviewInputData.java
│   │       │   │   ├── RegenerateOverviewInteractor.java
│   │       │   │   ├── RegenerateOverviewOutputBoundary.java
│   │       │   │   └── RegenerateOverviewOutputData.java
│   │       │   ├── rename_node/
│   │       │   │   ├── RenameNodeInputBoundary.java
│   │       │   │   ├── RenameNodeInputData.java
│   │       │   │   ├── RenameNodeInteractor.java
│   │       │   │   ├── RenameNodeOutputBoundary.java
│   │       │   │   └── RenameNodeOutputData.java
│   │       │   ├── settings/
│   │       │   │   ├── SettingsInputBoundary.java
│   │       │   │   ├── SettingsInputData.java
│   │       │   │   ├── SettingsInteractor.java
│   │       │   │   ├── SettingsOutputBoundary.java
│   │       │   │   └── SettingsOutputData.java
│   │       │   ├── share/
│   │       │   │   ├── ContextBuilder.java
│   │       │   │   ├── ConversationDto.java
│   │       │   │   ├── EdgeDto.java
│   │       │   │   ├── LLMOutputBoundary.java
│   │       │   │   ├── MessageDto.java
│   │       │   │   ├── NodeDto.java
│   │       │   │   └── TopicDto.java
│   │       │   ├── startup/
│   │       │   │   ├── StartupInputBoundary.java
│   │       │   │   ├── StartupInputData.java
│   │       │   │   ├── StartupInteractor.java
│   │       │   │   ├── StartupOutputBoundary.java
│   │       │   │   └── StartupOutputData.java
│   │       │   └── toggle_mastery/
│   │       │       ├── ToggleMasteryInputBoundary.java
│   │       │       ├── ToggleMasteryInputData.java
│   │       │       ├── ToggleMasteryInteractor.java
│   │       │       ├── ToggleMasteryOutputBoundary.java
│   │       │       └── ToggleMasteryOutputData.java
│   │       └── view/
│   │           ├── GraphView.java
│   │           └── StartupView.java
│   └── test/
│       └── java/
│           ├── app/
│           ├── data_access/
│           ├── entity/
│           ├── interface_adapter/
│           ├── use_case/
│           └── view/
├── .gitignore
├── mvnw
├── mvnw.cmd
├── pom.xml
└── README.md
```

## Layers (Clean Architecture)

| Package | Layer | Contents |
|---|---|---|
| `entity` | Entities | `ConceptNode`, `Topic`, `Edge`, `Conversation`, `Message` |
| `use_case` | Use cases | one package per use case (input/output boundary, input/output data, interactor), plus `gateway` (data-access interfaces and their data), `share` (DTOs, `LLMOutputBoundary`, `ContextBuilder`) and `exceptions` |
| `interface_adapter` | Interface adapters | one package per use case (controller, presenter) and `view_model` (view models and view states) |
| `data_access` | Frameworks & drivers | gateway implementations: JDBC repositories (using the `dao` classes), settings file, OpenAI client, storage lock |
| `view` | Frameworks & drivers | JavaFX views |
| `app` | Main | application entry point |
