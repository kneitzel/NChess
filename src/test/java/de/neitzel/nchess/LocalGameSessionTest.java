package de.neitzel.nchess;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import de.neitzel.chess.Position;
import de.neitzel.chess.Side;
import de.neitzel.chess.evaluation.PositionEvaluator;
import de.neitzel.chess.game.GameResult;
import de.neitzel.chess.notation.Fen;
import de.neitzel.chess.notation.UciMove;
import de.neitzel.chess.search.IterativeSearch;
import de.neitzel.chess.search.Negamax;
import de.neitzel.chess.search.SearchReport;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Checks complete local games, adjudication and immutable computer requests without a JavaFX window. */
final class LocalGameSessionTest {

    /** Creates the test suite. */
    LocalGameSessionTest() {
    }

    /** Plays a legal computer move at the browser time limit in a game without a clock. */
    @Test
    void boundsBrowserComputerTurnWithoutGameClock() {
        var allowance = Duration.ofSeconds(4);
        var session = new LocalGameSession(() -> 0, allowance);
        session.start(new GameSetup(Position.initial(), Optional.of(Side.WHITE), GameSetup.Level.STANDARD));
        assertTrue(session.playHuman(UciMove.parse("e2e4")));
        var turn = session.prepareComputerTurn().orElseThrow();
        assertEquals(allowance, turn.limits().time());
        var time = new AtomicLong();
        var search = new IterativeSearch(new Negamax(position -> 0), () -> time.getAndAdd(1_000_000_000));
        var report = search.search(turn.path(), turn.limits(), () -> false, ignored -> { });
        assertEquals(SearchReport.Reason.TIME_LIMIT, report.reason());
        assertEquals(LocalGameSession.Outcome.APPLIED, session.accept(turn, report));
        assertEquals(2, session.moves().size());
        assertTrue(session.humanTurn());
    }

    /** Plays a complete Fool's Mate in hotseat mode and rejects further moves. */
    @Tag("GAME-01")
    @Test
    void playsHotseatGameToMate() {
        var session = new LocalGameSession();
        play(session, "f2f3", "e7e5", "g2g4", "d8h4");
        assertEquals(new GameResult(Optional.of(Side.BLACK), GameResult.Reason.CHECKMATE),
                session.result().orElseThrow());
        assertFalse(session.playHuman(UciMove.parse("g1h3")));
        assertFalse(session.humanTurn());
    }

    /** Lets the built-in engine finish a game and rejects a prior result after reopening the same position. */
    @Tag("GAME-02")
    @Test
    void playsAComputerTurnAndRejectsLateSearch() {
        var session = new LocalGameSession();
        var setup = new GameSetup(Fen.parse("7k/8/5KQ1/8/8/8/8/8 w - - 0 1"),
                Optional.of(Side.BLACK), GameSetup.Level.BEGINNER);
        session.start(setup);
        assertFalse(session.playHuman(UciMove.parse("g6g7")));
        var earlier = session.prepareComputerTurn().orElseThrow();
        SearchReport result = search(earlier);
        session.start(setup);
        var current = session.prepareComputerTurn().orElseThrow();
        assertEquals(earlier, current);
        assertEquals(LocalGameSession.Outcome.STALE, session.accept(earlier, result));
        assertTrue(session.moves().isEmpty());
        SearchReport repeated = search(current);
        assertEquals(result.visitedNodes(), repeated.visitedNodes());
        assertEquals(result.bestMove(), repeated.bestMove());
        assertTrue(repeated.visitedNodes() <= setup.level().limits().maxNodes());
        assertEquals(LocalGameSession.Outcome.APPLIED, session.accept(current, repeated));
        assertEquals(new GameResult(Optional.of(Side.WHITE), GameResult.Reason.CHECKMATE),
                session.result().orElseThrow());
        assertFalse(session.humanTurn());
    }

    /** Exercises stalemate, resignation, draw by agreement and draw claim from played history. */
    @Test
    void adjudicatesLocalGameEndings() {
        var session = new LocalGameSession();
        session.start(new GameSetup(Fen.parse("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1"), Optional.empty(),
                GameSetup.Level.BEGINNER));
        assertEquals(GameResult.Reason.STALEMATE, session.result().orElseThrow().reason());
        assertFalse(session.humanTurn());
        session.start(GameSetup.DEFAULT);
        assertTrue(session.resign());
        assertEquals(new GameResult(Optional.of(Side.BLACK), GameResult.Reason.RESIGNATION),
                session.result().orElseThrow());
        session.start(GameSetup.DEFAULT);
        assertTrue(session.agreeDraw());
        assertEquals(GameResult.Reason.DRAW_AGREEMENT, session.result().orElseThrow().reason());
        session.start(GameSetup.DEFAULT);
        for (int repeat = 0; repeat < 2; repeat++) {
            play(session, "g1f3", "g8f6", "f3g1", "f6g8");
        }
        assertTrue(session.claim(session.drawClaims().stream().filter(claim -> claim.announcedMove().isEmpty())
                .findFirst().orElseThrow()));
        assertEquals(GameResult.Reason.THREEFOLD_REPETITION, session.result().orElseThrow().reason());
        assertFalse(session.playHuman(UciMove.parse("g1f3")));
        assertEquals(Position.initial().pieces(), session.position().pieces());
    }

    /**
     * Applies the same search path used by the desktop worker.
     *
     * @param request pending computer work
     * @return engine search report
     */
    private static SearchReport search(LocalGameSession.ComputerTurn request) {
        return new IterativeSearch(new Negamax(position -> PositionEvaluator.evaluate(position).activeScore(),
                Negamax.Horizon.QUIESCENCE, 4096)).search(request.path(), request.limits(), () -> false, ignored -> { });
    }

    /**
     * Plays a legal sequence supplied by the test.
     *
     * @param session game in hotseat mode
     * @param moves chronological coordinates
     */
    private static void play(LocalGameSession session, String... moves) {
        for (String move : moves) {
            assertTrue(session.playHuman(UciMove.parse(move)), move);
        }
    }
}
