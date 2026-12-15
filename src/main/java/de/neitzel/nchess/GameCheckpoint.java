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
 * @param history reliable turn boundaries and replayable decisions
 */
record GameCheckpoint(GameSetup setup, List<Move> moves, Optional<GameResult> result, GameClock.Snapshot clock,
                      TurnHistory history) {

    /** Current small checkpoint schema. */
    private static final String SCHEMA = "2";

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
        fields.setProperty("floor", Integer.toString(history.floor()));
        fields.setProperty("starts", history.starts().stream().map(GameCheckpoint::encodeClock)
                .collect(Collectors.joining(" ")));
        fields.setProperty("redo", history.redo().stream().map(step -> encodeClock(step.clock()) + "/"
                + step.moves().stream().map(UciMove::format).collect(Collectors.joining(",")))
                .collect(Collectors.joining(" ")));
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
            String schema = field(fields, "schema");
            if (!SCHEMA.equals(schema) && !"1".equals(schema)) {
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
            var history = SCHEMA.equals(schema) ? decodeHistory(fields, control)
                    : TurnHistory.initial(moves.size(), clock);
            return new GameCheckpoint(setup, moves, result, clock, history);
        } catch (IllegalArgumentException | ArithmeticException invalid) {
            throw new IOException("Invalid game checkpoint: " + invalid.getMessage(), invalid);
        }
    }

    /**
     * Encodes a paused clock without a machine-specific time origin.
     *
     * @param value turn boundary or undo reading
     * @return active side and nanosecond balances
     */
    private static String encodeClock(GameClock.Snapshot value) {
        return value.active() + ":" + value.white().toNanos() + ":" + value.black().toNanos();
    }

    /**
     * Decodes the paused balances for a saved turn.
     *
     * @param text serialized side and balances
     * @param control common time control
     * @return stopped snapshot
     * @throws IllegalArgumentException for malformed values
     */
    private static GameClock.Snapshot decodeClock(String text, GameClock.Settings control) {
        String[] parts = text.split(":", -1);
        if (parts.length != 3) {
            throw new IllegalArgumentException("Invalid stored turn");
        }
        Side active = Side.valueOf(parts[0]);
        Duration white = Duration.ofNanos(Long.parseLong(parts[1]));
        Duration black = Duration.ofNanos(Long.parseLong(parts[2]));
        boolean expired = control.timed() && (active == Side.WHITE ? white : black).isZero();
        return new GameClock.Snapshot(control, active, white, black, false, expired);
    }

    /**
     * Reads the timeline without changing the open game. Session restore checks its legality.
     *
     * @param fields version two checkpoint
     * @param control common time control
     * @return recorded turn boundaries and future decisions
     * @throws IllegalArgumentException for malformed entries
     */
    private static TurnHistory decodeHistory(Properties fields, GameClock.Settings control) {
        var starts = Arrays.stream(field(fields, "starts").split(" ", -1))
                .map(text -> decodeClock(text, control)).toList();
        String future = field(fields, "redo");
        var steps = new java.util.ArrayList<TurnHistory.Step>();
        if (!future.isEmpty()) {
            for (String token : future.split(" ", -1)) {
                String[] pair = token.split("/", -1);
                if (pair.length != 2) {
                    throw new IllegalArgumentException("Invalid stored decision");
                }
                var moves = Arrays.stream(pair[1].split(",", -1)).map(UciMove::parse).toList();
                steps.add(new TurnHistory.Step(moves, decodeClock(pair[0], control)));
            }
        }
        return new TurnHistory(Integer.parseInt(field(fields, "floor")), starts, steps);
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
