package de.neitzel.nchess;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import de.neitzel.chess.Side;
import de.neitzel.chess.analysis.MoveAnalysis;
import de.neitzel.chess.notation.Fen;
import de.neitzel.chess.notation.UciMove;
import de.neitzel.chess.search.SearchResult;
import de.neitzel.chess.study.NodeAnnotations;
import de.neitzel.chess.study.VariationTree;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Checks worker results, stale request rejection and explicit variation adoption without the FX toolkit. */
final class AnalysisViewModelTest {

    /** Creates the test suite. */
    AnalysisViewModelTest() {
    }

    /**
     * Rejects a result queued for the root when the cursor has moved first.
     *
     * @throws InterruptedException if waiting for the engine is interrupted
     */
    @Tag("EVAL-01")
    @Test
    void discardsAQueuedResultAfterMovingToAnotherNode() throws InterruptedException {
        var study = new StudyViewModel();
        var queue = new LinkedBlockingQueue<Runnable>();
        var model = new AnalysisViewModel(study, queue::add);
        model.analyzeCurrent(GameSetup.Level.BEGINNER);
        var old = next(queue);
        study.play(UciMove.parse("c2c4"));
        old.run();
        assertNull(model.findingProperty().get());
        assertTrue(study.selectionProperty().get().node().move().isPresent());
    }

    /**
     * Builds the batch curve, retains private engine evidence and adopts a PV only when requested.
     *
     * @throws InterruptedException if waiting for the engine is interrupted
     */
    @Tag("EVAL-02")
    @Test
    void analyzesTheMainPathAndKeepsUserComments() throws InterruptedException {
        var study = new StudyViewModel();
        var root = Fen.parse("7k/8/5KQ1/8/8/8/8/8 w - - 0 1");
        study.open(new VariationTree(root));
        var notes = new NodeAnnotations(List.of(), List.of("White has a forced mate"), List.of());
        study.annotate(notes);
        study.play(UciMove.parse("g6g7"));
        study.select(VariationTree.ROOT);
        var queue = new LinkedBlockingQueue<Runnable>();
        var model = new AnalysisViewModel(study, queue::add);
        model.analyzeGame(GameSetup.Level.BEGINNER);
        next(queue).run();
        next(queue).run();
        assertEquals(2, model.trend().size());
        assertEquals(1, model.progressProperty().get());
        var result = model.findingProperty().get();
        var line = result.report().ranked().getFirst().line().orElseThrow();
        assertEquals(new MoveAnalysis.Mate(1), line.score());
        assertEquals(notes, study.node(VariationTree.ROOT).annotations());
        model.saveEvidence(result);
        assertEquals(notes, study.node(VariationTree.ROOT).annotations());
        assertEquals(AnalysisViewModel.ENGINE, study.evidence(VariationTree.ROOT).orElseThrow().engine());

        study.open(new VariationTree(root));
        model.analyzeCurrent(GameSetup.Level.BEGINNER);
        next(queue).run();
        assertTrue(study.node(VariationTree.ROOT).children().isEmpty());
        study.insertVariation(model.findingProperty().get().report().ranked().getFirst().line().orElseThrow().variation());
        assertEquals(UciMove.parse("g6g7"), study.selectionProperty().get().node().move().orElseThrow());
        study.undo();
        assertTrue(study.node(VariationTree.ROOT).children().isEmpty());
    }

    /** Shows bounds without treating them as exact centipawn loss. */
    @Test
    void distinguishesMateBoundsAndComparableLoss() {
        var e4 = UciMove.parse("e2e4");
        var d4 = UciMove.parse("d2d4");
        var first = new MoveAnalysis.Line(new MoveAnalysis.Centipawns(60), SearchResult.Bound.EXACT, 3,
                List.of(e4), Optional.empty());
        var second = new MoveAnalysis.Line(new MoveAnalysis.Centipawns(20), SearchResult.Bound.EXACT, 3,
                List.of(d4), Optional.empty());
        var bound = new MoveAnalysis.Line(new MoveAnalysis.Centipawns(20), SearchResult.Bound.UPPER, 3,
                List.of(d4), Optional.empty());
        var best = new MoveAnalysis.Candidate(e4, Optional.of(first), List.of(), de.neitzel.chess.search.SearchReport.Reason.DEPTH_LIMIT);
        var played = new MoveAnalysis.Candidate(d4, Optional.of(second), List.of(), de.neitzel.chess.search.SearchReport.Reason.DEPTH_LIMIT);
        var unsure = new MoveAnalysis.Candidate(d4, Optional.of(bound), List.of(), de.neitzel.chess.search.SearchReport.Reason.DEPTH_LIMIT);
        assertEquals(40, AnalysisText.loss(new MoveAnalysis.Report(Side.WHITE, List.of(best), Optional.of(played), true))
                .orElseThrow());
        assertFalse(AnalysisText.loss(new MoveAnalysis.Report(Side.WHITE, List.of(best), Optional.of(unsure), true)).isPresent());
        assertEquals("≥ Wird matt in 2", AnalysisText.score(new MoveAnalysis.Mate(-4), SearchResult.Bound.LOWER));
        assertEquals(-0.6, AnalysisText.chart(Side.BLACK, first.score()));
    }

    /**
     * Returns the next deterministic owner-thread callback within a test timeout.
     *
     * @param queue callback queue populated by the worker
     * @return callback to execute on the test owner thread
     * @throws InterruptedException if the test is interrupted
     */
    private static Runnable next(LinkedBlockingQueue<Runnable> queue) throws InterruptedException {
        Runnable result = queue.poll(5, TimeUnit.SECONDS);
        assertNotNull(result, "Engine did not post a callback");
        return result;
    }
}
