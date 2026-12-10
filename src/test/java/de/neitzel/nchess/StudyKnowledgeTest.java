package de.neitzel.nchess;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import de.neitzel.chess.Position;
import de.neitzel.chess.notation.Fen;
import de.neitzel.chess.notation.UciMove;
import de.neitzel.chess.opening.TeachingOpenings;
import de.neitzel.chess.study.VariationTree;
import org.junit.jupiter.api.Test;

/** Checks reproducible opening data and replayable endgame evidence without network access. */
final class StudyKnowledgeTest {

    /** Creates the test suite. */
    StudyKnowledgeTest() {
    }

    /**
     * Rebuilds the bundled corpus, identifies the opening and adds its legal candidate as a branch.
     *
     * @throws IOException if the built-in illustrative PGN cannot be read
     */
    @Test
    void addsARebuiltBookCandidateAsAVariation() throws IOException {
        var study = new StudyViewModel();
        study.open(new VariationTree(Position.initial()));
        study.play(UciMove.parse("e2e4"));
        study.play(UciMove.parse("c7c5"));
        var path = study.selectionProperty().get().path().stream().map(VariationTree.Node::position).toList();
        var report = StudyKnowledge.inspect(path, Optional.of(TeachingOpenings.build()), AppSettings.DEFAULT);
        assertEquals("B20", report.name().orElseThrow().eco());
        assertEquals(TeachingOpenings.VERSION, report.source().orElseThrow().version());
        assertEquals(2, report.moves().size());
        var candidate = report.moves().getFirst().move();
        study.insertVariation(List.of(candidate));
        assertEquals(candidate, study.selectionProperty().get().node().move().orElseThrow());
    }

    /** Replays opposition, bridge building and exact elementary mate lessons. */
    @Test
    void presentsDistinctKindsOfEndgameEvidence() {
        replay("8/8/4k3/8/4K3/4P3/8/8 w - - 0 1", "Heuristik · Opposition");
        replay("6K1/4k1P1/8/8/8/7r/8/5R2 w - - 0 1", "Geprüfte Stellung · Lucena");
        replay("7k/8/5KQ1/8/8/8/8/8 w - - 0 1", "Exakt · Elementare Mattführung");
    }

    /**
     * Confirms that the explanation can drive a transient board preview.
     *
     * @param fen source position
     * @param topic beginning of the displayed evidence label
     */
    private static void replay(String fen, String topic) {
        Position root = Fen.parse(fen);
        var report = StudyKnowledge.inspect(List.of(root), Optional.empty(), AppSettings.DEFAULT);
        var lesson = report.lessons().stream().filter(item -> item.title().startsWith(topic)).findFirst().orElseThrow();
        assertTrue(report.moves().isEmpty());
        assertTrue(!lesson.moves().isEmpty());
        var preview = new VariationPreview();
        preview.advance(root, lesson.moves());
        assertEquals(lesson.moves().getFirst(), preview.frameProperty().get().lastMove());
    }
}
