package de.neitzel.nchess;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.StringReader;

import de.neitzel.chess.notation.Fen;
import de.neitzel.chess.notation.UciMove;
import de.neitzel.chess.study.Pgn;
import de.neitzel.chess.study.VariationTree;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Checks the PGN interchange and manual FEN workflow used by the desktop UI. */
final class InterchangeTest {

    /** Creates the test suite. */
    InterchangeTest() {
    }

    /**
     * Opens a tagged branch document with a nested variation and reimports its export.
     *
     * @throws IOException if the stream fails
     */
    @Tag("PGN-01")
    @Test
    void importsEditedVariationsAndReexportsPgn() throws IOException {
        String source = """
                [White "Ada"]
                [Black "Grace"]
                [Result "*"]
                1. e4 {Main move} (1. d4 d5 (1... Nf6 {Indian}) 2. c4) 1... e5 $1 *
                """;
        var report = Pgn.importGames(new StringReader(source));
        assertTrue(report.problems().isEmpty());
        var study = new StudyViewModel();
        study.open(report.games().getFirst().tree());
        String exported = Pgn.format(study.snapshot());
        var roundtrip = Pgn.importGames(new StringReader(exported));
        assertTrue(roundtrip.problems().isEmpty());
        VariationTree tree = roundtrip.games().getFirst().tree();
        var alt = tree.node(tree.node(VariationTree.ROOT).children().getLast());
        var nested = tree.node(alt.children().getLast());
        assertEquals(UciMove.parse("g8f6"), nested.move().orElseThrow());
        assertEquals("Indian", nested.annotations().afterMove().getFirst());
        assertEquals(exported, Pgn.format(tree));
    }

    /** Preserves all edit fields and rejects inconsistent en passant data without changing another game. */
    @Tag("FEN-01")
    @Test
    void validatesCompleteDraftBeforeReplacingAnOpenGame() {
        var model = new GameViewModel();
        model.play(UciMove.parse("e2e4"));
        var open = model.positionProperty().get();
        var editable = Fen.parse("r3k2r/8/8/3pP3/8/8/8/R3K2R w KQkq d6 0 19");
        assertEquals(editable, PositionSetupDialog.validate(editable.copyBoard(), editable.sideToMove(),
                editable.castlingRights(), editable.enPassantTarget(), 0, 19));
        assertThrows(IllegalArgumentException.class, () -> PositionSetupDialog.validate(editable.copyBoard(),
                editable.sideToMove(), editable.castlingRights(), editable.enPassantTarget(), 1, 19));
        assertEquals(open, model.positionProperty().get());
    }
}
