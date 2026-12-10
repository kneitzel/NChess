package de.neitzel.nchess;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.stream.Collectors;

import de.neitzel.chess.Move;
import de.neitzel.chess.Side;
import de.neitzel.chess.game.GameClock;
import de.neitzel.chess.game.GameResult;
import de.neitzel.chess.notation.Fen;
import de.neitzel.chess.notation.UciMove;

/**
 * Versioned local-game checkpoint used to pause, save and resume timed games.
 *
 * @param setup initial settings of the local game
 * @param moves chronological moves
 * @param result recorded ending if the game finished
 * @param clock remaining times and active side
 */
record GameCheckpoint(GameSetup setup, List<Move> moves, Optional<GameResult> result, GameClock.Snapshot clock) {

    /** Current small checkpoint schema. */
    private static final String SCHEMA = "1";

    /** Retains immutable moves and verifies the clock control against the game configuration. */
    GameCheckpoint {
        moves = List.copyOf(moves);
        if (!setup.timeControl().equals(clock.settings())) {
            throw new IllegalArgumentException("Clock settings differ from the saved game");
        }
    }

    /**
     * Writes and atomically replaces a checkpoint on the same filesystem.
     *
     * @param target requested destination
     * @throws IOException if the file cannot be saved safely
     */
    void write(Path target) throws IOException {
        var fields = new Properties();
        fields.setProperty("schema", SCHEMA);
        fields.setProperty("position", Fen.format(setup.start()));
        fields.setProperty("moves", moves.stream().map(UciMove::format).collect(Collectors.joining(" ")));
        fields.setProperty("side", setup.humanSide().map(Side::name).orElse(""));
        fields.setProperty("level", setup.level().name());
        fields.setProperty("result", result.map(value -> value.reason().name()).orElse(""));
        fields.setProperty("winner", result.flatMap(GameResult::winner).map(Side::name).orElse(""));
        fields.setProperty("initial", Long.toString(clock.settings().initial().toNanos()));
        fields.setProperty("increment", Long.toString(clock.settings().increment().toNanos()));
        fields.setProperty("white", Long.toString(clock.white().toNanos()));
        fields.setProperty("black", Long.toString(clock.black().toNanos()));
        fields.setProperty("active", clock.active().name());
        fields.setProperty("running", Boolean.toString(clock.running()));
        fields.setProperty("expired", Boolean.toString(clock.expired()));
        Path destination = target.toAbsolutePath();
        Path pending = Files.createTempFile(destination.getParent(), "nchess-", ".pending");
        try {
            try (var writer = Files.newBufferedWriter(pending)) {
                fields.store(writer, "NChess local game checkpoint");
            }
            Files.move(pending, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(pending);
        }
    }

    /**
     * Reads and validates the checkpoint fields before the current game is changed.
     *
     * @param source saved checkpoint
     * @return decoded portable state
     * @throws IOException if state is unreadable, malformed or incompatible
     */
    static GameCheckpoint read(Path source) throws IOException {
        var fields = new Properties();
        try (var reader = Files.newBufferedReader(source)) {
            fields.load(reader);
            if (!SCHEMA.equals(field(fields, "schema"))) {
                throw new IllegalArgumentException("Unsupported checkpoint schema");
            }
            var control = new GameClock.Settings(duration(fields, "initial"), duration(fields, "increment"));
            var setup = new GameSetup(Fen.parse(field(fields, "position")), side(field(fields, "side")),
                    GameSetup.Level.valueOf(field(fields, "level")), control);
            var clock = new GameClock.Snapshot(control, Side.valueOf(field(fields, "active")), duration(fields, "white"),
                    duration(fields, "black"), flag(fields, "running"), flag(fields, "expired"));
            String encoded = field(fields, "moves");
            var moves = encoded.isBlank() ? List.<Move>of()
                    : Arrays.stream(encoded.split(" ")).map(UciMove::parse).toList();
            String reason = field(fields, "result");
            var winner = side(field(fields, "winner"));
            Optional<GameResult> result = reason.isEmpty() ? Optional.empty()
                    : Optional.of(new GameResult(winner, GameResult.Reason.valueOf(reason)));
            if (result.isEmpty() && winner.isPresent()) {
                throw new IllegalArgumentException("Saved winner requires a result");
            }
            return new GameCheckpoint(setup, moves, result, clock);
        } catch (IllegalArgumentException | ArithmeticException invalid) {
            throw new IOException("Invalid game checkpoint: " + invalid.getMessage(), invalid);
        }
    }

    /**
     * Returns a required field, allowing fields to contain an empty string.
     *
     * @param fields parsed properties
     * @param name required entry
     * @return stored raw value
     */
    private static String field(Properties fields, String name) {
        String value = fields.getProperty(name);
        if (value == null) {
            throw new IllegalArgumentException("Missing " + name);
        }
        return value;
    }

    /**
     * Reads a duration encoded as a signed decimal count of nanoseconds.
     *
     * @param fields parsed properties
     * @param name duration entry
     * @return decoded duration
     */
    private static Duration duration(Properties fields, String name) {
        return Duration.ofNanos(Long.parseLong(field(fields, name)));
    }

    /**
     * Reads a side field which may be absent.
     *
     * @param value side name or empty string
     * @return optional side
     */
    private static Optional<Side> side(String value) {
        return value.isEmpty() ? Optional.empty() : Optional.of(Side.valueOf(value));
    }

    /**
     * Checks the spelling of a required flag.
     *
     * @param fields parsed properties
     * @param name flag entry
     * @return decoded flag
     */
    private static boolean flag(Properties fields, String name) {
        return switch (field(fields, name)) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException("Invalid flag " + name);
        };
    }
}
