# Irminsul — MVP Spec

Nov 1, 2026

## Introduction

Irminsul is a Java desktop app (JavaFX) that turns any topic a student wants to learn into a navigable graph of concepts, generated on demand by an LLM. It is the CSC207 group project. This MVP spec is a reduced copy of the full product spec: the changes are recorded in the change log at the end.

**The problem.** Learning a new field from chat answers leaves knowledge scattered: each answer stands alone, and the student loses track of how ideas connect and what they have already covered.

**The idea.** Every topic becomes a graph of concepts that the student explores visually. The student starts from one concept, sees a short explanation, the 3–5 concepts it builds on (its prerequisites) and its 3–5 sub-concepts, and expands whichever concept they want next, broad or deep. The app tracks what the student has visited and mastered.

**One mode.** Concept learning: enter a concept → an overview plus its prerequisites and sub-concepts, each expandable one level at a time. Every node also has its own conversation for follow-up questions.

**How it runs.** A single-user desktop app. Each running app holds exactly one topic; to learn another topic, the user opens a new instance of the app. Each user enters their own API key for any OpenAI-compatible LLM provider; data is stored locally in SQLite. Generated content is in English.

## Specification

Every confirmed requirement is below, grouped by area; IDs in parentheses match the team's question list.

### Data model

- **One graph per app** (G1). The app holds a single topic, stored and displayed as a graph: each node is drawn once, with an arrow for every "builds on" edge. Another topic means another app instance.
- **A node can have several hierarchy parents** (G15, G18): the hierarchy is a DAG (directed acyclic graph), not a strict tree. Every expanded node has its original parent plus its prerequisites. A concept may link to another concept and also to that concept's ancestor (G3).
- **No node reuse** (R2): every prerequisite and child is created as a new node. The same concept can therefore appear more than once in a graph; this is a known limitation of the MVP.
- **One edge type, "builds on"** (G2, G17, R1): a hierarchy edge means the child builds on the parent. A node's prerequisites are its parents; its sub-concepts are its children.
- **No cycles** (G4): because every generated node is new (R2), an expansion can never create a cycle. The rule stays for future features that reuse nodes: an edge that would create a cycle is rejected.
- **Deletion** (G5): the user can delete any node except the root. Deleting a node removes the node and every edge that has it as an endpoint, to its parents and to its children. Afterwards, every node that is no longer connected to the root (following edges in either direction) is deleted as well. Because every generated node is new (R2), this removes exactly the nodes that were reached through the deleted node; the root is never affected. Deleting warns first and shows what will be deleted (G23).

### Concept mode

- **Expansion** (C1, C2, C10, C11, R3): one level at a time, on demand. Each expansion returns an overview, 3–5 prerequisites and 3–5 children. The prompt asks for at most 5 of each, the most important ones; one re-prompt if violated, then accepted as is. No lower bound: 0 children makes the node a leaf. Every node is expandable, prerequisites included, so expanding a prerequisite generates its own prerequisites and children.
- **Overview** (C5, C12): a few paragraphs, length chosen by the model, capped at about 800 words.
- **Node actions** (C6, C7): regenerate, rename, delete, and manually add a child.
- **Regeneration** (C14–C17): rewrites the overview only; children are untouched; the current children's titles (only) are sent as context; the old overview is replaced. Adding children never triggers or suggests regeneration.
- **Node conversations** (Q4): every node has its own multi-turn chat thread for follow-up questions about that concept.
- **Rendering** (Q11, Q16): the model's markdown is converted to HTML (commonmark-java, with raw HTML escaped) and shown in a JavaFX `WebView`. LaTeX math is rendered with KaTeX, bundled with the app; invalid LaTeX falls back to raw text.

### Progress

- **States** (P1, P2): unvisited → visited (automatic) → mastered (set manually).
- **One node per click** (P4): marking never cascades up or down.
- **Encoding** (P5): icon plus colour, never colour alone.
- **Scope** (P3): the app's single graph. Navigation is through the graph itself; there is no "next unvisited" button (P6).

### Technical stack

