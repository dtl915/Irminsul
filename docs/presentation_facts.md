# Presentation fact check

Checked against `main` at `ca8c8dd` on 2026-12-06. `./mvnw -q verify` passed (exit 0). GitHub data comes from `gh` for `dtl915/Irminsul`.

## Summary: what to fix on the slides

**Checkstyle is NOT set up.** It isn't in `pom.xml`, `.github/workflows/ci.yaml` or any commit on any branch (`git log --all -S checkstyle` finds nothing). So there's no Checkstyle evidence for the rubric: no config, no CI step, no violation count, and no PR that fixed a finding. A one-off run with the standard rule sets finds 2,411 issues (Sun) or 5,826 (Google); see B.3.

Claims that are FALSE or PARTLY true:

| Claim | Verdict | In short |
|---|---|---|
| C5 "Interactors are tested with in-memory repositories and a fake LLM" | PARTLY | Every interactor has a test, but only 4 of 13 use the shared `InMemory*` repositories. The other 9 use small fakes written inside each test. |
| C9 "Asks once more for more than 5 items" | PARTLY | It asks once more, but the second answer is kept even if it still has more than 5. |
| C9 No API key | (clarify) | Shows a red banner with an **Open Settings** button. It does not switch to Settings. There's no warning at startup, only when an LLM request is made. |
| C10 UC-2 save failure | Differs from UC-1, with a visible bug | Expand shows the new nodes and then a save error. Create topic shows only the error. With Expand, the banner wrongly says "Your graph hasn't changed." and offers **Retry**, which then fails with "This concept can't be expanded." |
| C15 "ViewManagerModel is gone" | FALSE | `interface_adapter/view_model/ViewManagerModel.java` still exists (unused in code). Three docs still mention it. |
| C16 PR #56 "15 real topics" | PARTLY | The 15 topics are listed in `DeepSeekSmokeRun.java:45-49`, and the PR says they were tried by hand. No results from those runs are recorded anywhere. PR #56 had no reviews or comments. |
| A.1 "Reviewed PRs" | (clarify) | 24 PRs have a review, but 22 of those reviews are Copilot's. Only 4 PRs (#9, #13, #14, #18) were reviewed by a teammate. |

Everything else checked is TRUE (C1, C2, C3, C4, C6, C7, C8, C11–C14).

---

## A. Numbers

**A.1 Pull requests:** `gh pr list --state all --limit 500`

