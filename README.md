# Project Name
Irminsul

## Team Information

### Team Members
- Tianle Duan ([@dtl915](https://github.com/dtl915))
- Claire Xiang ([@Rubynight-X](https://github.com/Rubynight-X))
- Kehan Li ([@FWLightless](https://github.com/FWLightless))
---

## Project Description

### Domain

Irminsul is a JavaFX desktop study assistant that turns any topic a student wants to learn into a navigable graph of concepts, generated on demand by an LLM. The student starts from one concept and gets a short overview, the 3–5 concepts it builds on (its prerequisites) and its 3–5 sub-concepts, and expands whichever concept they want next, broad or deep. The app tracks what the student has visited and mastered, and every concept has its own conversation for follow-up questions.

The full specification is in [`docs/Concept-Graph Study Assistant — MVP Spec.md`](docs/Concept-Graph%20Study%20Assistant%20%E2%80%94%20MVP%20Spec.md).

---

## User Stories

### User Story 1 — Start a topic (Kehan Li)

As a learner, I want to type a concept I want to learn and get a starting map of what it builds on and what it leads to, so that I can see where it fits before I start. (UC-1)

### User Story 2 — Explore the map (Kehan Li)

As a learner, I want to expand any concept on the map one level, open it to read a short overview, and ask for a fresh overview when it isn't clear, so that I can go broad or deep at my own pace. (UC-2, UC-3, UC-4)

### User Story 3 — Ask follow-up questions (Kehan Li)

As a learner, I want to ask follow-up questions about a concept, so that I can clear up what its overview doesn't explain. (UC-10)

### User Story 4 — Shape the map (Claire Xiang)

As a learner, I want to rename concepts, add a sub-concept the AI missed, and delete a branch I don't need after seeing exactly what will be removed, so that the map matches how I learn. (UC-5, UC-6, UC-7)

### User Story 5 — Track progress (Tianle Duan)

As a learner, I want to mark concepts as mastered and see each concept's progress on the map, so that I know what I still need to study. (UC-8)

### User Story 6 — Come back later (Tianle Duan)

As a learner, I want to resume any of my saved topics, with each concept's past questions, so that I can study over several sessions. (UC-9, UC-13)

### User Story 7 — Use my own AI provider (Tianle Duan)

As a learner, I want to enter my own AI provider and API key once, so that the app works with the service I choose. (UC-11)

---

## Use Cases

The full use cases are in [`docs/irminsul_use_cases_specification.md`](docs/irminsul_use_cases_specification.md).

| ID | Use Case |
|----|----------|
| UC-1 | Create a New Topic from a Root Concept |
| UC-2 | Expand a Concept Node (One Level) |
| UC-3 | Open an Expanded Concept Node (View & Mark Visited) |
| UC-4 | Regenerate a Concept's Overview |
| UC-5 | Rename a Concept Node |
| UC-6 | Manually Add a Child Concept |
| UC-7 | Delete a Concept Node |
| UC-8 | Toggle Mastery of a Concept Node |
| UC-9 | Open a Node Conversation (Load History) |
| UC-10 | Ask a Follow-up Question |
| UC-11 | Configure API Settings |
| UC-12 | Persist the Topic Graph (Autosave) |
| UC-13 | Load a Saved Topic (Resume) |
| UC-14 | Initialize Application Workspace & Manage Storage Locks |

---

## Minimal Viable Product (MVP)

| Team Member | MVP Use Case |
|-------------|--------------|
| Kehan Li | UC-1, UC-2, UC-3, UC-4, UC-10 |
| Claire Xiang | UC-5, UC-6, UC-7, UC-12 |
| Tianle Duan | UC-8, UC-9, UC-11, UC-13, UC-14 |

---

## Entities

The entities are in `src/main/java/entity`. They import only `java.util` and `java.time`, so they don't depend on any other layer. The full design, with every method and invariant, is in [`docs/data_structure.md`](docs/data_structure.md); the class diagram is under [Design Diagrams](#uml-class-diagram).

### Entity 1 — `Topic`

One subject the student is learning: a graph of concepts. It owns all its nodes and the edges between them.

| Field | Type | Description |
|-------|------|-------------|
| `id` | `String` | UUID, never changes |
| `name` | `String` | Topic name, never blank |
| `rootNodeId` | `String` | The concept the student started from; the root can't be deleted |
| `nodes` | `Map<String, ConceptNode>` | Every concept in the topic, by ID |
| `edges` | `List<Edge>` | Every "builds on" link; kept here, not in the nodes, so a concept can have several parents |

Main methods: `addPrereq` and `addChild` (add a concept with its edge), `getPrereqs` and `getChildren`, `isCyclic` (an edge that would make a cycle is rejected), `getDeleteNodeImpact` (the concepts a delete would remove: the node and everything no longer connected to the root) and `removeNode`.

### Entity 2 — `ConceptNode`

One concept in the graph. It knows only about itself; its links to other concepts are edges in `Topic`.

| Field | Type | Description |
|-------|------|-------------|
| `id` | `String` | UUID, never changes |
| `title` | `String` | The concept's name, never blank |
| `overview` | `String` | Markdown overview from the LLM; `""` until the first expansion |
| `state` | `ConceptNode.States` | `UNVISITED` → `VISITED` (automatic) → `MASTERED` (toggled by the student) |
| `expanded` | `boolean` | `true` once its prerequisites and children have been generated; never goes back to `false` |

Main methods: `markVisited`, `markMastered`, `markExpanded`, `setTitle`, `setOverview`.

### Entity 3 — `Edge`

A record `(fromNodeId, toNodeId)` meaning "*to* builds on *from*": `from` is a prerequisite of `to`, and `to` is a child of `from`. It is a value object with no ID of its own, and an edge from a node to itself is rejected.

### Entity 4 — `Conversation`

The follow-up questions and answers for one concept (`nodeId`), as a list of `Message`s, oldest first. Main methods: `getMessages`, `isEmpty`, `addMessage`.

### Entity 5 — `Message`

A record `(role, content, timestamp)`. `role` is `USER` or `ASSISTANT`, matching the chat API's role names; `content` can't be blank.

---

## API Usage

**API Name:** OpenAI Chat Completions API, through any OpenAI-compatible provider. The team develops and tests with [DeepSeek](https://api-docs.deepseek.com/) (base URL `https://api.deepseek.com`, model `deepseek-chat`).

**Documentation:**
- OpenAI Chat Completions: <https://platform.openai.com/docs/api-reference/chat>
- OpenAI Java SDK (`com.openai:openai-java` 4.117.0): <https://github.com/openai/openai-java>
- DeepSeek API: <https://api-docs.deepseek.com/>

**How it is used in the program:**

The use cases only see the `LLMGateway` interface (`use_case/gateway`). Its implementation, `OpenAiLlmGateway` in `data_access`, builds the prompts (`LlmPrompts`) and sends them through `OpenAiChatClient`, which calls the API with the OpenAI Java SDK using the base URL, model and key from Settings.

| Request | Use case | What is sent | What comes back |
|---------|----------|--------------|-----------------|
| Expand | UC-1, UC-2 | The topic name, the concept's title, its current prerequisites and children, and the other titles already in the topic | JSON (JSON mode): `{"overview", "prerequisites", "children"}`, with 3–5 of each |
| Regenerate | UC-4 | The concept's title and its children's titles | A new markdown overview |
| Ask | UC-10 | The concept's title and overview, recent questions and answers (up to 24,000 characters), and the new question | A markdown answer |

- **Checks on the answer:** an empty or unreadable answer is asked for once more. If an expansion has more than 5 prerequisites or children, the model is asked once to shorten it. Titles that are blank or already in the topic (ignoring case) are dropped.
- **Timeouts:** 60 seconds per request, with up to 2 retries by the SDK. Requests run on a background thread, so the window stays responsive.
- **Errors:** if no provider is set, a red banner says so and offers **Open Settings**; other failures show a banner with the reason, and the graph doesn't change.
- **The API key** is entered in Settings and stored in the operating system's keyring (`java-keyring`), never in the database or a file. It is never shown again or logged.

---

## Design Diagrams

### UML Class Diagram

Generated from the code. The Mermaid sources are in [`docs/uml/`](docs/uml/).

**Entities**

![Entity class diagram](docs/uml/entities.svg)

**Clean Architecture layers**, shown with UC-2 (Expand a Concept Node). Every other use case has the same shape: a controller calls an input boundary, the interactor works on the entities through gateway interfaces, and a presenter updates the view models that the JavaFX views observe.

![Architecture class diagram](docs/uml/uc02_expand_node.svg)

**The other use cases and the GUI** have the same diagram in [`docs/uml/`](docs/uml/), (`uc01_create_topic` … `uc14_startup`, one per use case, as `.mmd` sources and `.svg` renders). [`gui.mmd`](docs/uml/gui.mmd) shows the views, the controllers each one calls and the view models it observes, and [`gui_navigation.mmd`](docs/uml/gui_navigation.mmd) shows which screen follows which.

The dependency rule holds throughout: `entity` imports only the JDK, `use_case` imports only `entity`, and no inner layer imports an outer one. `app/AppBuilder` is the only class that knows every layer; it wires the use cases together and wraps each input boundary in `BackgroundUseCases`, a proxy that runs the use case on one background thread.

### Sequence Diagrams

One per use case, in [`docs/sequence_diagrams/`](docs/sequence_diagrams/):

| Use Case | Diagram |
|----------|---------|
| UC-1 Create a New Topic | [SequenceDiagramUC1.svg](docs/sequence_diagrams/SequenceDiagramUC1.svg) |
| UC-2 Expand a Concept Node | [SequenceDiagramUC2.svg](docs/sequence_diagrams/SequenceDiagramUC2.svg) |
| UC-3 Open an Expanded Concept Node | [SequenceDiagramUC3.svg](docs/sequence_diagrams/SequenceDiagramUC3.svg) |
| UC-4 Regenerate a Concept's Overview | [SequenceDiagramUC4.svg](docs/sequence_diagrams/SequenceDiagramUC4.svg) |
| UC-5 Rename a Concept Node | [SequenceDiagramUC5.svg](docs/sequence_diagrams/SequenceDiagramUC5.svg) |
| UC-6 Manually Add a Child Concept | [SequenceDiagramUC6.svg](docs/sequence_diagrams/SequenceDiagramUC6.svg) |
| UC-7 Delete a Concept Node | [SequenceDiagramUC7.svg](docs/sequence_diagrams/SequenceDiagramUC7.svg) |
| UC-8 Toggle Mastery | [SequenceDiagramUC8.svg](docs/sequence_diagrams/SequenceDiagramUC8.svg) |
| UC-9 Open a Node Conversation | [SequenceDiagramUC9.svg](docs/sequence_diagrams/SequenceDiagramUC9.svg) |
| UC-10 Ask a Follow-up Question | [SequenceDiagramUC10.svg](docs/sequence_diagrams/SequenceDiagramUC10.svg) |
| UC-11 Configure API Settings | [SequenceDiagramUC11.svg](docs/sequence_diagrams/SequenceDiagramUC11.svg) |
| UC-12 Persist the Topic Graph | [SequenceDiagramUC12.svg](docs/sequence_diagrams/SequenceDiagramUC12.svg) |
| UC-13 Load a Saved Topic | [SequenceDiagramUC13.svg](docs/sequence_diagrams/SequenceDiagramUC13.svg) |
| UC-14 Initialize Workspace & Storage Lock | [SequenceDiagramUC14.svg](docs/sequence_diagrams/SequenceDiagramUC14.svg) |

---

## How to Run

**You need:** JDK 21 and an API key for an OpenAI-compatible provider (for example DeepSeek). Maven is not needed: the project includes the Maven Wrapper.

1. Clone the repository:
   ```bash
   git clone https://github.com/dtl915/Irminsul.git
   cd Irminsul
   ```
2. Start the app:
   ```bash
   ./mvnw javafx:run        # macOS / Linux
   mvnw.cmd javafx:run      # Windows
   ```
   In IntelliJ IDEA you can instead run `app.Main`, or the Maven goal `javafx:run`.
3. Open **Settings** and enter the provider's base URL, model name and API key, then **Save**. For DeepSeek:
   - Base URL: `https://api.deepseek.com`
   - Model: `deepseek-chat`
4. Type a concept you want to learn and create the topic.

To build and run all the tests (the same command CI runs):

```bash
./mvnw verify
```

Where the app keeps its data:
- Topics, concepts and questions: `~/.irminsul/irminsul.db` (SQLite).
- Single-instance lock: `~/.irminsul/irminsul.lock`. A second copy of the app says "Irminsul is already running" and closes.
- Provider settings and API key: the operating system's keyring (Windows Credential Manager, macOS Keychain, or the Secret Service on Linux).

---

## Notes

### Documentation

| Document | Contents |
|----------|----------|
| [MVP Spec](docs/Concept-Graph%20Study%20Assistant%20%E2%80%94%20MVP%20Spec.md) | Scope, requirements, technical stack and change log |
| [Use Case Specification](docs/irminsul_use_cases_specification.md) | UC-1 to UC-14: main flows and alternative flows |
| [Use Case Classes](docs/use_case_classes.md) | The classes each use case uses, by layer |
| [Data Structure](docs/data_structure.md) | Entities: fields, methods and invariants |
| [Database Design](docs/database_design.md) | SQLite tables, keys and rules |
| [Project Structure](docs/project_structure.md) | Every package and file |
| [GUI Interaction Flow](docs/Irminsul_GUI_Interaction_Flow.docx) and [storyboard](docs/GUI_design/GUI.pdf) | Screens and how the user moves between them; screenshots in [`docs/GUI_design/Irminsul_storyboard_v2/`](docs/GUI_design/Irminsul_storyboard_v2/) |
| [Sequence diagrams](docs/sequence_diagrams/) and [class diagrams](docs/uml/) | Design diagrams |

### Third-party libraries

JavaFX 21 (GUI), OpenAI Java SDK (LLM requests), sqlite-jdbc (storage), java-keyring (API key storage), commonmark-java (markdown to HTML), KaTeX (math in overviews and answers, bundled with the app) and JUnit 5 (tests).
