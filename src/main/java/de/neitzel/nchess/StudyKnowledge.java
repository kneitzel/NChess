package de.neitzel.nchess;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import de.neitzel.chess.ChessRules;
import de.neitzel.chess.Move;
import de.neitzel.chess.PieceType;
import de.neitzel.chess.Position;
import de.neitzel.chess.Side;
import de.neitzel.chess.Square;
import de.neitzel.chess.endgame.ElementaryMate;
import de.neitzel.chess.endgame.PawnEndgame;
import de.neitzel.chess.endgame.RookEndgame;
import de.neitzel.chess.endgame.Syzygy;
import de.neitzel.chess.opening.OpeningBook;

/** Composes available book observations and endgame evidence for a study position. */
final class StudyKnowledge {

    /** Utility class. */
    private StudyKnowledge() {
    }

    /**
     * Inspects the selected path using independently sourced explanations.
     *
     * @param path known chronology of the selected node
     * @param book locally configured or illustrative index, if available
     * @param settings local tablebase configuration
     * @return opening observation and endgame learning options
     */
    static Findings inspect(List<Position> path, Optional<OpeningBook> book, AppSettings settings) {
        Position root = path.getLast();
        var indexes = new ArrayList<OpeningBook>();
        // The three old sample labels are already covered by the full dictionary.
        var dictionary = LocalBook.Bundled.NAMES.book();
        book.filter(value -> dictionary.isEmpty() || value != LocalBook.Bundled.EXAMPLES.book().orElse(null))
                .ifPresent(indexes::add);
        dictionary.ifPresent(indexes::add);
        var names = OpeningBook.match(path, indexes);
        var samples = book.flatMap(value -> value.lookup(root)).map(OpeningBook.Entry::candidates).orElse(List.of())
                .stream().filter(candidate -> ChessRules.isLegal(root, candidate.move())).toList();
        var lessons = new ArrayList<Lesson>();
        if (root.pieces().size() <= 7 && root.pieces().values().stream()
                .allMatch(piece -> piece.type() == PieceType.KING || piece.type() == PieceType.PAWN)) {
            var pawn = PawnEndgame.analyze(path, 3);
            for (var motif : pawn.motifs()) {
                lessons.add(new Lesson("Heuristik · " + pawnLabel(motif.kind()), motif.explanation(),
                        mark(motif.squares(), pawnLabel(motif.kind())), pawn.variation(), List.of()));
            }
        }
        RookEndgame.analyze(root).ifPresent(plan -> lessons.add(new Lesson(
                (plan.evidence().isPresent() ? "Geprüfte Stellung · " : "Heuristik · ")
                        + (plan.kind() == RookEndgame.Kind.LUCENA ? "Lucena und Brückenbau" : "Philidor und dritte Reihe"),
                plan.idea() + plan.evidence().map(evidence -> " · " + evidence.outcome()).orElse(""),
                mark(plan.keySquares(), "Schlüsselfeld"), plan.evidence().map(RookEndgame.Evidence::line).orElse(List.of()),
                List.of())));
        ElementaryMate.plan(root).ifPresent(plan -> lessons.add(new Lesson("Exakt · Elementare Mattführung",
                side(plan.winner()) + " setzt in " + plan.distance() + " Halbzügen matt.",
                Map.of(), plan.steps().stream().map(ElementaryMate.Step::move).toList(),
                plan.steps().stream().map(step -> step.reason().name() + " · " + step.remaining() + " Halbzüge").toList())));
        if (root.pieces().size() <= 7 && settings.fathom().isPresent() && settings.tables().isPresent()) {
            var source = new Syzygy(settings.fathom().orElseThrow(), settings.tables().orElseThrow(), Duration.ofSeconds(1));
            var probe = source.probe(root);
            if (probe.wdl().isPresent()) {
                lessons.add(new Lesson("Syzygy · " + probe.wdl().orElseThrow(),
                        side(root.sideToMove()) + " am Zug · DTZ " + probe.dtz().orElseThrow() + " Halbzüge · "
                        + settings.tables().orElseThrow(), Map.of(), probe.move().stream().toList(), List.of()));
            } else {
                lessons.add(new Lesson("Syzygy · nicht verfügbar", probe.status().name(), Map.of(), List.of(), List.of()));
            }
        }
        return new Findings(names, book.map(OpeningBook::metadata), samples, lessons);
    }

    /**
     * Creates text alternatives for related explanation squares.
     *
     * @param squares logical square coordinates
     * @param label readable motif
     * @return independently named squares
     */
    private static Map<Square, String> mark(List<Square> squares, String label) {
        var marks = new LinkedHashMap<Square, String>();
        squares.forEach(square -> marks.put(square, label));
        return Map.copyOf(marks);
    }

    /**
     * Names a pawn endgame teaching pattern.
     *
     * @param kind library motif
     * @return displayed topic
     */
    private static String pawnLabel(PawnEndgame.Kind kind) {
        return switch (kind) {
            case KING_ACTIVITY -> "Königsaktivität";
            case OPPOSITION -> "Opposition";
            case ZUGZWANG_PRESSURE -> "Zugzwang";
            case PASSED_PAWN -> "Freibauer";
            case KEY_SQUARES -> "Schlüsselfelder";
            case INSIDE_PAWN_SQUARE, OUTSIDE_PAWN_SQUARE, SQUARE_RULE_INCONCLUSIVE -> "Quadratregel";
        };
    }

    /**
     * Names a side for the desktop view.
     *
     * @param color chess side
     * @return localized name
     */
    private static String side(Side color) {
        return color == Side.WHITE ? "Weiß" : "Schwarz";
    }

    /**
     * An explainable position pattern or documented exact table result.
     *
     * @param title visible name with evidence type
     * @param explanation human-readable principle and source
     * @param squares marked logical squares
     * @param moves legal demonstration, when available
     * @param steps optional per-move motivation for the demonstration
     */
    record Lesson(String title, String explanation, Map<Square, String> squares, List<Move> moves, List<String> steps) {

        /**
         * Shows the concise name in a selection control.
         *
         * @return lesson label
         */
        @Override
        public String toString() {
            return title;
        }
    }

    /**
     * Separate observations and teaching evidence for a selected position.
     *
     * @param match aliases and distance to the last named node
     * @param source version and observation provenance
     * @param moves legal opening candidates with counts
     * @param lessons available endgame lessons
     */
    record Findings(Optional<OpeningBook.Match> match, Optional<OpeningBook.Metadata> source,
                    List<OpeningBook.Statistics> moves, List<Lesson> lessons) {

        /** Captures the available lessons as an immutable result. */
        Findings {
            lessons = List.copyOf(lessons);
        }
    }
}
