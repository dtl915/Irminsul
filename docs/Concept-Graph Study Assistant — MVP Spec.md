# Irminsul — MVP Spec

Nov 1, 2026

## Introduction

Irminsul is a Java desktop app (JavaFX) that turns any topic a student wants to learn into a navigable graph of concepts, generated on demand by an LLM. It is the CSC207 group project. This MVP spec is a reduced copy of the full product spec: the changes are recorded in the change log at the end.

**The problem.** Learning a new field from chat answers leaves knowledge scattered: each answer stands alone, and the student loses track of how ideas connect and what they have already covered.

**The idea.** Every topic becomes a graph of concepts that the student explores visually. The student starts from one concept, sees a short explanation, the 3–5 concepts it builds on (its prerequisites) and its 3–5 sub-concepts, and expands whichever concept they want next, broad or deep. The app tracks what the student has visited and mastered.

**One mode.** Concept learning: enter a concept → an overview plus its prerequisites and sub-concepts, each expandable one level at a time. Every node also has its own conversation for follow-up questions.

**How it runs.** A single-user desktop app. One topic is open at a time; the user creates topics and switches between saved topics from a sidebar, and only one instance of the app runs at a time. Each user enters their own API key for any OpenAI-compatible LLM provider; all topics are stored locally in one SQLite database. Generated content is in English.

## Specification

Every confirmed requirement is below, grouped by area; IDs in parentheses match the team's question list.

### Data model

- **One topic open at a time** (G1). The app keeps every topic the user creates, and the user switches between them from the sidebar. The open topic is stored and displayed as a graph: each node is drawn once, with an arrow for every "builds on" edge. Only one instance of the app runs at a time.
- **A node can have several hierarchy parents** (G15, G18): the hierarchy is a DAG (directed acyclic graph), not a strict tree. Every expanded node has its original parent plus its prerequisites. A concept may link to another concept and also to that concept's ancestor (G3).
- **No node reuse** (R2): every prerequisite and child is created as a new node. Titles the model returns that are already used in the topic are dropped, so an expansion never generates the same concept twice; a renamed or manually added concept can still repeat one, which is a known limitation of the MVP.
- **One edge type, "builds on"** (G2, G17, R1): a hierarchy edge means the child builds on the parent. A node's prerequisites are its parents; its sub-concepts are its children.
- **No cycles** (G4): because every generated node is new (R2), an expansion can never create a cycle. The rule stays for future features that reuse nodes: an edge that would create a cycle is rejected.
- **Deletion** (G5): the user can delete any node except the root. Deleting a node removes the node and every edge that has it as an endpoint, to its parents and to its children. Afterwards, every node that is no longer connected to the root (following edges in either direction) is deleted as well. Because every generated node is new (R2), this removes exactly the nodes that were reached through the deleted node; the root is never affected. Deleting warns first and shows what will be deleted (G23).

### Concept mode

- **Expansion** (C1, C2, C10, C11, R3): one level at a time, on demand. Each expansion returns an overview, 3–5 prerequisites and 3–5 children. The prompt asks for at most 5 of each, the most important ones; one re-prompt if violated, then accepted as is. No lower bound: 0 children makes the node a leaf. Every node is expandable, prerequisites included, so expanding a prerequisite generates its own prerequisites and children.
- **Overview** (C5, C12): a few paragraphs, length chosen by the model, capped at about 200 words.
- **Node actions** (C6, C7): regenerate, rename, delete, and manually add a child.
- **Regeneration** (C14–C17): rewrites the overview only; children are untouched; the current children's titles (only) are sent as context; the old overview is replaced. Adding children never triggers or suggests regeneration.
- **Node conversations** (Q4): every node has its own multi-turn chat thread for follow-up questions about that concept.
- **Rendering** (Q11, Q16): the model's markdown is converted to HTML (commonmark-java, with raw HTML escaped) and shown in a JavaFX `WebView`. LaTeX math is rendered with KaTeX, bundled with the app; invalid LaTeX falls back to raw text.

### Progress

