package de.neitzel.nchess;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

import de.neitzel.chess.ChessRules;
import de.neitzel.chess.analysis.TacticalMotifs;
import de.neitzel.chess.analysis.TrainingGoals;
import de.neitzel.chess.notation.UciMove;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Checks the actual tactical lessons, not a mock answer provider. */
final class ExerciseTest {
    /** Test fixture. */
    ExerciseTest() {}

    /**
     * Checks geometry, forced defenses, two mates and the follow-up in the text.
     * @throws IOException on invalid exercise resources
     */
    @Tag("TACT-02")
    @Test
    void checksThemes() throws IOException {
        var entries = Exercise.load("tactics");
        assertEquals(6, entries.size());
        for (var entry : entries) {
            var plan = entry.card().plan();
            var position = plan.position();
            var choice = plan.choices().getFirst();
            var move = choice.move();
            var motifs = TacticalMotifs.explain(position, move).stream().map(TacticalMotifs.Evidence::kind).toList();
            var after = ChessRules.play(position, move);
            switch (entry.theme()) {
                case "Gabel" -> {
                    assertTrue(motifs.contains(TacticalMotifs.Kind.FORK));
                    UciMove.parseLegal(TrainingGoals.replay(after, choice.replies()), "c7a8");
                }
                case "Fesselung" -> assertTrue(motifs.contains(TacticalMotifs.Kind.PIN));
                case "Abzug" -> assertTrue(motifs.contains(TacticalMotifs.Kind.DISCOVERED_ATTACK));
                case "Ablenkung" -> {
                    assertEquals(choice.replies(), ChessRules.legalMoves(after));
                    UciMove.parseLegal(TrainingGoals.replay(after, choice.replies()), "b4d6");
                }
                case "Matt" -> {
                    assertEquals(2, plan.choices().size());
                    for (var mate : TrainingGoals.mates(position)) {
                        assertTrue(plan.assess(mate).choice().isPresent());
                    }
                }
                case "Abwehr" -> {
                    assertEquals(2, ChessRules.legalMoves(position).size());
                    var mistake = plan.assess(UciMove.parse("e2d1"));
                    assertEquals(UciMove.parse("a1d1"), mistake.refutation().orElseThrow());
                    assertTrue(TrainingGoals.mates(after).isEmpty());
                    UciMove.parseLegal(TrainingGoals.replay(after, choice.replies()), "g1f1");
                }
                default -> fail(entry.theme());
            }
        }
    }

    /**
     * A damaged answer list or illegal prefix must prevent opening the deck.
     * @throws IOException on missing fixture
     */
    @Test
    void rejectsBrokenMaterial() throws IOException {
        var data = new Properties();
        try (var in = getClass().getResourceAsStream("tactics/lesson.properties")) {
            data.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        data.setProperty("mate.choices", "f5f8|Nur ein Zug");
        assertThrows(IllegalArgumentException.class, () -> Exercise.validate("tactics", data));
        data.setProperty("fork.fen", "invalid");
        assertThrows(IllegalArgumentException.class, () -> Exercise.validate("tactics", data));
    }

    /**
     * Ensures suspended tasks remain out of rotation and history survives toggling.
     * @param dir isolated storage
     * @throws IOException on fixture failure
     */
    @Tag("TACT-01")
    @Test
    void localReview(@TempDir Path dir) throws IOException {
        var cards = Exercise.load("tactics").stream().map(Exercise::card).toList();
        var session = new TrainingSession(cards, dir.resolve("test"));
        var first = cards.getFirst();
        session.subset(List.of(first), first).play(UciMove.parse("b5a3"));
        assertTrue(session.needsReview(first));
        session.exclude(first, true);
        var reopened = new TrainingSession(cards, dir.resolve("test"));
        assertTrue(reopened.excluded(first));
        assertThrows(IllegalArgumentException.class, () -> reopened.subset(cards, first));
        reopened.exclude(first, false);
        assertTrue(reopened.needsReview(first));
        assertFalse(reopened.excluded(first));
    }
}
