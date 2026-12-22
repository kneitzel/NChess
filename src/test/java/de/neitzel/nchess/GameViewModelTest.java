package de.neitzel.nchess;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import de.neitzel.chess.Position;
import de.neitzel.chess.Side;
import de.neitzel.chess.game.GameClock;
import de.neitzel.chess.notation.Fen;
import de.neitzel.chess.notation.UciMove;
import de.neitzel.chessfx.BoardOrientation;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Checks snapshot ownership and view-only orientation without starting the JavaFX toolkit. */
final class GameViewModelTest {

    /** Creates the test suite. */
    GameViewModelTest() {
    }

    /** Starts with the core's initial position and flips only the display orientation. */
    @Tag("BOARD-01")
    @Test
    void opensAndFlipsTheInitialPosition() {
        var model = new GameViewModel();
        Position snapshot = model.positionProperty().get();
        assertEquals(Position.initial(), snapshot);
        assertEquals(BoardOrientation.WHITE, model.orientationProperty().get());
        model.flipBoard();
        assertEquals(BoardOrientation.BLACK, model.orientationProperty().get());
        assertSame(snapshot, model.positionProperty().get());
    }

    /** Navigation does not alter the exported line or live clock. A practice branch is independent. */
    @Tag("REPLAY-02")
    @Tag("STUDY-02")
    @Test
    void reviewAndPracticePreserveTheOriginal() {
        var model = new GameViewModel();
        var clock = new GameClock.Settings(Duration.ofMinutes(5), Duration.ofSeconds(2));
        model.start(new GameSetup(Position.initial(), Optional.empty(), GameSetup.Level.BEGINNER, clock));
        for (String token : List.of("e2e4", "e7e5", "g1f3", "b8c6")) {
            model.play(UciMove.parse(token));
        }
        var original = model.positionProperty().get();
        model.browse(2);
        assertFalse(model.humanTurnProperty().get());
        assertTrue(model.clockProperty().get().running());
        assertFalse(model.undoableProperty().get());
        assertEquals(4, model.copyGame().played().orElseThrow().moves().size());
        var chosen = model.positionProperty().get();
        model.play(UciMove.parse("f1c4"));
        assertEquals(chosen, model.positionProperty().get());
        model.enterStudy();
        var study = new StudyViewModel();
        study.open(model.copyGame(model.displayedPly()));
        assertEquals(chosen, study.selectionProperty().get().node().position());
        study.play(UciMove.parse("f1c4"));
        study.previous();
        assertEquals(2, study.selectionProperty().get().node().children().size());
        var exercise = model.practiceSetup(2, Side.BLACK);
        assertEquals(Side.WHITE, model.practiceSide(2));
        assertEquals(Optional.of(Side.BLACK), exercise.humanSide());
        assertFalse(exercise.timeControl().timed());
        assertEquals(chosen, exercise.start());
        model.exitStudy();
        model.browse(4);
        assertEquals(original, model.positionProperty().get());
        assertFalse(model.clockProperty().get().running());
        assertEquals(4, model.plyCount());
        assertEquals(2, model.notation().size());
    }

    /** A terminal position offers an earlier exercise only when the path contains one. */
    @Test
    void practiceBeforeMateKeepsResultAndHandlesAnUnplayableRoot() {
        var model = new GameViewModel();
        for (String token : List.of("f2f3", "e7e5", "g2g4", "d8h4")) {
            model.play(UciMove.parse(token));
        }
        assertEquals(3, model.practicePly(4));
        assertEquals(Side.BLACK, model.practiceSide(3));
        assertTrue(model.copyGame().played().orElseThrow().outcome().isPresent());
        assertFalse(model.undoableProperty().get());
        model.start(new GameSetup(Fen.parse("7k/8/8/8/8/8/8/K7 w - - 0 1"),
                Optional.empty(), GameSetup.Level.BEGINNER));
        assertEquals(-1, model.practicePly(0));
    }
}
