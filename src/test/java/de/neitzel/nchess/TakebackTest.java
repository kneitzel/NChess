package de.neitzel.nchess;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicLong;

import de.neitzel.chess.Position;
import de.neitzel.chess.Side;
import de.neitzel.chess.game.GameClock;
import de.neitzel.chess.game.GameResult;
import de.neitzel.chess.notation.Fen;
import de.neitzel.chess.notation.UciMove;
import de.neitzel.chess.search.SearchReport;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Exercises the local decision rules with deterministic times and simulated engine answers. */
final class TakebackTest {
    /** Five minutes plus two seconds per legal move. */
    private static final GameClock.Settings CONTROL =
            new GameClock.Settings(Duration.ofMinutes(5), Duration.ofSeconds(2));
    /** Independently advanced monotonic test clock. */
    private final AtomicLong now = new AtomicLong();
    /** White plays a computer by default. */
    private final LocalGameSession game = new LocalGameSession(now::get);

    /** Starts a timed game for each scenario. */
    TakebackTest() {
        game.start(new GameSetup(Position.initial(), Optional.of(Side.WHITE), GameSetup.Level.BEGINNER, CONTROL));
    }

    /**
     * Advances only the injected clock.
     *
     * @param seconds amount to charge
     */
    private void waitSeconds(int seconds) {
        now.addAndGet(Duration.ofSeconds(seconds).toNanos());
    }

    /**
     * Plays a known legal human move.
     *
     * @param text UCI move
     * @param seconds simulated delay
     */
    private void play(String text, int seconds) {
        waitSeconds(seconds);
        assertTrue(game.playHuman(UciMove.parse(text)));
    }

    /**
     * Creates a deterministic result without calling any external engine.
     *
     * @param text expected reply
     * @return successful fallback
     */
    private static SearchReport reply(String text) {
        return new SearchReport(Optional.empty(), 0, 0, 0, Optional.of(UciMove.parse(text)),
                SearchReport.Reason.TIME_LIMIT);
    }

    /**
     * Commits a computer move.
     *
     * @param text UCI reply
     * @param seconds time spent searching
     */
    private void answer(String text, int seconds) {
        var request = game.prepareComputerTurn().orElseThrow();
        waitSeconds(seconds);
        assertEquals(LocalGameSession.Outcome.APPLIED, game.accept(request, reply(text)));
    }

    /** Reaches the human decision before the second white move. */
    private void opening() {
        play("e2e4", 12);
        answer("e7e5", 7);
    }

    /**
     * Checks the exact active line, both balances and stopped clock.
     *
     * @param white seconds for White
     * @param black seconds for Black
     * @param moves chronological UCI moves
     */
    private void paused(int white, int black, String... moves) {
        var clock = game.clockSnapshot();
        assertFalse(clock.running());
        assertEquals(Duration.ofSeconds(white), clock.white());
        assertEquals(Duration.ofSeconds(black), clock.black());
        assertEquals(game.position().sideToMove(), clock.active());
        assertEquals(List.of(moves), game.moves().stream().map(UciMove::format).toList());
        assertEquals(moves.length + 1, game.positions().size());
    }

    /**
     * Multiple decisions persist in order and a new legal move cuts off the old future.
     *
     * @param dir empty test directory
     * @throws IOException if a test checkpoint cannot be saved or loaded
     */
    @Tag("UNDO-01")
    @Tag("UNDO-02")
    @Test
    void exactTimedRoundTripAndBranch(@TempDir Path dir) throws IOException {
        opening();
        play("g1f3", 8);
        answer("b8c6", 3);
        waitSeconds(4);
        assertTrue(game.undo());
        paused(290, 295, "e2e4", "e7e5");
        assertTrue(game.undo());
        paused(300, 300);
        assertFalse(game.undo());
        var file = dir.resolve("timeline.nchess-state");
        game.checkpoint().write(file);
        waitSeconds(600);
        game.restore(GameCheckpoint.read(file));
        assertTrue(game.redo());
        paused(290, 295, "e2e4", "e7e5");
        assertTrue(game.redo());
        paused(280, 294, "e2e4", "e7e5", "g1f3", "b8c6");
        assertFalse(game.redo());
        assertTrue(game.undo());
        assertTrue(game.toggleClock());
        assertFalse(game.playHuman(UciMove.parse("e4e6")));
        assertTrue(game.canRedo());
        play("f1c4", 5);
        assertFalse(game.canRedo());
        assertEquals(Duration.ofSeconds(287), game.clockSnapshot().white());
        assertTrue(game.undo());
        paused(290, 295, "e2e4", "e7e5");
        assertTrue(game.redo());
        paused(287, 295, "e2e4", "e7e5", "f1c4");
    }

