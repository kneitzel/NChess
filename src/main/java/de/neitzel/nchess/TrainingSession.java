package de.neitzel.nchess;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

import de.neitzel.chess.ChessRules;
import de.neitzel.chess.Move;
import de.neitzel.chess.Position;
import de.neitzel.chess.Side;
import de.neitzel.chess.notation.San;
import de.neitzel.chess.notation.UciMove;
import de.neitzel.chess.opening.Repertoire;

/** Owns a private exercise board and the persistent cursor for each learning side. */
final class TrainingSession {
    /** Validated course. */
    private final List<TrainingCard> cards;
    /** Local profile, never part of a study. */
    private final Path file;
    /** Durable facts, updated via atomic replacement. */
    private final Properties progress;
    /** Repetition dates for these cards. */
    private final PracticePlan schedule;
    /** Visible board for an attempt or independent continuation. */
    private Position board;
    /** Last explanation or hint. */
    private String feedback = "";
    /** Free play does not count towards attempts. */
    private boolean exploring;

    /**
     * Restores the selected exercise, refusing a damaged or unknown profile.
     * @param cards nonempty deck
     * @param file local state path
     * @throws IOException when the profile cannot be loaded
     */
    TrainingSession(List<TrainingCard> cards, Path file) throws IOException {
        this(cards, file, Clock.systemDefaultZone());
    }

    /**
     * Uses an explicit local time zone for deterministic day transitions.
     * @param cards checked exercises
     * @param file local state
     * @param clock source of calendar days
     * @throws IOException on invalid data
     */
    TrainingSession(List<TrainingCard> cards, Path file, Clock clock) throws IOException {
        this.cards = List.copyOf(cards);
        this.file = file.toAbsolutePath();
        this.progress = new Properties();
        this.schedule = new PracticePlan(progress, clock);
        try {
            if (Files.exists(file)) {
                try (var input = Files.newInputStream(file)) {
                    progress.load(input);
                }
                if (!"1".equals(progress.getProperty("format"))) {
                    throw new IOException("Unbekannte Version des Lernstands.");
                }
            }
            progress.setProperty("format", "1");
            for (var card : cards) {
                schedule.description(card.key());
                schedule.due(card.key());
                int stage = Integer.parseInt(progress.getProperty(card.key() + ".stage", "0"));
                if (stage < 0 || stage > 3) {
                    throw new IllegalArgumentException("Unbekannte Lernstufe");
                }
            }
            reset();
        } catch (RuntimeException invalid) {
            throw new IOException("Ungültiger Lernstand.", invalid);
        }
    }

    /**
     * Shares one profile across the picker and its modal sub-session.
     * @param parent deck owner
     * @param selected filtered subset
     */
    private TrainingSession(TrainingSession parent, List<TrainingCard> selected) {
        this.cards = List.copyOf(selected);
        this.file = parent.file;
        this.progress = parent.progress;
        this.schedule = parent.schedule;
    }

    /**
     * Opens a particular decision inside an active filter.
     * @param selected visible cards
     * @param start chosen card
     * @return session restricted to the filter
     * @throws IOException if the local cursor cannot be stored
     */
    TrainingSession subset(List<TrainingCard> selected, TrainingCard start) throws IOException {
        if (!selected.contains(start) || !cards.containsAll(selected) || selected.stream().anyMatch(this::excluded)) {
            throw new IllegalArgumentException("Unzulässige Auswahl");
        }
        var result = new TrainingSession(this, selected);
        var color = start.plan().position().sideToMove();
        progress.setProperty(color.name(), start.key());
        result.select(color);
        return result;
    }

    /**
     * Finds overdue and new tasks once per key, respecting pauses.
     * @return eligible decisions in course order
     */
    List<TrainingCard> due() {
        var unique = new java.util.LinkedHashMap<String, TrainingCard>();
        for (var card : cards) {
            if (!excluded(card) && !schedule.due(card.key()).isAfter(LocalDate.now(schedule.clock()))) {
                unique.putIfAbsent(card.key(), card);
            }
        }
        return List.copyOf(unique.values());
    }