- **States** (P1, P2): unvisited → visited (automatic) → mastered (set manually). An unvisited concept can also be marked mastered directly; unmarking returns it to visited.
- **One node per click** (P4): marking never cascades up or down.
- **Encoding** (P5): icon plus colour, never colour alone.
- **Scope** (P3): the open topic's graph. Navigation is through the graph itself; there is no "next unvisited" button (P6).

### Technical stack

| Area | Decision | ID |
| --- | --- | --- |
| GUI | JavaFX (approved by course staff); mostly AI-generated, which the syllabus allows | — |
| Build | JDK 21; Maven with the Maven Wrapper, so no Maven install is needed to build or run | — |
| LLM access | OpenAI Java SDK with a configurable base URL, model and key; any OpenAI-compatible provider with JSON mode; the team tests with DeepSeek | N10 |
| API key | Entered by the user in settings; stored, with the base URL and model, in the operating system's keyring (java-keyring); never shown again or logged | N1, N2 |
| Output format | An expansion returns the overview, prerequisites and children in one call, in JSON mode; no streaming | Q6 |
| Persistence | SQLite via JDBC behind `TopicRepository` and `ConversationRepository` interfaces; one database for all topics (`~/.irminsul/irminsul.db`); autosave after every change | N3, N4 |
| Single instance | A lock file next to the database (`~/.irminsul/irminsul.lock`), locked through the OS; a second instance says Irminsul is already running and exits | X5 |
| Waiting | Use cases run on one background thread, one at a time (a proxy around each input boundary), with a loading indicator | N5 |
| Language | English | N9 |

### Engineering rules

- The `LLMGateway` and `TopicRepository` sit behind interfaces, so JUnit tests use fakes and never call a real model.
- Before GUI code is generated, the team writes the layer contracts (view models, controller methods) by hand. Generated views only read view models and call controllers.
- Review checklist for generated views: no LLM, file or graph logic in the view; slow work off the JavaFX Application Thread; UI updates on the JavaFX Application Thread (`Platform.runLater`).

## Out of scope and future extensions

The MVP leaves out the items below. The first table was dropped or excluded; the second lists features that could be added later.

| Excluded from the MVP | Reason |
| --- | --- |
| Q&A mode | Reduced for the MVP: topics are created from a concept only |
| Relationship matching | Reduced for the MVP: every generated prerequisite and child is a new node; no automatic links |
| Mini-trees and grafting | Questions no longer create trees; topics are created explicitly instead |
| Synthesis (story 3) | Children are generated together with the parent's overview; folding all children's details into the parent would hurt its quality and exceed the length limit |
| Cross-topic links | Topics are fully isolated; no node or link crosses between topics |
| Streaming answers | Incompatible with one-call JSON output (Q6) |
| "Next unvisited" button | The user navigates the graph directly |
| Export, sharing, user accounts, quizzes, images | Not part of the product idea (to be confirmed under X3) |
| Grouping nodes | Reduced for the MVP: a decomposition returns at most 5 children instead of grouping extras under category nodes |
| Several topics open at once | Reduced for the MVP: one topic is open at a time (switched from the sidebar); no detaching a subtree as a new topic |

| ID | Future extension | Mode |
| --- | --- | --- |
| A1 | The model matches a new question to existing topics; the user merges it into the selected topics, and the model decides where the node goes | Q&A |
| A2 | The user asks a question about a concept, and the app offers to save it as a node in the current topic; the model decides where it goes | Concept |
| A3 | "Decompose again": add new children to an already-decomposed node without removing the existing ones | Concept |
| A4 | Undo: reverse the user's recent changes to a topic | Both |
| A5 | Navigation aid for deep topics: a one-click "back to top" button or a quick overview of the whole graph, so users don't lose track of which level they are on | Concept |
| A6 | Add sub-concepts through a side chat: the user discusses a concept with the LLM in a side chat, and sub-concepts that come up there can be added to the graph | Concept |

## Deferred issues