    /** Undo before the reply preserves the partial clock and rejects the original search. */
    @Tag("UNDO-01")
    @Test
    void partialTurnDoesNotReviveTheOldWorker() {
        opening();
        play("g1f3", 8);
        var old = game.prepareComputerTurn().orElseThrow();
        waitSeconds(2);
        assertTrue(game.undo());
        paused(290, 295, "e2e4", "e7e5");
        assertTrue(game.redo());
        paused(284, 293, "e2e4", "e7e5", "g1f3");
        assertTrue(game.prepareComputerTurn().isEmpty());
        assertTrue(game.toggleClock());
        var current = game.prepareComputerTurn().orElseThrow();
        assertEquals(LocalGameSession.Outcome.STALE, game.accept(old, reply("b8c6")));
        assertEquals(LocalGameSession.Outcome.APPLIED, game.accept(current, reply("b8c6")));
        assertEquals(4, game.moves().size());
    }

    /**
     * Taking back Black's decision removes the next row and clears the preceding reply.
     *
     * @param dir isolated checkpoint directory
     * @throws IOException if the local game cannot be saved or restored
     */
    @Tag("UNDO-01")
    @Test
    void notationFollowsBlackTakebackAcrossRows(@TempDir Path dir) throws IOException {
        game.start(new GameSetup(Position.initial(), Optional.of(Side.BLACK), GameSetup.Level.BEGINNER));
        answer("e2e4", 0);
        play("e7e5", 0);
        answer("g1f3", 0);
        var file = dir.resolve("black.nchess-state");
        game.checkpoint().write(file);
        var model = new GameViewModel();
        model.loadCheckpoint(file);
        var line = List.of(new NotationRow(1, 1, "e4", "e5"), new NotationRow(2, 3, "Nf3", ""));
        assertEquals(line, model.notation());
        model.undo();
        assertEquals(List.of(new NotationRow(1, 1, "e4", "")), model.notation());
        assertEquals(1, model.displayedPly());
        model.redo();
        assertEquals(line, model.notation());
        assertEquals(3, model.displayedPly());
    }

    /** A custom starting side determines who owns the first decision. */
    @Test
    void blackDecisionAfterComputerOpeningAndBlackStart() {
        game.start(new GameSetup(Position.initial(), Optional.of(Side.BLACK), GameSetup.Level.BEGINNER));
        assertFalse(game.canUndo());
        answer("e2e4", 0);
        assertFalse(game.undo());
        play("e7e5", 0);
        answer("g1f3", 0);
        assertTrue(game.undo());
        assertTrue(game.humanTurn());
        assertEquals(1, game.moves().size());
        var start = game.position();
        game.start(new GameSetup(start, Optional.of(Side.BLACK), GameSetup.Level.BEGINNER));
        play("e7e5", 0);
        assertTrue(game.undo());
        assertEquals(start, game.position());
        assertTrue(game.redo());
        assertTrue(game.prepareComputerTurn().isPresent());
    }

    /** A stored prefix restores every part of the position, including special moves. */
    @Test
    void specialMovesAndRepetitionAreReversible() {
        for (var example : List.of(
                List.of("4k3/8/8/8/8/8/8/4K2R w K - 0 1", "e1g1"),
                List.of("4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 2", "e5d6"),
                List.of("7k/P7/8/8/8/8/7p/4K3 w - - 0 1", "a7a8n"))) {
            var start = Fen.parse(example.getFirst());
            game.start(new GameSetup(start, Optional.of(Side.WHITE), GameSetup.Level.BEGINNER));
            play(example.getLast(), 0);
            Position moved = game.position();
            assertTrue(game.undo());
            assertEquals(start, game.position());
            assertTrue(game.redo());
            assertEquals(moved, game.position());
        }
        game.start(new GameSetup(Position.initial(), Optional.of(Side.WHITE), GameSetup.Level.BEGINNER));
        for (int i = 0; i < 2; i++) {
            play("g1f3", 0);
            answer("g8f6", 0);
            play("f3g1", 0);
            answer("f6g8", 0);
        }
        assertFalse(game.drawClaims().isEmpty());
        assertTrue(game.undo());
        assertTrue(game.drawClaims().isEmpty());
        assertTrue(game.redo());
        assertTrue(game.claim(game.drawClaims().getFirst()));
        assertFalse(game.undo());
    }