| Area | Decision | ID |
| --- | --- | --- |
| GUI | JavaFX (approved by course staff); mostly AI-generated, which the syllabus allows | — |
| Build | JDK 21; Maven with the Maven Wrapper, so no Maven install is needed to build or run | — |
| LLM access | OpenAI Java SDK with a configurable base URL, model and key; any OpenAI-compatible provider with JSON mode; the team tests with DeepSeek | N10 |
| API key | Entered by the user in settings; stored in a config file in the user's home folder; never logged | N1, N2 |
| Output format | An expansion returns the overview, prerequisites and children in one call, in JSON mode; no streaming | Q6 |
| Persistence | SQLite via JDBC behind a `TopicRepository` interface; autosave after every change | N3, N4 |
| Waiting | LLM calls run in a JavaFX `Task` with a loading indicator | N5 |
| Language | English | N9 |

### Engineering rules

- The `LLMGateway` and `TopicRepository` sit behind interfaces, so JUnit tests use fakes and never call a real model.
- Before GUI code is generated, the team writes the layer contracts (view models, controller methods) by hand. Generated views only read view models and call controllers.
- Review checklist for generated views: no LLM, file or graph logic in the view; slow work in a JavaFX `Task`; UI updates on the JavaFX Application Thread (`Platform.runLater`).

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
| Multiple topics in one app | Reduced for the MVP: one graph per app; no topic sidebar, no switching topics, no detaching a subtree as a new topic |

| ID | Future extension | Mode |
| --- | --- | --- |
| A1 | The model matches a new question to existing topics; the user merges it into the selected topics, and the model decides where the node goes | Q&A |
| A2 | The user asks a question about a concept, and the app offers to save it as a node in the current topic; the model decides where it goes | Concept |
| A3 | "Decompose again": add new children to an already-decomposed node without removing the existing ones | Concept |
| A4 | Undo: reverse the user's recent changes to a topic | Both |
| A5 | Navigation aid for deep topics: a one-click "back to top" button or a quick overview of the whole graph, so users don't lose track of which level they are on | Concept |
| A6 | Add sub-concepts through a side chat: the user discusses a concept with the LLM in a side chat, and sub-concepts that come up there can be added to the graph | Concept |

## Deferred issues

Fourteen items are deliberately postponed; each must be decided before the code that depends on it is written.

| ID | Issue | Decided when | Note |
| --- | --- | --- | --- |
| C3 | Context sent when generating a node | LLM prompt design | An expanded node has several parents, so it has several ancestor paths |
| U1 | How the graph view is drawn: a JavaScript graph library in `WebView`, JavaFX shapes with a Java layout library, or JavaFX shapes with the team's own layered layout | GUI design | The largest implementation choice; spike first (about 30 nodes, layered layout, click to open, zoom and pan) |
| U2 | Where a node's detail and conversation appear | GUI design | Default: right-side panel |
| U3 | Organize operations in the tree | GUI design | Default: rename, delete, add child; collapse/expand was a tree concept and needs rethinking for a graph |
| U5 | Sibling order | GUI design | A tree concept; in a graph, placement follows the layout (U1) |
| U6 | Zoom and pan | GUI design | Required: each expansion adds up to 10 nodes, so the graph outgrows the window; how it works is decided with U1 |
| P8 | Mastered-children count on parent nodes | GUI design | Display only; P4 behaviour is settled |
| M1–M4 | Global memory: collection, contents, editing, use | Memory design | Not designed yet |
| N6 | Failure handling (timeout, rate limit, malformed or empty JSON) | LLM gateway design | DeepSeek's JSON mode can return empty content |
| N7 | Context-window limits for long conversations | LLM gateway design | — |
| N8 | Size target for testing | Test planning | — |

## Open issues

Five questions remain: four on course and process, and one on persistence raised by the one-graph-per-app reduction.

| ID | Question | What is needed |
| --- | --- | --- |
| X1 | Handout requirements: use cases per member, required APIs, test coverage, allowed third-party libraries (OpenJFX, commonmark-java, KaTeX, sqlite-jdbc, OpenAI SDK) | Read the project handout |
| X2 | Who owns which use case | Rewritten stories, then a team meeting |
| X3 | Final out-of-scope list | Team agreement on the tables above |
| X4 | Acceptance criteria per story | Rewritten stories; GUI-related criteria after the GUI design |
| X5 | Persistence with one graph per app: does the graph survive closing the app, and how do two running instances avoid writing to the same database? | Team decision |

Next steps:

- [ ] Check the handout against this spec (X1)
- [ ] Rewrite the user stories from the confirmed decisions and split them into use cases
- [ ] Assign use cases to members (X2) and agree on the out-of-scope list (X3)
- [ ] Design the GUI, then settle U and P8 and write the GUI acceptance criteria (X4)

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