    /**
     * Shows the last scheduled outcome.
     * @param card decision
     * @return status with next date
     */
    String status(TrainingCard card) {
        return schedule.description(card.key());
    }

    /**
     * Starts a fresh due attempt without treating a replay as a fresh score.
     * @param card selected decision
     * @return isolated one-card exercise
     * @throws IOException on write failure
     */
    TrainingSession repeat(TrainingCard card) throws IOException {
        if (!due().contains(card)) {
            throw new IllegalArgumentException("Aufgabe nicht fällig.");
        }
        var result = subset(List.of(card), card);
        result.next();
        return result;
    }

    /**
     * Reports locally requested exclusions.
     * @param task question to check
     * @return whether the task is suspended
     */
    boolean excluded(TrainingCard task) {
        return progress.containsKey(task.key() + ".excluded");
    }

    /**
     * Records a reversible exclusion without deleting history.
     * @param task selected question
     * @param suspend whether to hide it from practice
     * @throws IOException if the file cannot be updated
     */
    void exclude(TrainingCard task, boolean suspend) throws IOException {
        var key = task.key() + ".excluded";
        boolean previous = excluded(task);
        if (suspend) {
            progress.setProperty(key, "true");
        } else {
            progress.remove(key);
        }
        try {
            save();
        } catch (IOException failure) {
            if (previous) {
                progress.setProperty(key, "true");
            } else {
                progress.remove(key);
            }
            throw failure;
        }
    }

    /**
     * Identifies decisions where help was used or the goal was missed.
     * @param task candidate
     * @return whether practice was requested by prior attempts
     */
    boolean needsReview(TrainingCard task) {
        return progress.containsKey(task.key() + ".review");
    }

    /**
     * Retrieves the active side, falling back when this deck has only one color.
     * @return learner color
     */
    Side side() {
        var saved = Side.valueOf(progress.getProperty("side", "WHITE"));
        return deck(saved).isEmpty() ? cards.getFirst().plan().position().sideToMove() : saved;
    }

    /**
     * Selects cards for a given side.
     * @param side learner
     * @return matching subset in course order
     */
    List<TrainingCard> deck(Side side) {
        return cards.stream().filter(c -> c.plan().position().sideToMove() == side).toList();
    }

    /**
     * Finds the selected lesson even after a reorder.
     * @return active question
     */
    TrainingCard card() {
        var side = side();
        var options = deck(side);
        return options.stream().filter(c -> c.key().equals(progress.getProperty(side.name())))
                .findFirst().orElse(options.getFirst());
    }

    /**
     * Reads the visible board.
     * @return current exercise position
     */
    Position board() { return board; }

    /**
     * Reads the most recent response.
     * @return text appropriate to the current step
     */
    String feedback() { return feedback; }

    /**
     * Checks the current input mode.
     * @return whether the learner is playing both sides freely
     */
    boolean exploring() { return exploring; }

    /**
     * Restores the first attempted move from its UCI code.
     * @return first attempted move for this round, if present
     */
    Optional<Move> first() {
        return Optional.ofNullable(progress.getProperty(card().key() + ".first"))
                .map(s -> UciMove.parseLegal(card().plan().position(), s));
    }

    /**
     * Reads the current hint level.
     * @return number of hints used this round
     */
    int hints() {
        return Integer.parseInt(progress.getProperty(card().key() + ".hints", "0"));
    }

    /**
     * Returns to the exercise without discarding the first attempt.
     */
    void reset() {
        exploring = false;
        board = card().plan().position();
        feedback = hints() == 0 ? "" : card().hints().get(hints() - 1);
        first().ifPresent(m -> feedback = "Erstversuch " + label(board, m) + ". " + feedback);
    }

