package de.neitzel.nchess;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import de.neitzel.chess.ChessRules;
import de.neitzel.chess.Side;
import de.neitzel.chess.notation.UciMove;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Covers lesson rotation, branching and restart outside JavaFX. */
final class TrainingSessionTest {
    /** Creates the fixture. */
    TrainingSessionTest() {}

    /**
     * Exercises every choice and its authored response for both colors.
     * @param dir isolated storage
     * @throws IOException on profile or lesson failure
     */
    @Tag("ITAL-01")
    @Test
    void allDecisions(@TempDir Path dir) throws IOException {
        var cards = TrainingCard.italian();
        var file = dir.resolve("test");
        var session = new TrainingSession(cards, file);
        for (var side : Side.values()) {
            session.select(side);
            assertEquals(3, session.deck(side).size());
            for (var card : session.deck(side)) {
                assertEquals(card.key(), session.card().key());
                assertEquals("", session.feedback());
                for (var choice : card.plan().choices()) {
                    session.reset();
                    var expected = ChessRules.play(session.board(), choice.move());
                    session.play(choice.move());
                    if (!choice.replies().isEmpty()) {
                        expected = ChessRules.play(expected, choice.replies().getFirst());
                    }
                    assertEquals(expected, session.board());
                    assertFalse(session.ready());
                }
                session.next();
            }
        }
        assertEquals(Side.BLACK, new TrainingSession(cards, file).side());
    }

    /**
     * An explored deviation must not replace the first attempt or award a false verdict.
     * @param dir isolated storage
     * @throws IOException on profile or lesson failure
     */
    @Tag("ITAL-02")
    @Test
    void resumes(@TempDir Path dir) throws IOException {
        var file = dir.resolve("test");
        var cards = TrainingCard.italian();
        var session = new TrainingSession(cards, file);
        session.next();
        session.next();
        session.hint();
        session.hint();
        var first = UciMove.parse("f3e5");
        session.play(first);
        assertTrue(session.feedback().contains("Dg5"));
        assertFalse(session.feedback().contains("Fehler"));
        session.explore();
        session.play(UciMove.parse("e5f3"));
        session.reset();
        session.play(UciMove.parse("c2c3"));
        var resumed = new TrainingSession(cards, file);
        assertEquals(first, resumed.first().orElseThrow());
        assertEquals(2, resumed.hints());
        assertEquals(cards.get(2).key(), resumed.card().key());
        assertTrue(resumed.ready());
        Files.writeString(file, "format=99");
        assertThrows(IOException.class, () -> new TrainingSession(cards, file));
        assertEquals("format=99", Files.readString(file));
    }
}
