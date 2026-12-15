package de.neitzel.nchess;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;

import de.neitzel.chess.ChessRules;
import de.neitzel.chess.Move;
import de.neitzel.chess.Position;
import de.neitzel.chess.Side;
import de.neitzel.chess.analysis.DecisionReview;
import de.neitzel.chess.analysis.MoveAnalysis;
import de.neitzel.chess.notation.Fen;
import de.neitzel.chess.notation.San;
import de.neitzel.chess.notation.UciMove;
import de.neitzel.chess.opening.Repertoire.Choice;
import de.neitzel.chess.opening.Repertoire.Plan;
import de.neitzel.chess.opening.Repertoire.Route;
import de.neitzel.chess.study.VariationTree;

/** Local, explicitly selected decisions. Never serializes a game, headers or annotations. */
final class PersonalReview {
    /** Utility class. */
    private PersonalReview() {}

    /**
     * Collects the played main line only, at positions before the learner's moves.
     * @param tree independent final game copy
     * @param side learner
     * @param turns original clock evidence when available
     * @return selectable decisions
     */
    static List<Point> points(VariationTree tree, Side side, Optional<TurnHistory> turns) {
        if (!Set.of("1-0", "0-1", "1/2-1/2").contains(tree.tags().getOrDefault("Result", "*"))) {
            return List.of();
        }
        var result = new ArrayList<Point>();
        var node = tree.node(VariationTree.ROOT);
        int ply = 0;
        while (!node.children().isEmpty()) {
            var next = tree.node(node.children().getFirst());
            if (node.position().sideToMove() == side) {
                int index = ply;
                var spent = turns.filter(h -> index >= h.floor() && h.at(index).settings().timed())
                        .map(h -> h.at(index).remaining(side).plus(h.at(index).settings().increment())
                                .minus(h.at(index + 1).remaining(side)));
                result.add(new Point(tree, node.id(), next.move().orElseThrow(), index, spent));
            }
            node = next;
            ply++;
        }
        return List.copyOf(result);
    }

    /**
     * A main-line decision before the recorded move.
     * @param tree immutable for the duration of this dialog
     * @param node decision node
     * @param played actual move
     * @param ply completed half-moves
     * @param spent reliable elapsed time
     */
    record Point(VariationTree tree, long node, Move played, int ply, Optional<Duration> spent) {
        /**
         * Returns the board before the original decision.
         * @return root of the local search
         */
        Position board() { return tree.node(node).position(); }

        @Override public String toString() {
            return "Halbzug " + (ply + 1) + spent.map(d -> " · " + d.toMillis() + " ms").orElse(" · Zeit unbekannt");
        }
    }

    /**
     * Frozen input captured before search starts.
     * @param point selected decision
     * @param idea learner's candidate
     * @param note private marker
     */
    record Pick(Point point, Move idea, String note) {
        /** Rejects illegal guesses and oversized notes. */
        Pick {
            ChessRules.play(point.board(), idea);
            if (note.length() > 200) {
                throw new IllegalArgumentException("Höchstens 200 Zeichen pro Markierung.");
            }
        }

        @Override public String toString() {
            return point + " · " + San.format(point.board(), idea) + " · " + note;
        }
    }

    /**
     * Analyzes a bounded selection without touching either profile or study.
     * @param picks one to three distinct decisions
     * @param stop interruption signal
     * @return new private records
     */
    static List<Entry> analyze(List<Pick> picks, BooleanSupplier stop) {
        if (picks.isEmpty() || picks.size() > 3 || picks.stream().map(Pick::point).distinct().count() != picks.size()) {
            throw new IllegalArgumentException("Ein bis drei verschiedene Entscheidungen auswählen.");
        }
        var results = new ArrayList<Entry>();
        for (var pick : picks) {
            var point = pick.point();
            var root = point.board();
            var review = DecisionReview.analyze(point.tree().positionHistory(point.node()), point.played(), pick.idea(), stop);
            var played = review.report().played().orElseThrow();
            var candidate = review.report().ranked().stream().filter(c -> c.move().equals(pick.idea())).findFirst().orElseThrow();
            var answer = review.answers().getFirst();
            String evidence = switch (review.goal()) {
                case MATE -> "Sofortiges Matt möglich.";
                case DEFEND -> "Vermeidbares Matt im nächsten Zug.";
                case COMPARE -> "Suchvorschlag bei gleicher Tiefe. Andere Züge bleiben offen.";
                case UNCLEAR -> "Befund unklar. Wiederhole deine Idee ohne Wertung.";
            };
            var reply = review.refutation().map(m -> " Antwort "
                    + San.format(ChessRules.play(root, point.played()), m) + ".").orElse("");
            var text = point + " · " + pick.note() + "\nGespielt " + line(root, played) + reply
                    + "\nEigene Idee " + line(root, candidate) + "\n" + evidence + " Beispiel " + San.format(root, answer);
            results.add(new Entry(root, review.goal(), review.answers(), text, review.refutation().isPresent()
                    && review.goal() != DecisionReview.Goal.UNCLEAR));
        }
        return List.copyOf(results);
    }

