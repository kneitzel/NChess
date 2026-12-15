package de.neitzel.nchess;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.OptionalInt;

import de.neitzel.chess.ChessRules;
import de.neitzel.chess.Move;
import de.neitzel.chess.Position;
import de.neitzel.chess.Side;
import de.neitzel.chess.analysis.MoveAnalysis;
import de.neitzel.chess.evaluation.EvaluationFeature;
import de.neitzel.chess.notation.San;
import de.neitzel.chess.search.SearchResult;

/** Formats structured engine results, retaining score perspective and certainty. */
final class AnalysisText {

    /** Utility class. */
    private AnalysisText() {
    }

    /**
     * Formats a score from the search root's perspective.
     *
     * @param score ordinary centipawn or signed mate distance
     * @param bound exact value or search bound
     * @return localized score with units and a bound marker when needed
     */
    static String score(MoveAnalysis.Score score, SearchResult.Bound bound) {
        String prefix = switch (bound) {
            case EXACT -> "";
            case LOWER -> "≥ ";
            case UPPER -> "≤ ";
        };
        return prefix + switch (score) {
            case MoveAnalysis.Centipawns(var points) -> String.format(Locale.GERMAN, "%+d cp", points);
            case MoveAnalysis.Mate(var plies) -> plies >= 0 ? "Matt in " + ((Math.abs(plies) + 1) / 2)
                    : "Wird matt in " + ((Math.abs(plies) + 1) / 2);
        };
    }

    /**
     * Calculates the played move's score loss when both values are comparable.
     *
     * @param report engine comparison with a separately evaluated played move
     * @return nonnegative centipawn loss, empty for inconsistent or inexact scores
     */
    static OptionalInt loss(MoveAnalysis.Report report) {
        var best = report.ranked().stream().findFirst().flatMap(MoveAnalysis.Candidate::line);
        var played = report.played().flatMap(MoveAnalysis.Candidate::line);
        if (best.isEmpty() || played.isEmpty()) {
            return OptionalInt.empty();
        }
        var a = best.orElseThrow();
        var b = played.orElseThrow();
        if (a.depth() != b.depth() || a.bound() != SearchResult.Bound.EXACT || b.bound() != SearchResult.Bound.EXACT
                || !(a.score() instanceof MoveAnalysis.Centipawns(int first))
                || !(b.score() instanceof MoveAnalysis.Centipawns(int playedScore))) {
            return OptionalInt.empty();
        }
        return OptionalInt.of((int) Math.clamp((long) first - playedScore, 0, Integer.MAX_VALUE));
    }

    /**
     * Gives a plot value from White's perspective.
     *
     * @param owner root side for the reported score
     * @param score raw engine score
     * @return pawns, with mating scores placed at the edge of the chart
     */
    static double chart(Side owner, MoveAnalysis.Score score) {
        double value = switch (score) {
            case MoveAnalysis.Centipawns(var points) -> Math.clamp(points / 100.0, -10.0, 10.0);
            case MoveAnalysis.Mate(var plies) -> plies > 0 ? 11 : -11;
        };
        return owner == Side.WHITE ? value : -value;
    }

    /**
     * Formats a legal continuation in numbered SAN.
     *
     * @param root position before the first move
     * @param initials selected display initials
     * @param moves chronological candidate moves
     * @return formatted line
     */
    static String variation(Position root, List<Move> moves, PieceNotation initials) {
        var notation = new ArrayList<String>();
        Position position = root;
        for (Move move : moves) {
            if (position.sideToMove() == Side.WHITE || notation.isEmpty()) {
                notation.add(position.fullmoveNumber() + (position.sideToMove() == Side.WHITE ? "." : "..."));
            }
            notation.add(initials.display(San.format(position, move)));
            position = ChessRules.play(position, move);
        }
        return String.join(" ", notation);
    }

    /**
     * Names a reported scoring term.
     *
     * @param feature engine feature identifier
     * @return German feature name
     */
    static String feature(EvaluationFeature feature) {
        return switch (feature) {
            case MATERIAL -> "Material";
            case PIECE_SQUARE -> "Figurenfelder";
            case MOBILITY -> "Beweglichkeit";
            case DEVELOPMENT -> "Entwicklung";
            case CENTER_CONTROL -> "Zentrum";
            case ROOK_FILE -> "Turmlinien";
            case BISHOP_PAIR -> "Läuferpaar";
            case KING_ATTACK -> "Königsangriff";
            case PAWN_SHIELD -> "Bauernschild";
            case ISOLATED_PAWN -> "Isolierte Bauern";
            case DOUBLED_PAWN -> "Doppelbauern";
            case PASSED_PAWN -> "Freibauern";
        };
    }
}