Fourteen items were deliberately postponed until the code that depends on them was written. All but global memory (M1–M4) and the test size target (N8) are now decided; the decision is in the Note column.

| ID | Issue | Decided when | Note |
| --- | --- | --- | --- |
| C3 | Context sent when generating a node | LLM prompt design | Decided: the topic's name, the node's title, its current prerequisites and children, and every other title in the topic (so none is repeated); no ancestor paths |
| U1 | How the graph view is drawn: a JavaScript graph library in `WebView`, JavaFX shapes with a Java layout library, or JavaFX shapes with the team's own layered layout | GUI design | Decided: JavaFX shapes with the team's own layered layout (`GraphLayout`): every concept sits below what it builds on |
| U2 | Where a node's detail and conversation appear | GUI design | Decided: each on its own screen in the content area, with ← back to the graph |
| U3 | Organize operations in the tree | GUI design | Decided: rename, add child, delete and mark mastered from a card's right-click menu and the detail page's "…" menu; no collapse/expand |
| U5 | Sibling order | GUI design | Decided: placement follows the layout (U1) |
| U6 | Zoom and pan | GUI design | Decided: the graph is dragged to pan, zoomed with buttons or Ctrl and the mouse wheel, and fitted to the window when it opens or grows |
| P8 | Mastered-children count on parent nodes | GUI design | Decided: not shown in the MVP; P4 behaviour is settled |
| M1–M4 | Global memory: collection, contents, editing, use | Memory design | Not designed yet |
| N6 | Failure handling (timeout, rate limit, malformed or empty JSON) | LLM gateway design | Decided: the SDK retries timeouts and rate limits; an empty or malformed answer is asked for once more; then the user sees an error and can retry |
| N7 | Context-window limits for long conversations | LLM gateway design | Decided: only the most recent messages are sent, up to about 24,000 characters |
| N8 | Size target for testing | Test planning | — |

## Open issues

Five questions were open: four on course and process, and one on persistence. X2 and X5 are now decided.

| ID | Question | What is needed |
| --- | --- | --- |
| X1 | Handout requirements: use cases per member, required APIs, test coverage, allowed third-party libraries (OpenJFX, commonmark-java, KaTeX, sqlite-jdbc, OpenAI SDK) | Read the project handout |
| X2 | Who owns which use case | Decided: see the team allocation in the use case specification |
| X3 | Final out-of-scope list | Team agreement on the tables above |
| X4 | Acceptance criteria per story | Rewritten stories; GUI-related criteria after the GUI design |
| X5 | Persistence with one graph per app: does the graph survive closing the app, and how do two running instances avoid writing to the same database? | Decided: every topic is saved in one database and survives closing the app; a single-instance lock stops a second instance |

Next steps:

- [ ] Check the handout against this spec (X1)
- [x] Rewrite the user stories from the confirmed decisions and split them into use cases
- [x] Assign use cases to members (X2) and agree on the out-of-scope list (X3)
- [x] Design the GUI, then settle U and P8 and write the GUI acceptance criteria (X4)

## Change log

**2026-11-01 — MVP reduction**, copied from the full product spec and then reduced:

- **Q&A mode removed** (Q1–Q3, Q5–Q10, Q13–Q15, Q17): no mode toggle, no Questions history, no key-concept links, no topic created from an answer. Topics are created from a concept only.
- **Node conversations and rendering kept** (Q4, Q11, Q16) and moved into Concept mode. Node-conversation answers no longer show links to existing nodes, since those relied on matching.
- **Relationship matching removed** (C4, C13, G20–G22, G24–G27): no candidate search, no two-stage decision, no automatic `RELATED_TO` links, no highlighting of new links, no memory of deleted links. Every decomposition creates new nodes.
- **Consequence for the data model:** nothing creates a second parent or a `RELATED_TO` link, so topics are plain trees in practice. The DAG rules (G3, G15, G18) stay in the model for later.
- **Deletion warning kept** (G23), moved into the data model.
- **Introduction:** one mode instead of two; the two-mode flow diagram removed; automatic linking removed from the product idea.
- **Technical stack and engineering rules:** the output-format row now describes the decomposition call; `ConceptMatcher` removed.
- **Out of scope:** Q&A mode and relationship matching added.
- **Deferred issues:** U4 (showing several parents) and U8 (displaying `RELATED_TO` links) removed; C3 and T1–T4 notes updated; count from 22 to 20.
- **Grouping nodes removed** (C8, C9): no intermediate category nodes and no `category` flag. A decomposition now asks for at most 5 children, the most important sub-concepts, with one re-prompt if violated (C10 updated). Grouping nodes added to Out of scope.

