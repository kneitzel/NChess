package de.neitzel.nchess;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import de.neitzel.chess.analysis.TacticalMotifs;
import de.neitzel.chess.notation.Fen;
import de.neitzel.chess.notation.UciMove;
import de.neitzel.chess.study.VariationTree;
import org.junit.jupiter.api.Test;

/** Checks that a defense can be replayed independently of the visible study cursor. */
final class VariationPreviewTest {

    /** Creates the test suite. */
    VariationPreviewTest() {
    }

    /** Replays a refuted fork, then returns to the original study without adding a node. */
    @Test
    void previewsTheLegalDefenseWithoutEditingTheStudy() {
        var root = Fen.parse("k3q3/8/8/7r/4N3/8/8/K7 w - - 0 1");
        var study = new StudyViewModel();
        study.open(new VariationTree(root));
        var evidence = TacticalMotifs.explain(root, UciMove.parse("e4f6")).stream()
                .filter(item -> item.kind() == TacticalMotifs.Kind.FORK).findFirst().orElseThrow();
        var preview = new VariationPreview();
        preview.advance(root, evidence.variation());
        preview.advance(root, evidence.variation());
        assertEquals(evidence.variation().getLast(), preview.frameProperty().get().lastMove());
        assertEquals(root, study.selectionProperty().get().node().position());
        preview.advance(root, evidence.variation());
        assertNull(preview.frameProperty().get());
        assertEquals(0, study.node(VariationTree.ROOT).children().size());
    }
}
