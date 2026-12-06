package view;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import interface_adapter.add_child_node.AddChildNodeController;
import interface_adapter.delete_node.DeleteNodeController;
import interface_adapter.expand_node.ExpandNodeController;
import interface_adapter.regenerate_overview.RegenerateOverviewController;
import interface_adapter.rename_node.RenameNodeController;
import interface_adapter.toggle_mastery.ToggleMasteryController;
import interface_adapter.view_model.graph.TopicViewModel;
import interface_adapter.view_model.graph.TopicViewState;
import javafx.application.Platform;
import use_case.delete_node.DeleteConfirmationData;
import use_case.share.NodeDto;
import use_case.share.TopicDto;
import view.components.ConfirmDialog;
import view.components.Icons;
import view.components.TextInputDialog;

/**
 * The actions on one concept that both the graph (its right-click menu) and
 * the node detail screen (its buttons and ⋯ menu) offer: expand, regenerate,
 * rename, add a child, delete, toggle mastery and ask a question. It shows
 * the dialogs these need (storyboard frames 09, 10 and 17) and calls the
 * controllers with what the user typed; it never checks the input itself.
 *
 * <p>It also remembers which expansion and which regenerations are running,
 * so both screens can show them, and tells its listeners when that changes.
 * A request ends once the use cases queued until then have finished, however
 * they ended (see {@code BackgroundUseCases.afterQueued}).
 *
 * <p>The delete confirmation follows the graph's view model: when a new
 * deletion awaits confirmation, the dialog lists the concepts it would
 * remove. Cancel just closes the dialog.
 */
public class ConceptActions {

    /** Told when an action starts and when a running request ends. */
    public interface Listener {
        /** The user started an action, so earlier errors are out of date. */
        default void actionStarted() {
        }

        /** An expansion or a regeneration started or ended. */
        default void busyChanged() {
        }
    }

    /** Runs UC-2, expanding a node. */
    private final ExpandNodeController expandController;
    /** Runs UC-4, regenerating an overview. */
    private final RegenerateOverviewController regenerateController;
    /** Runs UC-5, renaming a node. */
    private final RenameNodeController renameController;
    /** Runs UC-6, adding a child. */
    private final AddChildNodeController addChildController;
    /** Runs UC-7, deleting a node. */
    private final DeleteNodeController deleteController;
    /** Runs UC-8, toggling mastery. */
    private final ToggleMasteryController toggleController;
    /** Runs a task after the use cases already queued have finished. */
    private final Consumer<Runnable> afterUseCases;
    /** Told when the node being expanded or regenerated changes. */
    private final List<Listener> listeners = new ArrayList<>();
    /** The ids of the nodes whose overview is being regenerated. */
    private final Set<String> regenerating = new HashSet<>();
    /** Where dialogs are shown, set once the main window exists. */
    private DialogHost host;
    /** The id of the node being expanded, or null if none is. */
    private String expandingNodeId;
    /** The deletion whose dialog was last shown, so it is shown once. */
    private List<DeleteConfirmationData> shownDeletion;

    /**
     * Creates the actions and starts following the graph's pending deletions.
     *
     * @param topicVm              the graph's view model
     * @param expandController     starts UC-2
     * @param regenerateController starts UC-4
     * @param renameController     starts UC-5
     * @param addChildController   starts UC-6
     * @param deleteController     starts UC-7
     * @param toggleController     starts UC-8
     * @param afterUseCases        runs a task once the use cases queued so far
     *                             have finished, on any thread
     */
    public ConceptActions(TopicViewModel topicVm, ExpandNodeController expandController,
            RegenerateOverviewController regenerateController, RenameNodeController renameController,
            AddChildNodeController addChildController, DeleteNodeController deleteController,
            ToggleMasteryController toggleController, Consumer<Runnable> afterUseCases) {
        this.expandController = expandController;
        this.regenerateController = regenerateController;
        this.renameController = renameController;
        this.addChildController = addChildController;
        this.deleteController = deleteController;
        this.toggleController = toggleController;
        this.afterUseCases = afterUseCases;
        topicVm.addPropertyChangeListener(event -> Platform.runLater(
                () -> onTopicChanged((TopicViewState) event.getNewValue())));
    }

    /**
     * Sets the window that shows the dialogs and conversations.
     *
     * @param host the main window
     */
    public void setHost(DialogHost host) {
        this.host = host;
    }

    /**
     * Registers a listener.
     *
     * @param listener the listener
     */
    public void addListener(Listener listener) {
        listeners.add(listener);
    }

    /**
     * Expands a concept, unless an expansion is already running.
     *
     * @param nodeId the concept's id
     * @return true if the expansion started
     */
    public boolean expand(String nodeId) {
        if (expandingNodeId != null) {
            return false;
        }
        expandingNodeId = nodeId;
        started();
        expandController.execute(nodeId);
        whenDone(() -> expandingNodeId = null);
        return true;
    }

    /**
     * Returns the concept being expanded.
     *
     * @return its id, or null if no expansion is running
     */
    public String expandingNodeId() {
        return expandingNodeId;
    }

    /**
     * Regenerates a concept's overview, unless that is already running.
     *
     * @param nodeId the concept's id
     */
    public void regenerate(String nodeId) {
        if (!regenerating.add(nodeId)) {
            return;
        }
        started();
        regenerateController.execute(nodeId);
        whenDone(() -> regenerating.remove(nodeId));
    }

