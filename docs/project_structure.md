# Project Structure

Generated from the files tracked by git (`.github` and `.vscode` omitted; the KaTeX font files are collapsed into one line, and test folders are shown without their files).

```text
Irminsul/
├── .mvn/
│   └── wrapper/
│       └── maven-wrapper.properties
├── docs/
│   ├── GUI_design/
│   │   ├── Irminsul_storyboard_v2/
│   │   │   ├── 01_startup_empty.png
│   │   │   ├── 02_missing_api_key.png
│   │   │   ├── 03_settings_dialog.png
│   │   │   ├── 04_settings_saved.png
│   │   │   ├── 05_creating_topic.png
│   │   │   ├── 06_initial_graph.png
│   │   │   ├── 07_expanding_node.png
│   │   │   ├── 08_node_context_menu.png
│   │   │   ├── 09_rename_dialog.png
│   │   │   ├── 10_add_child_dialog.png
│   │   │   ├── 11_concept_detail.png
│   │   │   ├── 12_detail_more_menu.png
│   │   │   ├── 13_regenerating_overview.png
│   │   │   ├── 14_asking_question.png
│   │   │   ├── 15_mastered_with_answer.png
│   │   │   ├── 16_graph_mastered.png
│   │   │   ├── 17_delete_confirm.png
│   │   │   ├── 18_llm_error_banner.png
│   │   │   └── 19_already_running.png
│   │   └── GUI.pdf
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
│   ├── uml/
│   │   ├── uc01_create_topic.mmd … uc14_startup.mmd   (one .mmd and one .svg per use case)
│   │   ├── gui.mmd, gui.svg
│   │   ├── gui_navigation.mmd, gui_navigation.svg
│   │   ├── entities.mmd
│   │   └── entities.svg
│   ├── Concept-Graph Study Assistant — MVP Spec.md
│   ├── data_structure.md
│   ├── database_design.md
│   ├── Irminsul_GUI_Interaction_Flow.docx
│   ├── irminsul_use_cases_specification.md
│   ├── project_structure.md
│   └── use_case_classes.md
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   ├── app/
│   │   │   │   ├── AppBuilder.java
│   │   │   │   ├── BackgroundUseCases.java
│   │   │   │   ├── IrminsulApp.java
│   │   │   │   └── Main.java
│   │   │   ├── data_access/
│   │   │   │   ├── dao/
│   │   │   │   │   ├── EdgeDao.java
│   │   │   │   │   ├── MessageDao.java
│   │   │   │   │   ├── NodeDao.java
│   │   │   │   │   ├── TopicDao.java
│   │   │   │   │   └── TopicRow.java
│   │   │   │   ├── ChatClient.java
│   │   │   │   ├── ChatMessage.java
│   │   │   │   ├── ExpansionContext.java
│   │   │   │   ├── ExpansionJsonParser.java
│   │   │   │   ├── FileStorageSession.java
│   │   │   │   ├── InvalidAnswerException.java
│   │   │   │   ├── JdbcConversationRepository.java
│   │   │   │   ├── JdbcTopicRepository.java
│   │   │   │   ├── LlmPrompts.java
│   │   │   │   ├── LocalSettingsGateway.java
│   │   │   │   ├── MarkdownCleaner.java
│   │   │   │   ├── OpenAiChatClient.java
│   │   │   │   ├── OpenAiLlmGateway.java
│   │   │   │   └── SqliteDatabase.java
│   │   │   ├── entity/
│   │   │   │   ├── ConceptNode.java
│   │   │   │   ├── Conversation.java
│   │   │   │   ├── Edge.java
│   │   │   │   ├── Message.java
│   │   │   │   └── Topic.java
│   │   │   ├── interface_adapter/
│   │   │   │   ├── add_child_node/
│   │   │   │   │   ├── AddChildNodeController.java
│   │   │   │   │   └── AddChildNodePresenter.java
│   │   │   │   ├── ask_question/
│   │   │   │   │   ├── AskQuestionController.java
│   │   │   │   │   └── AskQuestionPresenter.java
│   │   │   │   ├── create_topic/
│   │   │   │   │   ├── CreateTopicController.java
│   │   │   │   │   └── CreateTopicPresenter.java
│   │   │   │   ├── delete_node/
│   │   │   │   │   ├── DeleteNodeController.java
│   │   │   │   │   └── DeleteNodePresenter.java
│   │   │   │   ├── expand_node/
│   │   │   │   │   ├── ExpandNodeController.java
│   │   │   │   │   └── ExpandNodePresenter.java
│   │   │   │   ├── load_topic/
│   │   │   │   │   ├── LoadTopicController.java
│   │   │   │   │   └── LoadTopicPresenter.java
│   │   │   │   ├── notice/
│   │   │   │   │   └── NoticeController.java
│   │   │   │   ├── open_conversation/
│   │   │   │   │   ├── OpenConversationController.java
│   │   │   │   │   └── OpenConversationPresenter.java
│   │   │   │   ├── open_node/
│   │   │   │   │   ├── OpenNodeController.java
│   │   │   │   │   └── OpenNodePresenter.java
│   │   │   │   ├── regenerate_overview/
│   │   │   │   │   ├── RegenerateOverviewController.java
│   │   │   │   │   └── RegenerateOverviewPresenter.java
│   │   │   │   ├── rename_node/
│   │   │   │   │   ├── RenameNodeController.java
│   │   │   │   │   └── RenameNodePresenter.java
│   │   │   │   ├── settings/
│   │   │   │   │   ├── SettingsController.java
│   │   │   │   │   └── SettingsPresenter.java
│   │   │   │   ├── startup/
│   │   │   │   │   ├── StartupController.java
│   │   │   │   │   └── StartupPresenter.java
│   │   │   │   ├── toggle_mastery/
│   │   │   │   │   ├── ToggleMasteryController.java
│   │   │   │   │   └── ToggleMasteryPresenter.java
│   │   │   │   └── view_model/
│   │   │   │       ├── conversation/
│   │   │   │       │   ├── ConversationViewModel.java
│   │   │   │       │   └── ConversationViewState.java
│   │   │   │       ├── graph/
│   │   │   │       │   ├── TopicViewModel.java
│   │   │   │       │   └── TopicViewState.java
│   │   │   │       ├── node_detail/
│   │   │   │       │   ├── NodeDetailViewModel.java
│   │   │   │       │   └── NodeDetailViewState.java
│   │   │   │       ├── notice/
│   │   │   │       │   ├── NoticeViewModel.java
│   │   │   │       │   └── NoticeViewState.java
│   │   │   │       ├── settings/
│   │   │   │       │   ├── SettingsViewModel.java
│   │   │   │       │   └── SettingsViewState.java
│   │   │   │       ├── startup/
│   │   │   │       │   ├── StartupViewModel.java
│   │   │   │       │   └── StartupViewState.java
│   │   │   │       └── ViewModel.java
│   │   │   ├── use_case/
│   │   │   │   ├── add_child_node/
│   │   │   │   │   ├── AddChildNodeInputBoundary.java
│   │   │   │   │   ├── AddChildNodeInputData.java
│   │   │   │   │   ├── AddChildNodeInteractor.java
│   │   │   │   │   ├── AddChildNodeOutputBoundary.java
│   │   │   │   │   └── AddChildNodeOutputData.java
│   │   │   │   ├── ask_question/
│   │   │   │   │   ├── AskQuestionInputBoundary.java
│   │   │   │   │   ├── AskQuestionInputData.java
│   │   │   │   │   ├── AskQuestionInteractor.java
│   │   │   │   │   ├── AskQuestionOutputBoundary.java
│   │   │   │   │   └── AskQuestionOutputData.java
│   │   │   │   ├── create_topic/
│   │   │   │   │   ├── CreateTopicInputBoundary.java
│   │   │   │   │   ├── CreateTopicInputData.java
│   │   │   │   │   ├── CreateTopicInteractor.java
│   │   │   │   │   ├── CreateTopicOutputBoundary.java
│   │   │   │   │   └── CreateTopicOutputData.java
│   │   │   │   ├── delete_node/
│   │   │   │   │   ├── DeleteConfirmationData.java
│   │   │   │   │   ├── DeleteNodeInputBoundary.java
│   │   │   │   │   ├── DeleteNodeInputData.java
│   │   │   │   │   ├── DeleteNodeInteractor.java
│   │   │   │   │   ├── DeleteNodeOutputBoundary.java
│   │   │   │   │   └── DeleteNodeOutputData.java
│   │   │   │   ├── exceptions/
│   │   │   │   │   ├── LLMException.java
│   │   │   │   │   ├── MissingSettingsException.java
│   │   │   │   │   └── RepositoryException.java
│   │   │   │   ├── expand_node/
│   │   │   │   │   ├── ExpandNodeInputBoundary.java
│   │   │   │   │   ├── ExpandNodeInputData.java
│   │   │   │   │   ├── ExpandNodeInteractor.java
│   │   │   │   │   ├── ExpandNodeOutputBoundary.java
│   │   │   │   │   └── ExpandNodeOutputData.java
│   │   │   │   ├── gateway/
│   │   │   │   │   ├── ConceptContext.java
│   │   │   │   │   ├── ConversationRepository.java
│   │   │   │   │   ├── ExpansionResult.java
│   │   │   │   │   ├── LLMGateway.java
│   │   │   │   │   ├── ProviderSettings.java
│   │   │   │   │   ├── SettingsGateway.java
│   │   │   │   │   ├── StorageSession.java
│   │   │   │   │   ├── TopicRepository.java
│   │   │   │   │   └── TopicSummary.java
│   │   │   │   ├── load_topic/
│   │   │   │   │   ├── LoadTopicInputBoundary.java
│   │   │   │   │   ├── LoadTopicInputData.java
│   │   │   │   │   ├── LoadTopicInteractor.java
│   │   │   │   │   ├── LoadTopicOutputBoundary.java
│   │   │   │   │   └── LoadTopicOutputData.java
│   │   │   │   ├── open_conversation/
│   │   │   │   │   ├── OpenConversationInputBoundary.java
│   │   │   │   │   ├── OpenConversationInputData.java
│   │   │   │   │   ├── OpenConversationInteractor.java
│   │   │   │   │   ├── OpenConversationOutputBoundary.java
│   │   │   │   │   └── OpenConversationOutputData.java
│   │   │   │   ├── open_node/
│   │   │   │   │   ├── OpenNodeInputBoundary.java
│   │   │   │   │   ├── OpenNodeInputData.java
│   │   │   │   │   ├── OpenNodeInteractor.java
│   │   │   │   │   ├── OpenNodeOutputBoundary.java
│   │   │   │   │   └── OpenNodeOutputData.java
│   │   │   │   ├── regenerate_overview/
│   │   │   │   │   ├── RegenerateOverviewInputBoundary.java
│   │   │   │   │   ├── RegenerateOverviewInputData.java
│   │   │   │   │   ├── RegenerateOverviewInteractor.java
│   │   │   │   │   ├── RegenerateOverviewOutputBoundary.java
│   │   │   │   │   └── RegenerateOverviewOutputData.java
│   │   │   │   ├── rename_node/
│   │   │   │   │   ├── RenameNodeInputBoundary.java
│   │   │   │   │   ├── RenameNodeInputData.java
│   │   │   │   │   ├── RenameNodeInteractor.java
│   │   │   │   │   ├── RenameNodeOutputBoundary.java
│   │   │   │   │   └── RenameNodeOutputData.java
│   │   │   │   ├── settings/
│   │   │   │   │   ├── SettingsInputBoundary.java
│   │   │   │   │   ├── SettingsInputData.java
│   │   │   │   │   ├── SettingsInteractor.java
│   │   │   │   │   ├── SettingsOutputBoundary.java
│   │   │   │   │   └── SettingsOutputData.java
│   │   │   │   ├── share/
│   │   │   │   │   ├── ChildTitlesContextBuilder.java
│   │   │   │   │   ├── ContextBuilder.java
│   │   │   │   │   ├── ConversationDto.java
│   │   │   │   │   ├── EdgeDto.java
│   │   │   │   │   ├── LLMOutputBoundary.java
│   │   │   │   │   ├── MessageDto.java
│   │   │   │   │   ├── NodeDto.java
│   │   │   │   │   ├── TitleOverviewContextBuilder.java
│   │   │   │   │   └── TopicDto.java
│   │   │   │   ├── startup/
│   │   │   │   │   ├── StartupInputBoundary.java
│   │   │   │   │   ├── StartupInputData.java
│   │   │   │   │   ├── StartupInteractor.java
│   │   │   │   │   ├── StartupOutputBoundary.java
│   │   │   │   │   └── StartupOutputData.java
│   │   │   │   └── toggle_mastery/
│   │   │   │       ├── ToggleMasteryInputBoundary.java
│   │   │   │       ├── ToggleMasteryInputData.java
│   │   │   │       ├── ToggleMasteryInteractor.java
│   │   │   │       ├── ToggleMasteryOutputBoundary.java
│   │   │   │       └── ToggleMasteryOutputData.java
│   │   │   └── view/
│   │   │       ├── components/
│   │   │       │   ├── ConfirmDialog.java
│   │   │       │   ├── GraphLayout.java
│   │   │       │   ├── Icons.java
│   │   │       │   ├── LoadingIndicator.java
│   │   │       │   ├── MarkdownRenderer.java
│   │   │       │   ├── MarkdownView.java
│   │   │       │   ├── MessageBanner.java
│   │   │       │   └── TextInputDialog.java
│   │   │       ├── ConceptActions.java
│   │   │       ├── ConversationView.java
│   │   │       ├── DialogHost.java
│   │   │       ├── FreshError.java
│   │   │       ├── GraphView.java
│   │   │       ├── MainWindow.java
│   │   │       ├── NodeDetailView.java
│   │   │       ├── SettingsDialog.java
│   │   │       └── StartupView.java
│   │   └── resources/
│   │       ├── db/
│   │       │   └── schema.sql
│   │       └── view/
│   │           ├── web/
│   │           │   ├── katex/
│   │           │   │   ├── contrib/
│   │           │   │   │   ├── auto-render.min.js
│   │           │   │   │   └── mhchem.min.js
│   │           │   │   ├── fonts/
│   │           │   │   │   └── … (KaTeX font files)
│   │           │   │   ├── katex.min.css
│   │           │   │   ├── katex.min.js
│   │           │   │   └── LICENSE
│   │           │   ├── conversation.css
│   │           │   └── markdown.css
│   │           └── irminsul.css
│   └── test/
│       └── java/
│           ├── app/
│           ├── data_access/
│           │   └── dao/
│           ├── entity/
│           ├── interface_adapter/
│           │   ├── add_child_node/
│           │   ├── ask_question/
│           │   ├── create_topic/
│           │   ├── delete_node/
│           │   ├── expand_node/
│           │   ├── load_topic/
│           │   ├── notice/
│           │   ├── open_conversation/
│           │   ├── open_node/
│           │   ├── regenerate_overview/
│           │   ├── rename_node/
│           │   ├── settings/
│           │   ├── startup/
│           │   ├── toggle_mastery/
│           │   └── view_model/
│           │       ├── conversation/
│           │       ├── settings/
│           │       └── startup/
│           ├── use_case/
│           │   ├── add_child_node/
│           │   ├── ask_question/
│           │   ├── create_topic/
│           │   ├── delete_node/
│           │   ├── expand_node/
│           │   ├── gateway/
│           │   ├── load_topic/
│           │   ├── open_conversation/
│           │   ├── open_node/
│           │   ├── regenerate_overview/
│           │   ├── rename_node/
│           │   ├── settings/
│           │   ├── share/
│           │   ├── startup/
│           │   └── toggle_mastery/
│           └── view/
│               └── components/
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
| `use_case` | Use cases | one package per use case (input/output boundary, input/output data, interactor), plus `gateway` (data-access interfaces and their data), `share` (DTOs, `LLMOutputBoundary`, and the `ContextBuilder`s that decide what the model is told about a concept) and `exceptions` |
| `interface_adapter` | Interface adapters | one package per use case (controller, presenter); `notice` (`NoticeController`, for dismissing the shared notice and reporting errors no use case reported); and `view_model` (a view model and view state per screen, plus `notice` for the shared notice) |
| `data_access` | Frameworks & drivers | gateway implementations: `SqliteDatabase` and the JDBC repositories (using the `dao` classes); `LocalSettingsGateway` (provider settings and API key, kept in the system keyring); `OpenAiLlmGateway`, which builds prompts with `LlmPrompts`, sends them through `OpenAiChatClient` (any OpenAI-compatible API), reads expansions with `ExpansionJsonParser` and tidies markdown with `MarkdownCleaner`; and `FileStorageSession` (the lock that keeps a second copy of the app from opening the same data) |
| `view` | Frameworks & drivers | JavaFX screens: `MainWindow` (sidebar and screen switching, implements `DialogHost`), `StartupView`, `GraphView`, `NodeDetailView`, `ConversationView`, `SettingsDialog`; `ConceptActions` (the actions on a concept shared by the graph and the detail screen) |
| `view.components` | Frameworks & drivers | reusable pieces: `GraphLayout` (row layout of the concept graph), markdown and math rendering (`MarkdownRenderer`, `MarkdownView`), dialogs, banner, icons, loading indicator |
| `app` | Main | entry point (`Main`, `IrminsulApp`); `AppBuilder` wires every layer together; `BackgroundUseCases` runs use cases off the JavaFX thread |

| Resource | Contents |
|---|---|
| `db/schema.sql` | SQLite tables, created on first use by `SqliteDatabase` |
| `view/irminsul.css` | JavaFX stylesheet for every screen |
| `view/web/` | styles for the markdown shown in web views, and KaTeX (with its `auto-render` and `mhchem` extensions) for math |
