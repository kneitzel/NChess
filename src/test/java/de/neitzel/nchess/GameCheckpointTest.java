package de.neitzel.nchess;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import de.neitzel.chess.Position;
import de.neitzel.chess.Side;
import de.neitzel.chess.game.GameClock;
import de.neitzel.chess.game.GameResult;
import de.neitzel.chess.notation.Fen;
import de.neitzel.chess.notation.UciMove;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Checks the integration of local game rules, the injectable clock and checkpoint storage. */
final class GameCheckpointTest {

    /** Ten seconds plus two per completed move. */
    private static final GameClock.Settings FISCHER = new GameClock.Settings(Duration.ofSeconds(10),
            Duration.ofSeconds(2));

    /** Creates the test suite. */
    GameCheckpointTest() {
    }

    /**
     * Saves time for both sides, restores paused and resumes from precisely the stored time.
     *
     * @param directory temporary directory for the saved position
     * @throws IOException if the checkpoint could not be stored or read
     */
    @Tag("SAVE-01")
    @Tag("TIME-01")
    @Test
    void restoresClocksWithoutChargingTimeOffline(@TempDir Path directory) throws IOException {
        var time = new AtomicLong();
        var session = new LocalGameSession(time::get);
        session.start(new GameSetup(Position.initial(), Optional.empty(), GameSetup.Level.BEGINNER, FISCHER));
        time.set(Duration.ofSeconds(3).toNanos());
        assertFalse(session.playHuman(UciMove.parse("e2e5")));
        assertEquals(Duration.ofSeconds(7), session.clockSnapshot().white());
        assertTrue(session.playHuman(UciMove.parse("e2e4")));
        time.addAndGet(Duration.ofSeconds(2).toNanos());
        Path file = directory.resolve("game.nchess-state");
        session.checkpoint().write(file);
        time.addAndGet(Duration.ofDays(1).toNanos());
        var reopened = new LocalGameSession(time::get);
        reopened.restore(GameCheckpoint.read(file));
        assertEquals(session.position(), reopened.position());
        assertFalse(reopened.clockSnapshot().running());
        assertFalse(reopened.playHuman(UciMove.parse("e7e5")));
        assertEquals(Duration.ofSeconds(9), reopened.clockSnapshot().white());
        assertEquals(Duration.ofSeconds(8), reopened.clockSnapshot().black());
        assertTrue(reopened.toggleClock());
        time.addAndGet(Duration.ofSeconds(1).toNanos());
        assertTrue(reopened.playHuman(UciMove.parse("e7e5")));
        assertEquals(Duration.ofSeconds(9), reopened.clockSnapshot().black());
        assertEquals(Side.WHITE, reopened.clockSnapshot().active());
    }

    /** Applies timeout as a loss when mate is possible and a draw against a bare king. */
    @Tag("TIME-02")
    @Test
    void adjudicatesFlagAndImpossibleMate() {
        var time = new AtomicLong();
        var session = new LocalGameSession(time::get);
        session.start(new GameSetup(Position.initial(), Optional.empty(), GameSetup.Level.BEGINNER, FISCHER));
        time.addAndGet(Duration.ofSeconds(10).toNanos());
        assertTrue(session.adjudicateFlag());
        assertEquals(new GameResult(Optional.of(Side.BLACK), GameResult.Reason.TIME_FORFEIT),
                session.result().orElseThrow());
        session.start(new GameSetup(Fen.parse("7k/8/5KQ1/8/8/8/8/8 w - - 0 1"), Optional.empty(),
                GameSetup.Level.BEGINNER, FISCHER));
        time.addAndGet(Duration.ofSeconds(10).toNanos());
        assertTrue(session.adjudicateFlag());
        assertEquals(new GameResult(Optional.empty(), GameResult.Reason.TIME_FORFEIT_DRAW),
                session.result().orElseThrow());
    }
}
