package de.neitzel.nchess;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.Accessors;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import de.neitzel.chess.Move;
import de.neitzel.chess.Position;
import de.neitzel.chess.Side;
import de.neitzel.chess.notation.San;
import de.neitzel.chess.study.GameDocument;
import de.neitzel.chess.study.NodeAnnotations;
import de.neitzel.chess.study.VariationEditor;
import de.neitzel.chess.study.VariationTree;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

/** Owns an editable variation document and a cursor identified by its stable node ID. */
@Accessors(fluent = true)
final class StudyViewModel {

    /** Editor responsible for legal variation operations and rollback history. */
    private VariationEditor editor;
    /** Local read snapshot, replaced only on edits or document switches. */
    private VariationTree activeDocument;
    /** Document and cursor state last published to the view. */
    private final ReadOnlyObjectWrapper<Selection> current = new ReadOnlyObjectWrapper<>();
    /** Active node in the independent analysis document. */
    private long cursor;
    /** Increments when tree contents may have changed. */
    private long revision;
    /**
     * Reports whether this workspace already has a document selected.
     *
     * @return true after first analysis entry or document replacement
     */
    @Getter(AccessLevel.PACKAGE)
    private boolean opened;
    /**
     * Indicates whether automatic recovery should record the document.
     *
     * @return whether the document has been edited after it opened
     */
    @Getter(AccessLevel.PACKAGE)
    private boolean edited;
    /**
     * Identifies the current study across background requests.
     *
     * @return persistent study identity
     */
    @Getter(AccessLevel.PACKAGE)
    private UUID identity = UUID.randomUUID();
    /** Recorded real game independent of reordering analysis variations. */
    private Optional<GameDocument.PlayedGame> playedGame = Optional.empty();
    /** Engine evidence retained by node identity across navigation. */
    private final Map<Long, GameDocument.AnalysisNote> evidence = new HashMap<>();

    /** Initializes a fresh independent workspace at the standard starting position. */
    StudyViewModel() {
        replace(new VariationTree(Position.initial()), false);
    }

    /**
     * Exposes observable cursor and tree revisions.
     *
     * @return selection visible to the board and variation browser
     */
    ReadOnlyObjectProperty<Selection> selectionProperty() {
        return current.getReadOnlyProperty();
    }

    /**
     * Returns an independent document snapshot for saving and analysis.
     *
     * @return full variation document including annotations
     */
    VariationTree snapshot() {
        return activeDocument.copy();
    }

    /**
     * Resolves one node in the displayed document.
     *
     * @param id stable node identity
     * @return active immutable node snapshot
     */
    VariationTree.Node node(long id) {
        return activeDocument.node(id);
    }

    /**
     * Checks whether a previously linked node still belongs to the study.
     *
     * @param id stable node identity
     * @return whether the node survived subsequent edits
     */
    boolean contains(long id) {
        try {
            node(id);
            return true;
        } catch (NoSuchElementException removed) {
            return false;
        }
    }

    /**
     * Installs an independent copy of a document, starting at its root.
     *
     * @param tree document to open
     */
    void open(VariationTree tree) {
        open(new GameDocument(UUID.randomUUID(), tree, VariationTree.ROOT, Optional.empty(), Map.of()));
    }

    /**
     * Opens a saved document and restores its exact cursor and metadata.
     *
     * @param document independent native document
     */
    void open(GameDocument document) {
        identity = document.id();
        playedGame = document.played();
        evidence.clear();
        evidence.putAll(document.analysis());
        editor = new VariationEditor(document.tree());
        opened = true;
        edited = false;
        updateTree(document.cursor());
    }

    /**
     * Inserts a reviewed legal variation as one undoable edit.
     *
     * @param moves chronological analysis moves beginning at the cursor
     */
    void insertVariation(List<Move> moves) {
        if (moves.isEmpty()) {
            return;
        }
        var branch = new VariationTree(node(cursor).position());
        long parent = VariationTree.ROOT;
        for (Move move : moves) {
            parent = branch.append(parent, move).id();
        }
        long first = branch.node(VariationTree.ROOT).children().getFirst();
        long inserted = editor.insertSubtree(cursor, branch, first);
        edited = true;
        updateTree(inserted);
    }

    /**
     * Stores separate analysis evidence without editing node annotations.
     *
     * @param id selected node ID
     * @param note engine identity, method and human-readable evidence
     */
    void recordAnalysis(long id, GameDocument.AnalysisNote note) {
        node(id);
        evidence.put(id, note);
        edited = true;
        updateTree(cursor);
    }

    /**
     * Returns the saved evidence for a node when available.
     *
     * @param id node ID
     * @return persisted evidence
     */
    Optional<GameDocument.AnalysisNote> evidence(long id) {
        return Optional.ofNullable(evidence.get(id));
    }

    /**
     * Captures the tree, cursor and associated game state for persistence.
     *
     * @return independently owned portable document
     */
    GameDocument document() {
        var retained = new HashMap<Long, GameDocument.AnalysisNote>();
        evidence.forEach((id, note) -> {
            try {
                node(id);
                retained.put(id, note);
            } catch (NoSuchElementException deleted) {
                // Undo can restore the note with its original node identity.
            }
        });
        return new GameDocument(identity, activeDocument, cursor, playedGame, retained);
    }