    /**
     * Tells whether a concept's overview is being regenerated.
     *
     * @param nodeId the concept's id
     * @return true while the request runs
     */
    public boolean isRegenerating(String nodeId) {
        return regenerating.contains(nodeId);
    }

    /**
     * Marks a concept as mastered, or takes the mark away.
     *
     * @param nodeId the concept's id
     */
    public void toggleMastery(String nodeId) {
        started();
        toggleController.execute(nodeId);
    }

    /**
     * Asks for a new name for a concept (frame 09), then renames it.
     *
     * @param node the concept
     */
    public void rename(NodeDto node) {
        TextInputDialog dialog = new TextInputDialog(Icons.Shape.PENCIL, "Rename concept", "New name",
                node.title(), "Save");
        dialog.setText(node.title());
        dialog.setOnCancel(host::closeDialog);
        dialog.setOnConfirm(title -> {
            host.closeDialog();
            started();
            renameController.execute(node.nodeId(), title);
        });
        host.showDialog(dialog);
        dialog.focusInput();
    }

    /**
     * Asks for a child concept's title (frame 10), then adds it.
     *
     * @param parent the concept to add a child to
     */
    public void addChild(NodeDto parent) {
        TextInputDialog dialog = new TextInputDialog(Icons.Shape.CHILD, "Add child concept",
                "Child concept of “" + parent.title() + "”", "e.g. Recurrent Networks", "Add");
        dialog.setOnCancel(host::closeDialog);
        dialog.setOnConfirm(title -> {
            host.closeDialog();
            started();
            addChildController.execute(parent.nodeId(), title);
        });
        host.showDialog(dialog);
        dialog.focusInput();
    }

    /**
     * Asks to delete a concept. The use case answers with what the deletion
     * would remove, and the confirmation dialog then shows it.
     *
     * @param nodeId the concept's id
     */
    public void delete(String nodeId) {
        started();
        deleteController.execute(nodeId, false);
    }

    /**
     * Opens a concept's conversation.
     *
     * @param nodeId the concept's id
     */
    public void openConversation(String nodeId) {
        host.openConversation(nodeId);
    }

    /**
     * Opens a concept's conversation and asks a question there.
     *
     * @param nodeId   the concept's id
     * @param question the question, as typed
     */
    public void askQuestion(String nodeId, String question) {
        host.askQuestion(nodeId, question);
    }

    /**
     * Shows the delete confirmation (frame 17) for a deletion not shown yet.
     *
     * @param state the graph's new state
     */
    private void onTopicChanged(TopicViewState state) {
        if (!state.hasPendingDelete() || state.pendingDelete() == shownDeletion || host == null) {
            return;
        }
        shownDeletion = state.pendingDelete();
        String targetId = state.pendingDeleteTargetId();
        TopicDto topic = state.topic();
        String title = titleOf(topic, targetId);
        List<String> others = state.pendingDelete().stream()
                .filter(data -> !data.nodeId().equals(targetId))
                .map(DeleteConfirmationData::title)
                .toList();

        String message = "This removes “" + title + "” and its “builds on” links.";
        if (!others.isEmpty()) {
            String root = topic == null ? "the root concept" : "“" + titleOf(topic, topic.rootNodeId()) + "”";
            String count = others.size() == 1 ? "This concept" : "These " + others.size() + " concepts";
            String verb = others.size() == 1 ? "it and its conversation" : "they and their conversations";
            message += " " + count + " would no longer connect to " + root + ", so " + verb
                    + " will be deleted too:";
        }
        String confirmLabel = others.isEmpty() ? "Delete" : "Delete Nodes (" + (others.size() + 1) + ")";
        ConfirmDialog dialog = new ConfirmDialog("Delete “" + title + "”?", message, others, confirmLabel,
                "Cancel", true);
        dialog.setFootnote("This can't be undone.");
        dialog.setOnCancel(host::closeDialog);
        dialog.setOnConfirm(() -> {
            host.closeDialog();
            deleteController.execute(targetId, true);
        });
        host.showDialog(dialog);
    }

    /**
     * Finds a concept's title for a message such as a delete warning.
     *
     * @param topic  the topic shown, possibly null
     * @param nodeId the concept's id
     * @return the title, or "this concept" if the topic or concept isn't found
     */
    private static String titleOf(TopicDto topic, String nodeId) {
        if (topic == null) {
            return "this concept";
        }
        return topic.nodes().stream()
                .filter(node -> node.nodeId().equals(nodeId))
                .map(NodeDto::title)
                .findFirst()
                .orElse("this concept");
    }

    /** Tells every listener an action has started, then that the busy state changed. */
    private void started() {
        for (Listener listener : List.copyOf(listeners)) {
            listener.actionStarted();
        }
        busyChanged();
    }

    /**
     * Runs a step on the JavaFX thread once the use cases queued so far have
     * finished, then tells the listeners.
     *
     * @param step what to do, such as forgetting the running request
     */
    private void whenDone(Runnable step) {
        afterUseCases.accept(() -> Platform.runLater(() -> {
            step.run();
            busyChanged();
        }));
    }

    /** Tells every listener the busy state changed. */
    private void busyChanged() {
        for (Listener listener : List.copyOf(listeners)) {
            listener.busyChanged();
        }
    }
}