- 46 PRs: 43 merged, 2 closed without merging, 1 open (#61, "docs: bring the user stories, specs and diagrams up to date with the code", by FWLightless).
- PR numbers run from 1 to 61. The numbers in between belong to issues, which share the numbering.
- PRs with at least one review: 24.
  - 22 have a review by `copilot-pull-request-reviewer`.
  - 4 have a review by a teammate (#9, #13, #14, #18). By reviewer: dtl915 10, Rubynight-X 1.
  - Review states: 28 commented, 3 changes requested, 2 approved.
- The ruleset requires a PR, but `required_approving_review_count` is 0.

**A.2 CI:** `gh run list --limit 500`

- 89 workflow runs, all "Java CI with Maven": 87 succeeded and 2 failed. Runs 45936559454 and 45936535707 failed on 2026-11-27, on PRs from the branches `regenerate-overview-uc4` and `open-node-uc3`. The API's `total_count` is also 89.
- 62 runs were for pull requests and 27 for pushes. The oldest run is from 2026-11-24.
- **CI is required on `main`.** It's set by ruleset 25761422 ("main", active, nobody can bypass it), not by classic branch protection (`.../branches/main/protection` returns "Branch not protected").
- The ruleset's rules are: `deletion`, `non_fast_forward`, `pull_request`, `required_linear_history` and `required_status_checks` (`context: "test"`).

**A.3 Tests:** from `target/surefire-reports`

- **577 tests, 0 failures, 0 errors, 0 skipped**, in 82 test classes.
- `DeepSeekSmokeRun` is a `main` program, not a test, so it isn't counted.

| Layer | Test classes run | Tests |
|---|---|---|
| entity | 5 | 59 |
| use_case | 16 | 133 |
| interface_adapter | 40 | 171 |
| data_access | 17 (+2 abstract contract tests run through subclasses) | 176 |
| view | 2 (`GraphLayoutTest`, `MarkdownRendererTest`) | 24 |
| app | 2 | 14 |

**A.4 Issues:** `gh issue list --state all --limit 500`

- 15 issues: 14 closed, 1 open.

**A.5 Per member:**

`git shortlog -sn --all` counts commits:

| Person | Commits | GitHub login | Merged PRs |
|---|---|---|---|
| Claire | 148 | Rubynight-X | 12 |
| Harry | 136 (132 as "Harry" + 4 as "Tianle Duan") | dtl915 | 20 |
| FWLightless | 129 (125 + 4) | FWLightless | 11 |

- "Harry" and "Tianle Duan" are the same person, with the same email address.
- FWLightless committed under two email addresses that differ by one letter.
- Rubynight-X is Claire: the commits in their PRs are by "Claire".

## B. Checkstyle

1. **Not configured.**
   - There's no Checkstyle plugin in `pom.xml`. Its plugins are compiler, enforcer, surefire and javafx.
   - There's no config file: `find . -iname "*checkstyle*"` finds nothing.
   - `./mvnw verify` does not run it, so it can't fail the build.
2. **Not in CI.** `.github/workflows/ci.yaml` has a single build step:
   ```yaml
   - name: Build, test and check
     run: ./mvnw -B verify
   ```
3. **No count exists for the project**, because Checkstyle was never set up.
   - For reference, I ran it once from the command line on `src/main/java` (173 files). This wrote only `target/`; the repo is unchanged.
   - Command: `./mvnw org.apache.maven.plugins:maven-checkstyle-plugin:3.6.0:checkstyle -Dcheckstyle.config.location=<rule set>`
   - **sun_checks** (the plugin's default): 2,411 issues. Top 5: LineLength 771, FinalParameters 678, JavadocVariable 345, HiddenField 162, PackageName 147.
   - **google_checks**: 5,826 warnings. Top 5: Indentation 5,175 (Google uses 2-space indents, the code uses 4), CustomImportOrder 240, LineLength 191, PackageName 147, MissingJavadocType 29.
   - PackageName fires because of the underscores in `use_case`, `interface_adapter` and `data_access`.
   - There's no earlier count to compare with, since Checkstyle was never added.
4. **No PR fixed a Checkstyle finding.** None could exist.
5. See the top of this report.

## C. Claims

**C1 "13 interactors" and the five gateway interfaces: TRUE.**
- `find use_case -name '*Interactor.java'` finds 13: AddChildNode, AskQuestion, CreateTopic, DeleteNode, ExpandNode, LoadTopic, OpenConversation, OpenNode, RegenerateOverview, RenameNode, Settings, Startup, ToggleMastery.
- UC-12 (autosave) has no interactor; the other interactors save as part of their work.
- The interfaces in `use_case/gateway` are exactly `TopicRepository`, `ConversationRepository`, `LLMGateway`, `SettingsGateway` and `StorageSession`.
- The same package also holds 4 data records: `ConceptContext`, `ExpansionResult`, `ProviderSettings`, `TopicSummary`.

**C2 "Entities import only java.util / java.time": TRUE.** `grep -n "^import" entity/*.java` lists only `java.util.*` and `java.time.Instant`. `Edge.java` has no imports.

**C3 Dependency rule: TRUE. No import points outward.**
- `use_case` imports nothing from `interface_adapter`, `data_access`, `view`, `app`, `javafx` or `java.sql`. Its only non-JDK imports are `entity` (39) and `use_case` (83).
- `entity` imports only `java.*`.
- `interface_adapter` imports nothing from `data_access`, `view` or `app`, and has no JavaFX.
- `data_access` imports nothing from `interface_adapter`, `view` or `app`.
- I also searched for fully qualified names used without an import, and found none.

Allowed, but worth knowing:
- **View states hold use-case DTOs.**
  - `TopicViewState` holds `TopicDto`, `NodeDto`, `EdgeDto` and `DeleteConfirmationData`.
  - `NodeDetailViewState` holds `NodeDto`.
  - `ConversationViewState` holds `ConversationDto` and `MessageDto`.
  - `StartupViewState` holds `use_case.gateway.TopicSummary`.
  - `CreateTopicPresenter.java:19` also imports `TopicSummary`.
- **Views import DTOs.**
  - DTOs from `use_case.share`: `GraphView.java:55-57`, `NodeDetailView.java:29-30`, `ConversationView.java:24-26`, `ConceptActions.java:18-20`, `MainWindow.java:37`, `components/GraphLayout.java:15`.
  - `use_case.gateway.TopicSummary`: `MainWindow.java:36`.
- **`app/` is the composition root** and imports every layer: use_case 33, interface_adapter 34, data_access 6, view 7, javafx 5.

**C4 "Presenters receive plain DTOs, never entities": TRUE.**
- Every `*OutputData` record and every output-boundary method takes only DTOs, Strings, lists of these, `DeleteConfirmationData` or `TopicSummary`.
- `NodeDto`, `EdgeDto`, `TopicDto` and `MessageDto` import entities only for their static `from(entity)` factories. For example, `TopicDto.java:28` is `from(Topic)`, while the record's fields are `String` and `List<NodeDto>`/`List<EdgeDto>`.

**C5 "Tested with in-memory repositories and a fake LLM": PARTLY.**
- Every one of the 13 interactors has a `*InteractorTest`.
- The shared `InMemoryTopicRepository` / `InMemoryConversationRepository` (in `src/test/java/data_access`) are used only by AddChildNode, DeleteNode, RenameNode and ToggleMastery.
- The other 9 tests use small `FakeRepo` / `FakeGateway` / `FakeSession` classes written inside each test.
- `use_case/gateway/FakeLLMGateway` is used by CreateTopic, ExpandNode and RegenerateOverview, and by AskQuestion through its subclass `RecordingLlm`.

**C6 Data persistence: TRUE.**
- The schema is `src/main/resources/db/schema.sql`. It has four tables and `PRAGMA user_version = 1`:

```sql
CREATE TABLE topics (
    id            TEXT      NOT NULL PRIMARY KEY,
    topic_name    TEXT      NOT NULL CHECK (length(trim(topic_name)) > 0),
    root_node_id  TEXT      NOT NULL,
    updated_at    INTEGER   NOT NULL,
    FOREIGN KEY (id, root_node_id) REFERENCES nodes (topic_id, id) DEFERRABLE INITIALLY DEFERRED
);
CREATE TABLE nodes (
    id            TEXT      NOT NULL PRIMARY KEY,
    topic_id      TEXT      NOT NULL,
    title         TEXT      NOT NULL CHECK (length(trim(title)) > 0),
    overview      TEXT      NOT NULL DEFAULT '',
    node_state    TEXT      NOT NULL DEFAULT 'UNVISITED' CHECK (node_state IN ('UNVISITED', 'VISITED', 'MASTERED')),
    expanded      INTEGER   NOT NULL DEFAULT 0 CHECK (expanded IN (0, 1)),
    UNIQUE (topic_id, id),
    FOREIGN KEY (topic_id) REFERENCES topics (id) ON DELETE CASCADE
);
CREATE TABLE edges (
    topic_id      TEXT      NOT NULL,
    from_node_id  TEXT      NOT NULL,
    to_node_id    TEXT      NOT NULL,
    PRIMARY KEY (from_node_id, to_node_id),
    CHECK (from_node_id != to_node_id),
    FOREIGN KEY (topic_id, from_node_id) REFERENCES nodes (topic_id, id) ON DELETE CASCADE,
    FOREIGN KEY (topic_id, to_node_id) REFERENCES nodes (topic_id, id) ON DELETE CASCADE
);
CREATE TABLE messages(
    id            INTEGER   NOT NULL PRIMARY KEY AUTOINCREMENT,
    node_id       TEXT      NOT NULL,
    sender_role   TEXT      NOT NULL CHECK (sender_role IN ('USER', 'ASSISTANT')),
    content       TEXT      NOT NULL CHECK (length(trim(content)) > 0),
    sent_at       INTEGER   NOT NULL,
    FOREIGN KEY (node_id) REFERENCES nodes (id) ON DELETE CASCADE
);
```

- It also creates three indexes: `idx_edges_to`, `idx_edges_topic` and `idx_messages_node`.
- **Database file:** `~/.irminsul/irminsul.db` (`AppBuilder.java:103-105`).
- **One DAO per table:** `TopicDao`, `NodeDao`, `EdgeDao` and `MessageDao` in `data_access/dao`, plus the row record `TopicRow`.
- **Deleting a node is one transaction.**
  - `JdbcTopicRepository.deleteNodes` (`:92-115`) runs `setAutoCommit(false)`, deletes each node and touches the topic, then commits, or rolls back on error.
  - Edges and messages go with their nodes through `ON DELETE CASCADE`.
  - Foreign keys are switched on for every connection: `SqliteDatabase.java:54`, `PRAGMA foreign_keys = ON`.
  - `DeleteNodeInteractor.java:63` deletes from storage first, then from the in-memory topic.

**C7 "API key in the OS keyring, not the database": TRUE.**
- `data_access/LocalSettingsGateway` stores the base URL, model and key as one Properties text, under service `irminsul`, account `provider-settings` (`:17-18`, `:29`).
- It uses the `com.github.javakeyring:java-keyring` library, version 1.0.4 (`pom.xml:43-46`).
- None of the database tables has a settings column.

**C8 "A lock file stops a second copy": TRUE.**
- `data_access/FileStorageSession` takes `FileChannel.tryLock()` (`:44`) on `~/.irminsul/irminsul.lock` (`AppBuilder.java:106`).
- A second copy calls `prepareInstanceExistView` (`StartupInteractor.java:40`). That sets the fatal error "Irminsul is already running" (`StartupPresenter.java:32`).
- `MainWindow.showFatal` (`:445-450`) then shows a dialog: "Irminsul can't continue, so this window will close." OK closes the app.
- This is covered by `StartupFileStorageIntegrationTest`, which starts a second process (`LockHolderMain`).

**C9 LLM:**
- **SDK:** `com.openai:openai-java` 4.117.0 (`pom.xml:54-57`).
- **Classes:** `OpenAiLlmGateway` implements `LLMGateway`, and `OpenAiChatClient` implements `ChatClient`. The other classes are `LlmPrompts`, `ExpansionJsonParser`, `ExpansionContext`, `MarkdownCleaner` and `InvalidAnswerException`.
- **JSON mode for expand:** `OpenAiChatClient.java:164` uses `ResponseFormatJsonObject`.

What each request sends and gets back:

| Request | Sent | Received |
|---|---|---|
| Expand | `ExpansionContext`: topic name, node title, its prerequisite and child titles, and the other titles in the topic | JSON `{"overview", "prerequisites", "children"}` |
| Regenerate | `ChildTitlesContextBuilder` gives the title and the child titles (`:34`) | markdown text |
| Ask | `TitleOverviewContextBuilder` gives the title and overview (`:27`), plus recent history and the question | markdown text |

- Both text answers go through `MarkdownCleaner`.
- **24,000-character history:** `HISTORY_CHARACTER_LIMIT = 24_000` (`OpenAiLlmGateway.java:45`). `recentMessages` keeps the newest messages that fit, and drops a leading answer so the history starts with a question.
- **Ask once more when the answer is empty or broken:** `MAX_ATTEMPTS = 2` (`:38`) in `requestExpansionWith` and `requestText`. After that it throws `LLMException`.
- **More than 5 items: PARTLY.**
  - `MAX_NEIGHBOURS = 5` (`:36`). If either list is longer, `requestShorterExpansion` asks once more.
  - The second answer is "accepted as is, even if it is still too long" (Javadoc at about `:96-100`).
  - If the second request fails, the first answer is used.
- **Duplicate titles are dropped:** `cleaned`/`takenTitles` drop blank titles and any title already in the topic or earlier in the same answer, ignoring case.
- **SDK retries:** `TIMEOUT = 60 s` and `MAX_RETRIES = 2` (`OpenAiChatClient.java:38-40`), passed to the SDK client.
- **No API key: a banner, not a switch to Settings.**
  - `OpenAiChatClient` throws `MissingSettingsException` (`:118`, `:122`).
  - Four interactors catch it and call `prepareMissingSettingsView`: CreateTopic `:100`, ExpandNode `:130`, RegenerateOverview `:122`, AskQuestion `:188`.
  - Their presenters set `NoticeViewState.withMissingSettings()`, which says "No API key set. Add your LLM provider details in Settings."
  - `MainWindow.onNoticeChanged` (`:430-437`) shows it as a red banner with an **Open Settings** button.
  - Startup does not check for a key, so the banner appears only after the first LLM request.
  - The Javadoc in `ExpandNodeInteractor.java:59` and `:121` still says "the settings screen is requested", which is out of date.

**C10 UC-2 save failure: save runs before `prepareSuccessView`, but the success view is shown even when the save fails.**

`ExpandNodeInteractor.addExpansion`, `:171-178`:
```java
        markVisitedIfUnvisited(node);
        node.markExpanded();
        boolean saved = save(topic);

        presenter.prepareSuccessView(outputOf(node, prereqs, children));
        if (!saved) {
            presenter.prepareFailView(SAVE_FAILED);
        }
```

`CreateTopicInteractor.execute`, `:77-84`, where a failed save shows only the error:
```java
        root.markExpanded();
        if (!save(topic)) {
            presenter.prepareFailView(SAVE_FAILED);
            return;
        }

        TopicDto topicDto = TopicDto.from(topic);
        presenter.prepareSuccessView(new CreateTopicOutputData(topicDto));
```

What the user sees when the save fails after an expansion:
- The new nodes do appear. The error then comes through `ExpandNodePresenter.prepareFailView` and `TopicViewState.withError`.
- The expansion is still marked as running when the error arrives, so `GraphView.showTopicError` (`:280-295`) treats it as a failed expansion.
- I reproduced this with the real `AppBuilder` wiring, a fake LLM and a `save` that throws. The banner said:
  - **"Couldn't expand “Neural Networks”. Couldn't save your changes. Your graph hasn't changed."** with **Retry**, while the graph had the new nodes and `expanded=true`.
  - After pressing Retry: **"Couldn't expand “Neural Networks”. This concept can't be expanded. Your graph hasn't changed."**
- The difference from UC-1 is intended: the Javadoc cites UC-12 3a. But the banner text is wrong in this case.

**C11 `ExpandNodeInteractor.execute`, copied exactly (`:65-84`):**
```java
    @Override
    public void execute(ExpandNodeInputData inputData) {
        Topic topic = currentTopic();
        if (topic == null) {
            return;
        }
        String nodeId = inputData.nodeId();
        if (!isExpandable(topic, nodeId)) {
            presenter.prepareFailView(CANNOT_EXPAND);
            return;
        }
        ConceptNode node = topic.getNode(nodeId);

        ExpansionResult expansion = requestExpansion(topic, node);
        if (expansion == null) {
            return;
        }

        addExpansion(node, expansion);
    }
```

Its private helpers are `currentTopic`, `isExpandable`, `requestExpansion`, `addExpansion`, `markVisitedIfUnvisited`, `save` and `outputOf`.

**C12 Strategy: TRUE.**
- The interface is `use_case.share.ContextBuilder`, with one method: `ConceptContext build(Topic topic, String nodeId)`.
- It has two implementations: `ChildTitlesContextBuilder` and `TitleOverviewContextBuilder`.
- `AppBuilder` chooses each one:
  - `RegenerateOverviewInteractor` gets `new ChildTitlesContextBuilder()` (`AppBuilder.java:229-230`).
  - `AskQuestionInteractor` gets `new TitleOverviewContextBuilder()` (`AppBuilder.java:303-304`).
- Expand doesn't use it; it uses `ExpansionContext` inside `data_access`.

**C13 Proxy: TRUE.**
- `app/BackgroundUseCases.wrap` uses `java.lang.reflect.Proxy.newProxyInstance` (`:52`).
- It runs on a **single thread**, `Executors.newSingleThreadExecutor`, named **`irminsul-use-cases`** (daemon) (`:26-29`).
- Only `void` methods are queued; any other method runs directly.
- **12 input boundaries are wrapped**, at `AppBuilder.java` lines 180, 193, 205, 217, 231, 243, 255, 267, 279, 291, 305 and 317.
- **Startup (UC-14) is not wrapped:** `startupController = new StartupController(interactor);` (`:168`).
- An example of the wrapping line, from `:205`:
  ```java
  expandNodeController = new ExpandNodeController(background.wrap(ExpandNodeInputBoundary.class, interactor));
  ```
- Errors no use case handles go to `noticeController.report("Something went wrong. Please try again.")` (`:134-135`).

**C14 Observer: TRUE.**
- `ViewModel<T>` uses `java.beans.PropertyChangeSupport` (`ViewModel.java:4, 16, 61, 70`).
- The views register 16 `addPropertyChangeListener` calls, and each one hands its work to the JavaFX thread with `Platform.runLater`.
- **No presenter, and no class in `interface_adapter`, imports JavaFX** (`grep -rl javafx src/main/java/interface_adapter` finds nothing).

**C15 "ViewManagerModel is gone": FALSE.**
- `src/main/java/interface_adapter/view_model/ViewManagerModel.java` still exists. Nothing in `src` references it.
- These docs still mention it:
  - `docs/use_case_classes.md:84, 108, 144, 168, 803, 875`
  - `docs/irminsul_use_cases_specification.md:60, 105, 450, 497, 509, 517`
  - `docs/project_structure.md:151`
- Open PR #61 may update the specs and diagrams.

**C16 PR #56: PARTLY.**
- **Title:** "OpenAiLlmGateway: real LLM requests, prompts, retries and output clean-up". By FWLightless, merged 2026-12-04, +2815 −37.
- **Summary of the description:** it adds
  - `OpenAiChatClient`, which uses the SDK with a 60 s timeout and 2 retries;
  - expand in JSON mode, with titles already in the topic dropped and one more request for more than 5 items;
  - regenerate with the title and child titles;
  - ask with the title, overview and up to 24,000 characters of history;
  - one more request for unusable answers, `MarkdownCleaner`, `LlmPrompts`, and the new `openai-java` dependency.
- **Reviews: 0. Comments: 0** (none general, none inline).
- **Tests added: 72 `@Test` methods** in `ExpansionJsonParserTest` (14), `LlmPromptsTest` (11), `MarkdownCleanerTest` (6), `OpenAiChatClientTest` (12, against a local fake server), `OpenAiLlmGatewayRequestTest` (21) and `OpenAiLlmGatewayTest` (+8).
- **The "15 real topics":**
  - The PR says "Tested by hand against DeepSeek on 15 topics".
  - `DeepSeekSmokeRun.java:45-49` lists exactly 15 default topics, from "Linear algebra" to "Music theory". It runs by hand with `DEEPSEEK_API_KEY` and isn't part of `mvn test`.
  - No results from those runs are recorded in the repo or the PR.

## D. Demo readiness

**How I checked:**
- I ran all use cases in a row through the real `AppBuilder` wiring: real SQLite (in a scratch home folder), presenters, view models and views. Only the LLM and the settings store were fakes. Results:

| UC | Result |
|---|---|
| UC-14 startup | OK |
| UC-1 create | OK: 3 nodes |
| UC-2 expand | OK: 4 nodes, node visited |
| UC-3 open | OK |
| UC-4 regenerate | OK |
| UC-5 rename | OK |
| UC-6 add child | OK: 5 nodes |
| UC-8 toggle mastery | OK: MASTERED |
| UC-9 open conversation | OK: 0 messages |
| UC-10 ask | OK: 2 messages |
| UC-7 delete | OK: asks to confirm first, then removes the subtree, leaving 2 nodes |
| UC-11 save settings | OK: `saveConfirmed=true` |
| UC-13 load | OK: reloaded the first topic after creating a second one |
| UC-12 autosave | OK: the reloaded topic had the saved changes |

- The main code has no TODO, FIXME, stub or `UnsupportedOperationException`, and no fake is wired into it.
- `AppBuilder.java:117-123` wires `JdbcTopicRepository`, `JdbcConversationRepository`, `FileStorageSession`, `LocalSettingsGateway` and `OpenAiLlmGateway`.
- The real LLM path wasn't run live here. It's covered by unit tests against a local fake server and by the hand runs from PR #56.

**Known issues a live demo could hit:**
1. **A save failure during Expand gives a misleading banner and a Retry that can't work** (C10). This is unlikely unless the disk or database fails.
2. **No API key:** nothing warns at startup. The first create or expand shows the red "No API key set" banner with Open Settings. For the demo, set the key first, or show this on purpose.
3. **Slow LLM:** a request can take up to 60 s × 3 tries (SDK retries), and up to 2 requests for a bad answer, plus one more for a too-long expansion. All use cases share **one** worker thread, so a rename or open made during a slow expansion waits for it to finish.
4. **More than 5 items:** the model can still return more than 5 prerequisites or children after the second request, and they're all added.
5. **Hovering a card** to show its full title resets if the graph redraws while the mouse stays still.
6. **Branch-protection wording:** if a slide says "PRs need approval", that's not true. The ruleset needs a PR and a passing `test` check, but 0 approvals.


---

## Review evidence

Collected 2026-12-06 with `gh api --paginate` for every PR (46: `pulls/{n}/reviews`, `pulls/{n}/comments`, `issues/{n}/comments`, `pulls/{n}/commits`). Nothing in the repo was changed. People: dtl915 = Harry, Rubynight-X = Claire, FWLightless = Aiden. A PR author's own comments are not counted as reviews of their PR.

### Corrections to the earlier sections

1. **Copilot never reviewed anything.** All 23 Copilot entries (on 22 PRs) are automatic notices, not reviews. Examples:
   - "Copilot was unable to review this pull request because the user who requested the review has insufficient remaining quota." (22 entries)
   - "Copilot wasn't able to review any files in this pull request." (#19)
   - There are no Copilot inline comments or suggestions on any PR.
   - So the earlier "24 PRs with at least one review" in A.1 should read **4**. "22 of them from Copilot" is misleading and should not be on a slide.
2. **"Only 4 PRs were reviewed by a teammate" is confirmed:** #9, #13, #14, #18. A fifth, #20, has a PENDING review by Harry that was never submitted: empty body, 0 inline comments, and not visible to anyone else.
3. Of 46 PRs, **0 have labels**, **0 formally close an issue** (no `Closes #…`), and **24 have an empty description**.

### Per-PR table

"Teammate comments" = reviews (not pending) + inline comments + thread comments written by a teammate other than the author. "Copilot entries" are the quota notices above, so they carry no feedback. "Author replies" = thread comments by the PR author. "Commits after feedback" = commits pushed after the first teammate comment.

| PR | Title | Author | Teammate comments | Copilot entries | Author replies | Commits after feedback | Status | Open for | Issue refs | Commits |
|---|---|---|---|---|---|---|---|---|---|---|
| [#1](https://github.com/dtl915/Irminsul/pull/1) | Add README.md Template | Harry | 0 | 1 | 0 | 0 | merged | 0.0 d | – | 1 |
| [#6](https://github.com/dtl915/Irminsul/pull/6) | Revise team members in README | Harry | 0 | 1 | 0 | 0 | merged | 0.0 d | – | 1 |
| [#7](https://github.com/dtl915/Irminsul/pull/7) | upload data structure design | Claire | 0 | 0 | 0 | 0 | merged | 0.0 d | – | 1 |
| [#8](https://github.com/dtl915/Irminsul/pull/8) | Update MVP specification | Harry | 0 | 1 | 0 | 0 | merged | 0.0 d | – | 3 |
| [#9](https://github.com/dtl915/Irminsul/pull/9) | update data structure design | Claire | 5 | 1 | 1 | 1 | merged | 13.3 d | – | 1 |
| [#10](https://github.com/dtl915/Irminsul/pull/10) | Project setup | Harry | 0 | 1 | 1 | 0 | merged | 0.2 d | – | 1 |
| [#11](https://github.com/dtl915/Irminsul/pull/11) | Revert 10 project setup | Harry | 0 | 1 | 0 | 0 | merged | 0.0 d | – | 3 |
| [#12](https://github.com/dtl915/Irminsul/pull/12) | Project setup | Harry | 0 | 1 | 0 | 0 | merged | 0.0 d | – | 2 |
| [#13](https://github.com/dtl915/Irminsul/pull/13) | update mvp spec with JavaFX module for the GUI framework | Harry | 2 | 2 | 0 | 1 | merged | 4.9 d | – | 3 |
| [#14](https://github.com/dtl915/Irminsul/pull/14) | Add use cases specification document | Aiden | 3 | 1 | 0 | 3 | merged | 5.1 d | – | 4 |
| [#17](https://github.com/dtl915/Irminsul/pull/17) | new constructor for Topic Entity | Claire | 0 | 0 | 0 | 0 | merged | 0.0 d | – | 1 |
| [#18](https://github.com/dtl915/Irminsul/pull/18) | add database_design doc and add JDBC to pom | Claire | 1 | 0 | 0 | 2 | merged | 2.5 d | – | 3 |
| [#19](https://github.com/dtl915/Irminsul/pull/19) | add sequence diagrams | Harry | 0 | 1 | 0 | 0 | merged | 3.2 d | – | 34 |
| [#20](https://github.com/dtl915/Irminsul/pull/20) | docs: add GUI interaction flow specification and storyboard  | Aiden | 0 | 0 | 0 | 0 | merged | 11.6 d | – | 2 |
| [#21](https://github.com/dtl915/Irminsul/pull/21) | Implement five entities and methods, update data structure d | Harry | 0 | 1 | 0 | 0 | merged | 1.0 d | – | 1 |
| [#22](https://github.com/dtl915/Irminsul/pull/22) | feat: add CI workflow for Java with Maven | Harry | 0 | 1 | 0 | 0 | merged | 0.0 d | – | 1 |
| [#23](https://github.com/dtl915/Irminsul/pull/23) | fix: name of worflows directory | Harry | 0 | 1 | 0 | 0 | merged | 0.0 d | – | 1 |
| [#25](https://github.com/dtl915/Irminsul/pull/25) | UC 11: Local settings | Harry | 0 | 1 | 0 | 0 | merged | 0.0 d | – | 12 |
| [#26](https://github.com/dtl915/Irminsul/pull/26) | File storage | Harry | 0 | 1 | 0 | 0 | merged | 0.0 d | – | 2 |
| [#27](https://github.com/dtl915/Irminsul/pull/27) | Startup uc14 | Harry | 0 | 1 | 0 | 0 | merged | 0.0 d | – | 9 |
| [#28](https://github.com/dtl915/Irminsul/pull/28) | Open conversation uc9 | Harry | 0 | 1 | 0 | 0 | merged | 0.0 d | – | 8 |
| [#29](https://github.com/dtl915/Irminsul/pull/29) | feat(uc-3): implement Open Node use case and unit tests | Aiden | 0 | 0 | 0 | 0 | merged | 1.6 d | – | 30 |
| [#30](https://github.com/dtl915/Irminsul/pull/30) | feat(uc-4): implement Regenerate Overview use case and unit  | Aiden | 0 | 0 | 0 | 0 | merged | 4.0 d | – | 22 |
| [#31](https://github.com/dtl915/Irminsul/pull/31) | add rootNodeId getter, implement InMemoryTopicRepo from issu | Claire | 0 | 0 | 0 | 0 | merged | 0.1 d | refs #24 | 1 |
| [#33](https://github.com/dtl915/Irminsul/pull/33) | In memory conversation repo | Claire | 0 | 0 | 0 | 0 | merged | 0.0 d | – | 3 |
| [#34](https://github.com/dtl915/Irminsul/pull/34) | Load topic uc13 | Harry | 0 | 1 | 0 | 0 | merged | 0.1 d | – | 8 |
| [#35](https://github.com/dtl915/Irminsul/pull/35) | fix: OpenNodeInteractor still opens the node when saving the | Aiden | 0 | 0 | 0 | 0 | merged | 0.7 d | – | 1 |
| [#36](https://github.com/dtl915/Irminsul/pull/36) | fix(uc-3): still open the node when saving the visit fails | Aiden | 0 | 0 | 0 | 0 | merged | 0.1 d | – | 1 |
| [#37](https://github.com/dtl915/Irminsul/pull/37) | Fake topic repo test, wrapping up issue #24 | Claire | 0 | 0 | 0 | 0 | merged | 0.0 d | refs #24 | 6 |
| [#38](https://github.com/dtl915/Irminsul/pull/38) | Fake conversation repo test, wrapping up issue #32 | Claire | 0 | 0 | 0 | 0 | merged | 0.7 d | refs #32 | 2 |
| [#40](https://github.com/dtl915/Irminsul/pull/40) | UC 5 for Issue #39 | Claire | 0 | 0 | 0 | 0 | merged | 0.1 d | refs #39 | 23 |
| [#42](https://github.com/dtl915/Irminsul/pull/42) | UC 6 for Issue #41 | Claire | 0 | 0 | 0 | 0 | merged | 0.4 d | refs #41 | 23 |
| [#45](https://github.com/dtl915/Irminsul/pull/45) | Toggle mastery uc8 | Harry | 0 | 1 | 0 | 0 | merged | 0.5 d | – | 7 |
| [#46](https://github.com/dtl915/Irminsul/pull/46) | Uc 7 | Claire | 0 | 0 | 0 | 0 | merged | 1.4 d | – | 33 |
| [#47](https://github.com/dtl915/Irminsul/pull/47) | UC-10: Ask a follow-up question | Aiden | 0 | 0 | 0 | 0 | merged | 1.0 d | – | 15 |
| [#48](https://github.com/dtl915/Irminsul/pull/48) | UC-4 follow-ups: C15 context, UC-12 3a save failure, no open | Aiden | 0 | 0 | 0 | 0 | merged | 0.6 d | – | 1 |
| [#49](https://github.com/dtl915/Irminsul/pull/49) | UC-1: Create a topic from a root concept | Aiden | 0 | 0 | 0 | 0 | merged | 1.0 d | – | 18 |
| [#50](https://github.com/dtl915/Irminsul/pull/50) | UC-2: Expand a concept node (one level) | Aiden | 0 | 0 | 0 | 0 | closed | 0.0 d | refs #49 | 4 |
| [#51](https://github.com/dtl915/Irminsul/pull/51) | UC-2: Expand a concept node (one level) | Aiden | 0 | 0 | 0 | 0 | merged | 0.1 d | refs #49 | 3 |
| [#52](https://github.com/dtl915/Irminsul/pull/52) | Database layer | Claire | 0 | 0 | 0 | 0 | merged | 0.7 d | – | 9 |
| [#56](https://github.com/dtl915/Irminsul/pull/56) | OpenAiLlmGateway: real LLM requests, prompts, retries and ou | Aiden | 0 | 0 | 0 | 0 | merged | 0.5 d | – | 34 |
| [#57](https://github.com/dtl915/Irminsul/pull/57) | Dao and JDBC repository | Claire | 0 | 0 | 0 | 0 | closed | 0.2 d | – | 45 |
| [#58](https://github.com/dtl915/Irminsul/pull/58) | Dao and JDBC repository | Harry | 0 | 1 | 0 | 0 | merged | 0.0 d | – | 46 |
| [#59](https://github.com/dtl915/Irminsul/pull/59) | GUI Implementation | Harry | 0 | 1 | 0 | 0 | merged | 0.3 d | – | 33 |
| [#60](https://github.com/dtl915/Irminsul/pull/60) | Java Doc | Harry | 0 | 1 | 0 | 0 | merged | 0.0 d | – | 2 |
| [#61](https://github.com/dtl915/Irminsul/pull/61) | docs: bring the user stories, specs and diagrams up to date  | Aiden | 0 | 0 | 0 | 0 | open | open | – | 5 |

### Totals

| Measure | Result |
|---|---|
| PRs with at least one teammate comment of any kind | **4 of 46**: #9, #13, #14, #18 (all docs/design PRs, 2026-11-03 to 2026-11-19) |
| PRs where feedback led to a follow-up commit | **4 of 4** (1, 1, 3 and 2 commits) |
| PRs with a Copilot comment that has real content | 0 |
| Formal reviews | 34 entries: 23 Copilot notices, 10 by Harry, 1 by Claire |
| Inline comments | 1 (Claire, on #13) |
| Thread comments | 2 (Claire replying on #9; Harry noting on #10 that it was merged into the wrong branch) |
| Teammate comments **given** | Harry 9, Claire 2, Aiden 0 |
| Teammate comments **received** | Claire 6 (#9, #18), Harry 2 (#13), Aiden 3 (#14) |

Counts are items (each submitted review, inline comment or thread comment), so they include approvals and an empty "Please see comment on file" review. Harry's 9: five on #9 (three comments, one changes-requested, one approval), three on #14 (two changes-requested, one approval), one on #18.

**Important limit:** the 42 PRs from #19 on (all the code and tests, including every use case) have **no review activity on GitHub**. Review of that work, if it happened, was outside GitHub. Only commit messages hint at it:
- #51 `a921a2f` "refactor(uc-2): address Harry's review"
- #20 `6cd7556` "docs: revise GUI interaction flow and storyboard per Harry's design decisions"

Two of the reviews (on #9 and #14) contain sections headed "Reviews from Claude" / "Claude:". Harry pasted AI-written review points into the review. If a slide shows those quotes, say so.

### The 5 best candidates for a "representative PR" slide

None of the PRs with real review discussion has tests or CI: they are design-document PRs from before CI was added (2026-11-24); their only check was GitGuardian. The PRs with code, tests and passing CI have no review on GitHub. So no PR satisfies every criterion; the ranking below weighs discussion and follow-up most.

**1. [#14](https://github.com/dtl915/Irminsul/pull/14): Add use cases specification document (Aiden; reviewed by Harry; merged 2026-11-17, 5 days open)**
- Two rounds of changes requested, then approval; clear description ("Add the 14 MVP use cases… Clean Architecture mapping, and team allocation"); +516 lines.
- Harry, round 1 (2026-11-12): "UC1 & UC2, when expanding nodes, 3-5 child nodes and 3-5 parent nodes will be created"; "The way to store data isn't decided yet, wait for Claire's design".
- Harry, round 2 (2026-11-16): "UC 3: … It should not reach UC 3 when a node has not being expanded yet - alternative courses should be removed, this is a bug."
- Addressed by: `5a2760e` "Update use cases based on review feedback" (2026-11-16), then `d5f44a8` and `bf6eb22`. Harry approved on 2026-11-17.
- Partly applied: "call student as client" became "Student" (it was "Student User"), not "Client".

**2. [#9](https://github.com/dtl915/Irminsul/pull/9): update data structure design (Claire; reviewed by Harry; merged 2026-11-17, 13 days open)**
- The only PR with a real two-way discussion, including a reasoned refusal. Five reviews from Harry, then Claire's reply, then approval. No PR description.
- Harry: "For Edge class: add Edge.equals() method… add attribute: isDirected and its getter"; "Line 40: it is the convention to name the method as setName".
- Claire: "all revisions made except for 7, 8, 12. 7 and 8 do not belong in entity / data structure design document and are engineering decisions. 12 is not necessary."
- Addressed by: `3da6299` "revise data structure doc: allow multiple parents for the root". Several suggestions were adopted, for example `Message.Role` is now an enum in the code, but I did not trace each one to this commit.
- Caveat: much of the long review text is labelled "Reviews from Claude".

**3. [#13](https://github.com/dtl915/Irminsul/pull/13): update mvp spec with JavaFX module for the GUI framework (Harry; reviewed by Claire; merged 2026-11-17, 5 days open)**
- Claire's only inline comment in the repo. She names a design problem and lays out options, and the final rule appears in the code. No PR description.
- Claire: "This statement is vague." … "What if deleting a node (e.x. the root's prerequisite) causes the root node to be deleted?" … "case 2: delete intended node and any remaining node that is not connected to the root. Consequence is that huge portion of graph can be wiped out."
- Addressed by: `03b2ecc` "refine deletion rule in MVP spec: clarify node removal process and edge handling" (2026-11-12). It rewrites the rule: remove the node and its edges, then delete every node no longer connected to the root. The spec labels it "from PR review". This is the rule `DeleteNodeInteractor` implements, with the confirmation dialog listing what will be removed.

**4. [#18](https://github.com/dtl915/Irminsul/pull/18): add database_design doc and add JDBC to pom (Claire; reviewed by Harry; merged 2026-11-19, 2 days open)**
- A single long, structured review, and its effect is visible in today's code. No PR description.
- Harry: "Main change: one database for all topics. Since multiple topics are a planned extension, I'd like the schema to hold all topics in one database from the start."; "Turn the prose constraints into CHECKs, otherwise the database enforces none of them."
- Addressed by: `098b02c` "Update database design doc" and `8f7dbe2` "modified data structured according to newest comment" (the +107/−77 rewrite).
- Evidence it stuck: `src/main/resources/db/schema.sql` has `topic_id` with `ON DELETE CASCADE`, composite foreign keys on `edges`, `CHECK (from_node_id != to_node_id)` and the role/state CHECKs.

**5. [#51](https://github.com/dtl915/Irminsul/pull/51): UC-2: Expand a concept node (one level) (Aiden; merged 2026-12-03)**
- The best example of a PR with a clear description, tests and CI, but **review on GitHub: none** (0 reviews, 0 comments).
- Description has Summary, Extensions, Decisions, "Not in this PR" and Tests ("23 new tests… `mvn test` runs 416 tests"). CI check `test` = SUCCESS.
- Review evidence is only the commit `a921a2f` "refactor(uc-2): address Harry's review" (3 files, −74 lines in the interactor/presenter/DTO). Use it only if the slide says the review happened outside GitHub.
- It supersedes #50, which was closed after one day because it was stacked on #49.

Quotes are copied from the PR text, shortened with "…".