**2026-11-03 — One graph per app:**

- **One graph per app** (G1 updated): the app holds a single topic; to learn another topic, the user opens a new instance of the app.
- **Removed as a result:** detaching a subtree as a new topic (G14); the rule that rename applies to the current topic only (G6), now moot; "detach" from U3's default.
- **Progress scope** (P3) is now the app's single graph.
- **Deferred issues:** topic operations and sidebar (T1–T4) removed; count from 20 to 16.
- **Out of scope:** multiple topics in one app added.
- **Open issues:** X5 added (persistence with one graph per app).
- **Future extensions:** A6 added (add sub-concepts through a side chat with the LLM).

**2026-11-11 — Prerequisites and JavaFX:**

- **Title:** renamed to Irminsul, the product name.
- **Prerequisites added** (R1–R3): every expansion returns 3–5 prerequisites and 3–5 children. Prerequisites are ordinary concept nodes, attached as parents of the expanded node. Every node is expandable, so expanding a prerequisite generates its own prerequisites and children.
- **One edge type, "builds on"** (R1): resolves G2 and G17, which are removed from Deferred issues.
- **No node reuse** (R2): every prerequisite and child is a new node, so expansions cannot create cycles; duplicate concepts are a known limitation.
- **Data model:** the DAG is now in use (an expanded node has its original parent plus its prerequisites); the note that the graph is a plain tree in practice is removed.
- **GUI switched to JavaFX** (approved by course staff): rendering in `WebView` with KaTeX replaces `JEditorPane` and JLaTeXMath; background work runs in a JavaFX `Task`; JDK 21 and the Maven Wrapper added to the stack.
- **Deferred issues:** G2/G17 removed; U4 (a node under several parents) restored; U1 and C3 notes updated; count from 16 to 15.
- **Open issues:** X1's library list updated.
- **Graph view instead of a tree:** each node is drawn once, with an arrow for every "builds on" edge. U4 (showing a node under several parents) resolved and removed; U1 is now how the graph is drawn, deferred until a spike; U6 zoom and pan required; U3 and U5 notes updated for a graph; count from 15 to 14.

**2026-11-12 — Deletion rule (from PR review):**

- **Deletion** (G5) rewritten: deleting a node removes it and every edge with it as an endpoint; then every node no longer connected to the root, ignoring edge direction, is deleted too. The root itself cannot be deleted. Replaces the earlier rule, which only covered edges to children and nodes with no parents left.

**2026-12-05 — Matching the implementation:**

- **Several topics, one at a time** (G1 updated): the app keeps every topic in one SQLite database; the user creates topics and switches between them from a sidebar, and only one instance runs at a time (single-instance lock). Progress scope (P3) is the open topic's graph. Replaces "another topic means another app instance"; the out-of-scope row is now "Several topics open at once."
- **No repeated titles** (R2 updated): titles the model returns that are already used in the topic are dropped.
- **Overview length** (C5): capped at about 200 words instead of 800.
- **Progress** (P1): an unvisited concept can be marked mastered directly.
- **Technical stack:** the API key and provider settings are stored in the OS keyring instead of a config file; one database for all topics; a single-instance row added; use cases run on one background thread instead of a JavaFX `Task`.
- **Deferred issues:** C3, U1, U2, U3, U5, U6, P8, N6 and N7 decided; M1–M4 and N8 remain open.
- **Open issues:** X2 and X5 decided; next steps ticked.
