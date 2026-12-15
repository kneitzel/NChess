package de.neitzel.nchess;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

import de.neitzel.chess.study.VariationTree;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Tooltip;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Displays and edits the independent study tree and its selected annotations. */
final class StudyPane extends VBox {

    /** Independent study state and cursor. */
    private final StudyViewModel study;
    /** Live game used only when the user explicitly copies its line. */
    private final GameViewModel live;
    /** Archive IO and recovery for this study pane. */
    private final ArchiveActions archive;
    /** Feedback from opening, saving or recovering a study document. */
    private final Label archiveStatus = new Label();
    /** Tree of visible moves from the study document. */
    private final TreeView<NotationRow> tree = new TreeView<>();
    /** Accessible readout of the selected path. */
    private final Label line = new Label();
    /** Visible comments and sorted sections for the selected node. */
    private final Label notes = new Label();
    /** Identity index used to synchronize board and tree selection. */
    private final Map<Long, TreeItem<NotationRow>> items = new HashMap<>();
    /** Last tree revision rendered. */
    private long revision = -1;
    /** Guards against selection echoes while rebuilding or navigating the tree. */
    private boolean updating;

    /**
     * Creates controls for analysis navigation and node edits.
     *
     * @param study independent variation editor and cursor
     * @param live live game used as a source to copy
     * @param data application data directory
     * @param recoveryEnabled whether to write recovery files in this session
     */
    StudyPane(StudyViewModel study, GameViewModel live, Path data, boolean recoveryEnabled) {
        this.study = study;
        this.live = live;
        study.displayPieces(live.settings().notation());
        archive = new ArchiveActions(study, data, () -> getScene().getWindow(), archiveStatus::setText, recoveryEnabled);
        archiveStatus.setWrapText(true);
        archiveStatus.visibleProperty().bind(archiveStatus.textProperty().isNotEmpty());
        archiveStatus.managedProperty().bind(archiveStatus.visibleProperty());
        getStyleClass().add("study-pane");
        setPadding(new Insets(10));
        setSpacing(8);
        tree.setAccessibleText("Variantenbaum");
        tree.setCellFactory(view -> new NotationCell());
        tree.getSelectionModel().selectedItemProperty().addListener((observable, old, selected) -> {
            if (!updating && selected != null) {
                study.select(selected.getValue().id());
            }
        });
        VBox.setVgrow(tree, Priority.ALWAYS);
        line.setWrapText(true);
        notes.setWrapText(true);
        line.getStyleClass().add("study-line");
        notes.getStyleClass().add("study-comments");
        var text = new VBox(7, line, notes);
        text.setPadding(new Insets(4));
        var details = new ScrollPane(text);
        details.setFitToWidth(true);
        details.setPrefViewportHeight(115);
        details.getStyleClass().add("study-details");
        getChildren().addAll(navigation(), tree, details, archiveStatus);
        study.selectionProperty().addListener((observable, previous, selection) -> show(selection));
        show(study.selectionProperty().get());
    }

    /**
     * Exposes interchange operations to the workspace toolbar.
     *
     * @return study archive and file actions
     */
    ArchiveActions files() {
        return archive;
    }

    /** Refreshes localized tree labels without changing the document. */
    void refreshNotation() {
        study.displayPieces(live.settings().notation());
        revision = -1;
        show(study.selectionProperty().get());
    }

    /** Stops archive IO after capturing any pending recovery state. */
    void close() {
        archive.close();
    }

    /**
     * Builds cursor navigation and edits, sharing the board's current node.
     *
     * @return command bar
     */
    private HBox navigation() {
        var root = button("⏮", "Ausgangsstellung", () -> study.select(VariationTree.ROOT));
        var previous = button("←", "Vorheriger Halbzug", study::previous);
        var next = button("→", "Nächster Halbzug der Linie", study::next);
        var end = button("⏭", "Ende der gewählten Linie", study::end);
        var edit = new MenuButton("Bearbeiten", null,
                menu("Kommentar und NAGs", this::annotate),
                menu("Als Hauptfortsetzung", study::promote),
                menu("Variante löschen", study::remove),
                menu("Rückgängig", study::undo),
                menu("Wiederholen", study::redo),
                menu("Laufende Partie kopieren", this::copyLiveGame));
        edit.getItems().add(new SeparatorMenuItem());
        edit.getItems().addAll(archive.menuItems());
        edit.setOnShowing(event -> {
            boolean rootSelected = study.selectionProperty().get().node().parent().isEmpty();
            edit.getItems().get(1).setDisable(rootSelected);
            edit.getItems().get(2).setDisable(rootSelected);
        });
        return new HBox(4, root, previous, next, end, edit);
    }