    /**
     * Updates editable metadata while keeping other tags.
     *
     * @param tags changed tag values
     */
    void editTags(Map<String, String> tags) {
        var merged = new LinkedHashMap<>(activeDocument.tags());
        merged.putAll(tags);
        if (!merged.equals(activeDocument.tags())) {
            editor.setTags(merged);
            edited = true;
            updateTree(cursor);
        }
    }

    /**
     * Replaces the document and its editor.
     *
     * @param tree document to show
     * @param explicitlyOpened whether this is an active workspace document
     */
    private void replace(VariationTree tree, boolean explicitlyOpened) {
        editor = new VariationEditor(tree);
        opened = explicitlyOpened;
        updateTree(VariationTree.ROOT);
    }

    /**
     * Navigates to a node without changing history or annotations.
     *
     * @param id target node identity
     */
    void select(long id) {
        var path = activeDocument.pathTo(id);
        cursor = id;
        current.set(new Selection(revision, path));
    }

    /** Navigates to the selected node's predecessor when present. */
    void previous() {
        node(cursor).parent().ifPresent(this::select);
    }

    /** Advances along the selected node's first continuation when present. */
    void next() {
        var children = node(cursor).children();
        if (!children.isEmpty()) {
            select(children.getFirst());
        }
    }

    /** Follows first continuations to the end of the selected line. */
    void end() {
        VariationTree.Node tail = node(cursor);
        while (!tail.children().isEmpty()) {
            tail = node(tail.children().getFirst());
        }
        select(tail.id());
    }

    /**
     * Plays a legal move in the selected study node or follows its existing child.
     *
     * @param move legal study move
     */
    void play(Move move) {
        long parent = cursor;
        long child = editor.append(parent, move);
        if (node(parent).children().contains(child)) {
            select(child);
        } else {
            edited = true;
            updateTree(child);
        }
    }

    /**
     * Replaces comments and glyphs on the selected node as one edit.
     *
     * @param annotations replacement node annotations
     */
    void annotate(NodeAnnotations annotations) {
        if (!node(cursor).annotations().equals(annotations)) {
            editor.annotate(cursor, annotations);
            edited = true;
            updateTree(cursor);
        }
    }

    /** Promotes the selected move to be its parent's first continuation. */
    void promote() {
        var parent = node(cursor).parent();
        if (parent.isPresent() && node(parent.getAsLong()).children().getFirst() != cursor) {
            editor.promote(cursor);
            edited = true;
            updateTree(cursor);
        }
    }

    /** Removes the current variation subtree and returns to its parent. */
    void remove() {
        var parent = node(cursor).parent();
        if (parent.isPresent()) {
            editor.remove(cursor);
            edited = true;
            updateTree(parent.getAsLong());
        }
    }

    /** Reverts the last document edit and keeps the selected node if it survives. */
    void undo() {
        restore(true);
    }

    /** Reapplies the next document edit and keeps the selected node if it survives. */
    void redo() {
        restore(false);
    }

    /**
     * Replays one edit step and navigates to the first surviving ancestor.
     *
     * @param reverse whether to undo rather than redo
     */
    private void restore(boolean reverse) {
        List<VariationTree.Node> path = activeDocument.pathTo(cursor);
        if (reverse ? editor.undo() : editor.redo()) {
            edited = true;
            activeDocument = editor.document();
            for (var candidate : path.reversed()) {
                try {
                    node(candidate.id());
                    revision++;
                    select(candidate.id());
                    return;
                } catch (NoSuchElementException absent) {
                    // Undo may have removed the selected node; try its parent.
                }
            }
        }
    }

    /**
     * Publishes the latest tree and chosen cursor together.
     *
     * @param id selection in the new document
     */
    private void updateTree(long id) {
        activeDocument = editor.document();
        revision++;
        select(id);
    }

    /** Piece initials used in the tree and selected path only. */
    private PieceNotation initials = PieceNotation.INTERNATIONAL;

    /**
     * Changes presentation without editing the study or its cursor.
     *
     * @param notation chosen piece letters
     */
    void displayPieces(PieceNotation notation) {
        initials = notation;
    }

    /**
     * Displays a node as its numbered SAN move and numeric glyphs.
     *
     * @param node displayed node from the active document
     * @return notation, or the starting-position label for the root
     */
    String notation(VariationTree.Node node) {
        if (node.parent().isEmpty()) {
            return "Ausgangsstellung";
        }
        Position before = this.node(node.parent().getAsLong()).position();
        var result = new StringBuilder().append(before.fullmoveNumber())
                .append(before.sideToMove() == Side.WHITE ? ". " : "... ")
                .append(initials.display(San.format(before, node.move().orElseThrow())));
        node.annotations().nags().forEach(nag -> result.append(" $").append(nag));
        return result.toString();
    }

    /**
     * Returns the notation belonging to the full selected path.
     *
     * @param selection active cursor and position history
     * @return ordered notation rows to the selected node
     */
    List<String> line(Selection selection) {
        var moves = new ArrayList<String>();
        for (var node : selection.path()) {
            if (node.move().isPresent()) {
                moves.add(notation(node));
            }
        }
        return moves;
    }

    /**
     * A coherent cursor snapshot for the board, navigation, and annotation view.
     *
     * @param revision document revision used to refresh the tree view
     * @param path full chronology of the selected position
     */
    record Selection(long revision, List<VariationTree.Node> path) {

        /**
         * Returns the current cursor node.
         *
         * @return last node in the selected path
         */
        VariationTree.Node node() {
            return path.getLast();
        }
    }
}