    /**
     * Includes an actual legal reply and depth, never an inferred score after interruption.
     * @param root original decision
     * @param candidate searched move
     * @return short SAN evidence
     */
    private static String line(Position root, MoveAnalysis.Candidate candidate) {
        var label = San.format(root, candidate.move());
        return label + candidate.line().map(l -> {
            String reply = l.variation().size() > 1
                    ? " " + San.format(ChessRules.play(root, candidate.move()), l.variation().get(1)) : "";
            return reply + " (Tiefe " + l.depth() + ", " + candidate.stopReason() + ")";
        }).orElse(" (ohne vollständige Tiefe)");
    }

    /**
     * Private training record.
     * @param root exact FEN
     * @param goal scope of the comparison
     * @param answers validated alternatives
     * @param evidence personal marker, timing and finding
     * @param mistake verified avoidable immediate loss
     */
    record Entry(Position root, DecisionReview.Goal goal, List<Move> answers, String evidence, boolean mistake) {
        /** Freezes answer order. */
        Entry { answers = List.copyOf(answers); }

        /**
         * Revalidates all saved answers and uses a stable key across games.
         * @return independent private question
         */
        TrainingCard card() {
            var question = switch (goal) {
                case MATE -> "Setze in einem Zug matt.";
                case DEFEND -> "Verhindere das sofortige Matt.";
                case COMPARE -> "Erinnere dich an den lokalen Suchvorschlag.";
                case UNCLEAR -> "Rekonstruiere deine Idee. Der Befund war unklar.";
            };
            var choices = answers.stream().map(m -> new Choice(m, evidence, List.of())).toList();
            var plan = new Plan(List.of(new Route(root, List.of(), "")), question, choices);
            return new TrainingCard("personal.1." + goal, plan,
                    List.of("Prüfe zuerst die gegnerischen Schachgebote.", evidence), Optional.empty());
        }
    }

    /**
     * Reads private exercises, rejecting damaged data before allowing any append.
     * @param file local data
     * @return chronological findings
     * @throws IOException on invalid format or read failure
     */
    static List<Entry> load(Path file) throws IOException {
        if (!Files.exists(file)) {
            return List.of();
        }
        var data = new Properties();
        try (var stream = Files.newInputStream(file)) {
            data.load(stream);
            int count = Integer.parseInt(data.getProperty("count"));
            if (!"1".equals(data.getProperty("format")) || count < 0 || data.size() != 2L + 5L * count) {
                throw new IOException("Unbekanntes Profil.");
            }
            var entries = new ArrayList<Entry>();
            for (int i = 0; i < count; i++) {
                var root = Fen.parse(data.getProperty(i + ".fen"));
                var answers = List.of(data.getProperty(i + ".answers").split(" ")).stream()
                        .map(s -> UciMove.parseLegal(root, s)).toList();
                var entry = new Entry(root, DecisionReview.Goal.valueOf(data.getProperty(i + ".goal")), answers,
                        data.getProperty(i + ".note"), Boolean.parseBoolean(data.getProperty(i + ".error")));
                entry.card();
                entries.add(entry);
            }
            return List.copyOf(entries);
        } catch (RuntimeException invalid) {
            throw new IOException("Beschädigtes Übungsprofil.", invalid);
        }
    }

    /**
     * Preserves each occurrence and replaces the file only after validation.
     * @param file local private exercise file
     * @param additions analyzed entries
     * @throws IOException on damaged input or failed atomic write
     */
    static void append(Path file, List<Entry> additions) throws IOException {
        var all = new ArrayList<>(load(file));
        all.addAll(additions);
        var data = new Properties();
        data.setProperty("format", "1");
        data.setProperty("count", Integer.toString(all.size()));
        for (int i = 0; i < all.size(); i++) {
            var entry = all.get(i);
            entry.card();
            data.setProperty(i + ".fen", Fen.format(entry.root()));
            data.setProperty(i + ".answers", entry.answers().stream().map(UciMove::format).collect(Collectors.joining(" ")));
            data.setProperty(i + ".goal", entry.goal().name());
            data.setProperty(i + ".note", entry.evidence());
            data.setProperty(i + ".error", Boolean.toString(entry.mistake()));
        }
        Files.createDirectories(file.toAbsolutePath().getParent());
        var temp = Files.createTempFile(file.toAbsolutePath().getParent(), "personal-", ".tmp");
        try {
            try (var out = Files.newOutputStream(temp)) {
                data.store(out, "NChess private exercises");
            }
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    /**
     * Combines repeated decisions while showing earlier confirmed losses.
     * @param entries chronological records
     * @return one exercise per learning key
     */
    static List<Exercise> exercises(List<Entry> entries) {
        var latest = new LinkedHashMap<String, Entry>();
        var mistakes = new LinkedHashMap<String, Integer>();
        for (var entry : entries) {
            var key = entry.card().key();
            latest.put(key, entry);
            if (entry.mistake()) {
                mistakes.merge(key, 1, Integer::sum);
            }
        }
        return latest.entrySet().stream().map(pair -> new Exercise("Eigene Partie",
                mistakes.getOrDefault(pair.getKey(), 0) + " Mattfehler", pair.getValue().card())).toList();
    }
}
