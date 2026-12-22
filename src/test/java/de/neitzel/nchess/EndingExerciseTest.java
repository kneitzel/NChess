package de.neitzel.nchess;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Properties;

import de.neitzel.chess.ChessRules;
import de.neitzel.chess.Side;
import de.neitzel.chess.endgame.PawnEndgame;
import de.neitzel.chess.endgame.RookEndgame;
import de.neitzel.chess.notation.Fen;
import de.neitzel.chess.notation.UciMove;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Checks both orientations and the limits of exact results. */
final class EndingExerciseTest {
    /** Creates the fixture. */
    EndingExerciseTest() {}

    /**
     * Replays every reviewed decision and follow-up for both colors.
     * @throws IOException on invalid lesson
     */
    @Tag("END-01")
    @Test
    void allExercises() throws IOException {
        var entries = Exercise.load("endings");
        assertEquals(12, entries.size());
        for (var side : Side.values()) {
            assertEquals(6, entries.stream().filter(e -> e.card().plan().position().sideToMove() == side).count());
        }
        for (var entry : entries) {
            var plan = entry.card().plan();
            var route = plan.routes().getFirst();
            var choice = plan.choices().getFirst();
            var after = ChessRules.play(plan.position(), choice.move());
            var white = plan.position().sideToMove() == Side.WHITE;
            switch (entry.theme()) {
                case "Lucena", "Philidor" -> {
                    var proof = RookEndgame.analyze(route.start()).orElseThrow().evidence().orElseThrow();
                    int offset = route.moves().size();
                    assertEquals(proof.line().get(offset), choice.move());
                    assertEquals(proof.line().get(offset + 1), choice.replies().getFirst());
                }
                case "Turmmatt", "Damenmatt" -> {
                    assertTrue(ChessRules.isInCheck(after, after.sideToMove()));
                    assertTrue(ChessRules.legalMoves(after).isEmpty());
                }
                case "Opposition" -> assertTrue(PawnEndgame.analyze(List.of(after), 1).motifs().stream()
                        .anyMatch(m -> m.kind() == PawnEndgame.Kind.OPPOSITION && m.side() == plan.position().sideToMove()));
                case "Bauernrennen" -> {
                    var before = ChessRules.play(after, choice.replies().getFirst());
                    var promoted = ChessRules.play(before, UciMove.parse(white ? "a7a8q" : "a2a1q"));
                    assertTrue(ChessRules.isInCheck(promoted, promoted.sideToMove()));
                }
                default -> fail(entry.theme());
            }
        }
    }

    /**
     * A shifted rook invalidates the outcome. The half-move boundary is exact.
     * @throws IOException on fixture failure
     */
    @Tag("END-02")
    @Test
    void limits() throws IOException {
        var data = new Properties();
        try (var in = getClass().getResourceAsStream("endings/lesson.properties")) {
            data.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        data.setProperty("philidor.fen", "5k2/4R3/1r6/5PK1/8/8/8/8 w - - 0 1");
        assertThrows(IllegalArgumentException.class, () -> Exercise.validate("endings", data));
        String start = "7k/8/6K1/8/8/8/2R5/8 w - - ";
        assertFalse(TrainerPane.clock(Fen.parse(start + "99 60")).contains("beanspruchbar"));
        assertTrue(TrainerPane.clock(Fen.parse(start + "100 60")).contains("beanspruchbar"));
        assertTrue(TrainerPane.clock(Fen.parse(start + "150 90")).contains("beendet"));
    }
}