    /**
     * Changes the learner color and resumes its own cursor.
     * @param side selected learner
     * @throws IOException on write failure
     */
    void select(Side side) throws IOException {
        if (deck(side).isEmpty()) {
            throw new IllegalArgumentException("Keine Aufgabe für diese Seite.");
        }
        progress.setProperty("side", side.name());
        reset();
        save();
    }

    /**
     * Advances through the opponent replies and starts a fresh attempt.
     * @throws IOException on write failure
     */
    void next() throws IOException {
        var list = deck(side());
        var next = list.get((list.indexOf(card()) + 1) % list.size());
        progress.setProperty(side().name(), next.key());
        progress.remove(next.key() + ".first");
        progress.remove(next.key() + ".hints");
        reset();
        save();
    }

    /**
     * Reveals one prompt while preserving the original attempt.
     * @throws IOException on write failure
     */
    void hint() throws IOException {
        if (hints() == 0 && first().isEmpty()) {
            schedule.record(card().key(), PracticePlan.Outcome.HELP);
        }
        int count = Math.min(hints() + 1, card().hints().size());
        progress.setProperty(card().key() + ".hints", Integer.toString(count));
        feedback = card().hints().get(count - 1);
        progress.setProperty(card().key() + ".review", "hint");
        save();
    }

    /** Starts an independent continuation on the position currently visible. */
    void explore() {
        exploring = true;
        feedback = "Freies Spiel für beide Seiten. Die Aufgabe bleibt erhalten.";
    }

    /**
     * Formats one legal move for the German lesson.
     * @param p origin
     * @param move legal move
     * @return German notation
     */
    private static String label(Position p, Move move) {
        return PieceNotation.GERMAN.display(San.format(p, move));
    }

    /**
     * Tries a legal move, then shows the first authored reply or the verified refutation.
     * @param move learner input on the displayed board
     * @throws IOException on write failure
     */
    void play(Move move) throws IOException {
        var after = ChessRules.play(board, move);
        if (exploring) {
            board = after;
            return;
        }
        var task = card();
        if (!board.equals(task.plan().position())) {
            throw new IllegalStateException("Zuerst die Aufgabe neu beginnen.");
        }
        var result = task.plan().assess(move);
        if (hints() == 0 && first().isEmpty()) {
            schedule.record(task.key(), result.choice().isPresent() ? PracticePlan.Outcome.FREE : PracticePlan.Outcome.MISS);
        }
        progress.putIfAbsent(task.key() + ".first", UciMove.format(move));
        if (result.choice().isEmpty()) {
            progress.setProperty(task.key() + ".review", "miss");
        }
        var example = task.example().filter(c -> c.move().equals(move));
        var line = result.choice().or(() -> example);
        String explanation = switch (result.kind()) {
            case MAIN -> "Passend. ";
            case ALTERNATIVE -> "Auch möglich. ";
            case UNREVIEWED -> example.isPresent() ? "Eine mögliche Fortsetzung. " : "Dieser Zug ist ungeprüft. ";
            case ERROR -> "Dieser Zug erlaubt sofortiges Matt. ";
        };
        var reply = result.refutation().or(() -> line.flatMap(c -> c.replies().stream().findFirst()));
        feedback = label(board, move) + reply.map(r -> " " + label(after, r)).orElse("") + " · "
                + explanation + line.map(Repertoire.Choice::explanation).orElse("");
        board = reply.map(r -> ChessRules.play(after, r)).orElse(after);
        save();
    }

    /**
     * Checks whether board input is possible.
     * @return whether another learner move is expected
     */
    boolean ready() {
        return exploring ? !ChessRules.legalMoves(board).isEmpty() : board.equals(card().plan().position());
    }

    /**
     * Writes a complete sibling before replacing the previous profile.
     * @throws IOException if the old file cannot be safely replaced
     */
    private void save() throws IOException {
        Files.createDirectories(file.getParent());
        var temp = Files.createTempFile(file.getParent(), "training-", ".tmp");
        try {
            try (var out = Files.newOutputStream(temp)) {
                progress.store(out, "NChess local progress");
            }
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
