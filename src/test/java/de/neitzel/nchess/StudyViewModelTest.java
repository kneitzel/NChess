package de.neitzel.nchess;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.NoSuchElementException;

import de.neitzel.chess.Position;
import de.neitzel.chess.notation.Fen;
import de.neitzel.chess.notation.UciMove;
import de.neitzel.chess.study.NodeAnnotations;
import de.neitzel.chess.study.VariationTree;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Checks independent study play, cursor identity and reversible variation editing. */
final class StudyViewModelTest {

    /** Creates the test suite. */
    StudyViewModelTest() {
    }

    /** Creates a nested alternative at an earlier node, annotates it and exercises history. */
    @Tag("STUDY-01")
    @Test
    void editsEarlierBranchAndUndoPreservesNodeIdentity() {
        var study = new StudyViewModel();
        var original = new VariationTree(Position.initial());
        long first = original.append(VariationTree.ROOT, UciMove.parse("e2e4")).id();
        long open = original.append(first, UciMove.parse("e7e5")).id();
        original.append(open, UciMove.parse("g1f3"));
        study.open(original);
        study.end();
        study.previous();
        study.previous();
        assertEquals(first, study.selectionProperty().get().node().id());
        study.play(UciMove.parse("c7c5"));
        long sicilian = study.selectionProperty().get().node().id();
        study.play(UciMove.parse("g1f3"));
        study.previous();
        study.play(UciMove.parse("c2c3"));
        long alapsin = study.selectionProperty().get().node().id();
        var comments = new NodeAnnotations(List.of("Vor dem Zug"), List.of("Eine Nebenvariante"), List.of(1, 14));
        study.annotate(comments);
        study.promote();
        assertEquals(alapsin, study.node(sicilian).children().getFirst());
        assertEquals(comments, study.selectionProperty().get().node().annotations());

        study.remove();
        assertEquals(sicilian, study.selectionProperty().get().node().id());
        assertThrows(NoSuchElementException.class, () -> study.node(alapsin));
        study.undo();
        study.next();
        assertEquals(alapsin, study.selectionProperty().get().node().id());
        assertEquals(comments, study.node(alapsin).annotations());
        assertEquals(List.of("1. e4", "1... c5", "2. c3 $1 $14"), study.line(study.selectionProperty().get()));
        study.redo();
        assertEquals(sicilian, study.selectionProperty().get().node().id());
        assertEquals(List.of(open), original.node(first).children());
    }

    /** Keeps live play and analysis separate even when the display returns to the game. */
    @Tag("STUDY-02")
    @Test
    void editingAnAnalysisCopyDoesNotChangeTheLiveGame() {
        var game = new GameViewModel();
        game.play(UciMove.parse("e2e4"));
        var study = new StudyViewModel();
        game.enterStudy();
        study.open(game.copyGame());
        study.play(UciMove.parse("d2d4"));
        study.annotate(new NodeAnnotations(List.of(), List.of("Studienzweig"), List.of(1)));
        assertFalse(game.humanTurnProperty().get());
        assertEquals(List.of(new NotationRow(1, 1, "e4", "")), game.notation());
        game.exitStudy();
        assertEquals(Fen.parse("rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1"),
                game.positionProperty().get());
    }
}