    /** Neither hotseat, terminal games nor an expired clock permit a time refund. */
    @Test
    void resultAndTimeoutTakePrecedence() {
        opening();
        waitSeconds(290);
        assertFalse(game.undo());
        assertEquals(GameResult.Reason.TIME_FORFEIT, game.result().orElseThrow().reason());
        assertEquals(2, game.moves().size());
        game.start(GameSetup.DEFAULT);
        play("e2e4", 0);
        assertFalse(game.undo());
        assertFalse(game.redo());
        assertTrue(game.agreeDraw());
        assertFalse(game.undo());
        var setup = new GameSetup(Position.initial(), Optional.of(Side.WHITE), GameSetup.Level.BEGINNER, CONTROL);
        game.start(setup);
        opening();
        assertTrue(game.undo());
        assertTrue(game.toggleClock());
        waitSeconds(300);
        assertFalse(game.redo());
        assertTrue(game.result().isPresent());
        game.start(setup);
        play("f2f3", 0);
        answer("e7e5", 0);
        play("g2g4", 0);
        answer("d8h4", 0);
        assertEquals(GameResult.Reason.CHECKMATE, game.result().orElseThrow().reason());
        assertFalse(game.undo());
        game.start(setup);
        opening();
        assertTrue(game.resign());
        assertFalse(game.undo());
    }

    /**
     * Simulates exactly the fields saved by version one.
     *
     * @param file temporary checkpoint
     * @throws IOException if the test data cannot be written
     */
    private void loadLegacy(Path file) throws IOException {
        game.checkpoint().write(file);
        var properties = new Properties();
        try (var reader = Files.newBufferedReader(file)) {
            properties.load(reader);
        }
        properties.setProperty("schema", "1");
        List.of("starts", "floor", "redo").forEach(properties::remove);
        try (var writer = Files.newBufferedWriter(file)) {
            properties.store(writer, "legacy test");
        }
        game.restore(GameCheckpoint.read(file));
    }

    /**
     * Legacy clocks never permit travel before the only known balance.
     *
     * @param dir temporary directory
     * @throws IOException if a temporary save fails
     */
    @Tag("SAVE-01")
    @Tag("UNDO-01")
    @Test
    void migratesKnownBoundaries(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("old.nchess-state");
        opening();
        waitSeconds(4);
        loadLegacy(file);
        assertFalse(game.undo());
        assertTrue(game.toggleClock());
        play("g1f3", 2);
        answer("b8c6", 1);
        assertTrue(game.undo());
        paused(286, 295, "e2e4", "e7e5");
        game.checkpoint().write(file);
        game.restore(GameCheckpoint.read(file));
        assertFalse(game.undo());
        assertTrue(game.redo());
        game.toggleClock();
        play("f1c4", 0);
        loadLegacy(file);
        game.toggleClock();
        answer("g8f6", 0);
        assertFalse(game.undo());
        game.start(new GameSetup(Position.initial(), Optional.of(Side.WHITE), GameSetup.Level.BEGINNER));
        opening();
        loadLegacy(file);
        assertTrue(game.undo());
        assertEquals(Position.initial(), game.position());
    }

    /** A final result retains all played clock evidence but no abandoned continuation. */
    @Test
    void keepsPlayedTurnsWhenResigningAfterUndo() {
        opening();
        play("g1f3", 8);
        assertTrue(game.undo());
        assertTrue(game.resign());
        var saved = game.checkpoint();
        assertEquals(0, saved.history().floor());
        assertEquals(3, saved.history().starts().size());
        assertTrue(saved.history().redo().isEmpty());
        game.restore(saved);
        assertEquals(saved, game.checkpoint());
        assertFalse(game.canRedo());
        assertFalse(game.canUndo());
    }

    /**
     * Invalid future moves or clock data cannot replace a live game.
     *
     * @param dir temporary files
     * @throws IOException if valid data fails to save
     */
    @Tag("SAVE-02")
    @Tag("SAVE-03")
    @Test
    void rejectsDamagedFutureBeforeReplacingTheSession(@TempDir Path dir) throws IOException {
        opening();
        assertTrue(game.undo());
        var file = dir.resolve("bad.nchess-state");
        var before = game.checkpoint();
        before.write(file);
        String valid = Files.readString(file);
        for (String invalid : List.of(valid.replace("e2e4", "e2e5"), valid.replace("floor=0", "floor=4"),
                valid.replace("290000000000", "590000000000"), valid.replace("300000000000", "310000000000").replace("initial=310", "initial=300"))) {
            assertNotEquals(valid, invalid);
            Files.writeString(file, invalid);
            assertThrows(IllegalArgumentException.class, () -> game.restore(GameCheckpoint.read(file)));
            assertEquals(before, game.checkpoint());
        }
        Files.writeString(file, valid.replace("schema=2", "schema=99"));
        assertThrows(IOException.class, () -> GameCheckpoint.read(file));
        var original = dir.resolve("existing");
        Files.createDirectory(original);
        Files.writeString(original.resolve("protected.txt"), "preserve");
        assertThrows(IOException.class, () -> before.write(original));
        assertEquals("preserve", Files.readString(original.resolve("protected.txt")));
        assertEquals(before, game.checkpoint());
    }
}