    /** Opens the current node's annotations and applies a confirmed edit. */
    private void annotate() {
        var dialog = new AnnotationDialog(getScene().getWindow(), study.selectionProperty().get().node());
        dialog.showAndWait().ifPresent(study::annotate);
    }

    /** Replaces the study with a copy only after the user confirms the action. */
    private void copyLiveGame() {
        var confirm = new Alert(Alert.AlertType.CONFIRMATION, "Die laufende Partie ersetzt die aktuelle Analyse.",
                ButtonType.YES, ButtonType.NO);
        confirm.initOwner(getScene().getWindow());
        confirm.showAndWait().filter(ButtonType.YES::equals).ifPresent(button -> {
            archive.saveRecovery();
            study.open(live.copyGame());
        });
    }

    /**
     * Synchronizes tree, notation and comment readouts after cursor changes or edits.
     *
     * @param selection active cursor snapshot
     */
    private void show(StudyViewModel.Selection selection) {
        updating = true;
        try {
            if (revision != selection.revision()) {
                rebuildTree();
                revision = selection.revision();
            }
            var item = items.get(selection.node().id());
            for (var parent = item.getParent(); parent != null; parent = parent.getParent()) {
                parent.setExpanded(true);
            }
            tree.getSelectionModel().select(item);
            tree.scrollTo(tree.getRow(item));
            line.setText(String.join("  ", study.line(selection)));
            var annotations = selection.node().annotations();
            String before = String.join("\n\n", annotations.beforeMove());
            String after = String.join("\n\n", annotations.afterMove());
            notes.setText(before.isEmpty() ? after : "Vor dem Zug\n" + before
                    + (after.isEmpty() ? "" : "\n\nNach dem Zug\n" + after));
        } finally {
            updating = false;
        }
    }

    /** Rebuilds the view index in traversal order without recursive Java calls. */
    private void rebuildTree() {
        var expanded = items.values().stream().filter(TreeItem::isExpanded)
                .map(item -> item.getValue().id()).collect(Collectors.toUnmodifiableSet());
        items.clear();
        var root = item(VariationTree.ROOT);
        root.setExpanded(true);
        items.put(VariationTree.ROOT, root);
        var pending = new ArrayDeque<TreeItem<NotationRow>>();
        pending.add(root);
        while (!pending.isEmpty()) {
            var parent = pending.remove();
            for (Long id : study.node(parent.getValue().id()).children()) {
                var child = item(id);
                child.setExpanded(expanded.contains(id));
                items.put(id, child);
                parent.getChildren().add(child);
                pending.add(child);
            }
        }
        tree.setRoot(root);
    }

    /**
     * Captures a node row without retaining a reference to the mutable study editor.
     *
     * @param id stable study node identity
     * @return row with its current notation
     */
    private TreeItem<NotationRow> item(long id) {
        return new TreeItem<>(new NotationRow(id, study.notation(study.node(id))));
    }

    /**
     * Creates a compact navigation button with a meaningful accessible label.
     *
     * @param text visible navigation symbol
     * @param name accessible navigation name
     * @param action navigation action
     * @return configured button
     */
    private static Button button(String text, String name, Runnable action) {
        var button = new Button(text);
        button.setTooltip(new Tooltip(name));
        button.setAccessibleText(name);
        button.setOnAction(event -> action.run());
        return button;
    }

    /**
     * Creates a document edit action.
     *
     * @param name visible menu label
     * @param action edit action
     * @return configured menu item
     */
    private static MenuItem menu(String name, Runnable action) {
        var item = new MenuItem(name);
        item.setOnAction(event -> action.run());
        return item;
    }

    /**
     * One immutable row in the rendered tree.
     *
     * @param id stable node identity
     * @param text complete notation label
     */
    private record NotationRow(long id, String text) {
    }

    /** Renders each move using the notation captured with its row. */
    private static final class NotationCell extends TreeCell<NotationRow> {

        /** Creates a virtualized row cell. */
        NotationCell() {
        }

        /**
         * Updates the virtualized row to display a given variation node.
         *
         * @param node assigned node
         * @param empty whether this row has no node
         */
        @Override
        protected void updateItem(NotationRow node, boolean empty) {
            super.updateItem(node, empty);
            setText(empty || node == null ? null : node.text());
        }
    }
}
