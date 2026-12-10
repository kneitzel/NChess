package de.neitzel.nchess;

import java.util.List;

import de.neitzel.chess.ChessRules;
import de.neitzel.chess.Move;
import de.neitzel.chess.Position;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

/** Steps through a legal explanation separately from the editable study. */
final class VariationPreview {

    /** Current preview snapshot, empty while the normal cursor is shown. */
    private final ReadOnlyObjectWrapper<Frame> shown = new ReadOnlyObjectWrapper<>();

    /** Creates an inactive preview. */
    VariationPreview() {
    }

    /**
     * Exposes the current preview to the workspace board.
     *
     * @return observable frame, null when inactive
     */
    ReadOnlyObjectProperty<Frame> frameProperty() {
        return shown.getReadOnlyProperty();
    }

    /**
     * Plays the next legal move or closes the preview after its last step.
     *
     * @param root position at which the variation begins
     * @param moves chronological legal evidence
     */
    void advance(Position root, List<Move> moves) {
        Frame current = shown.get();
        int index = current == null ? 0 : current.step();
        if (index >= moves.size()) {
            clear();
            return;
        }
        Position here = current == null ? root : current.position();
        Move move = moves.get(index);
        shown.set(new Frame(ChessRules.play(here, move), move, index + 1, moves.size()));
    }

    /** Returns the board to the ordinary study selection. */
    void clear() {
        shown.set(null);
    }

    /**
     * One display step of a transient line.
     *
     * @param position resulting legal position
     * @param lastMove move played to reach the snapshot
     * @param step one-based index after that move
     * @param total length of the preview
     */
    record Frame(Position position, Move lastMove, int step, int total) {
    }
}
