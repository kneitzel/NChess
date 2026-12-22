package de.neitzel.nchess;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Properties;

import de.neitzel.chess.ChessRules;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Checks dates without depending on the machine time zone or a network. */
final class PracticePlanTest {
    /** Test fixture. */
    PracticePlanTest() {}

    /**
     * Sets a local clock across a winter midnight.
     * @param day day of December
     * @return fixed local clock
     */
    private static Clock day(int day) {
        return Clock.fixed(Instant.parse("2026-12-" + day + "T22:59:59Z"), ZoneId.of("Europe/Berlin"));
    }

    /** Early successes cannot multiply the interval. */
    @Tag("PROFILE-01")
    @Test
    void calendar() {
        var data = new Properties();
        for (int day : List.of(14, 14, 17, 24)) {
            new PracticePlan(data, day(day)).record("q", PracticePlan.Outcome.FREE);
        }
        assertEquals("2027-01-14", data.getProperty("q.due"));
        new PracticePlan(data, day(24)).record("q", PracticePlan.Outcome.MISS);
        assertEquals("2026-12-25", data.getProperty("q.due"));
        assertEquals("0", data.getProperty("q.stage"));
    }

    /**
     * Checks local midnight, help, first failure, identity, pauses and private file boundaries.
     * @param dir local files
     * @throws IOException on storage failure
     */
    @Tag("PROFILE-02")
    @Test
    void profile(@TempDir Path dir) throws IOException {
        var card = TrainingCard.italian().getFirst();
        var cards = List.of(card, card);
        var file = dir.resolve("italian.progress");
        var session = new TrainingSession(cards, file, day(14));
        assertEquals(1, session.due().size());
        session.hint();
        session.play(card.plan().choices().getFirst().move());
        assertTrue(session.status(card).startsWith("Mit Hilfe"));
        assertTrue(session.due().isEmpty());
        var next = new TrainingSession(cards, file, Clock.offset(day(14), java.time.Duration.ofSeconds(1)));
        assertEquals(1, next.due().size());
        next.exclude(card, true);
        assertTrue(next.due().isEmpty());
        next.exclude(card, false);
        var repeat = next.repeat(card);
        repeat.play(ChessRules.legalMoves(repeat.board()).stream()
                .filter(m -> card.plan().choices().stream().noneMatch(c -> c.move().equals(m))).findFirst().orElseThrow());
        assertEquals("Ziel verfehlt · 2026-12-16", repeat.status(card));
        var revision = new TrainingCard(card.id() + ".v2", card.plan(), card.hints(), card.example());
        var fixed = new TrainingCard(card.id(), card.plan(), List.of("Textkorrektur"), card.example());
        assertEquals(List.of(revision), new TrainingSession(List.of(fixed, revision), file, day(15)).due());
        Files.writeString(dir.resolve("other.pgn"), "private");
        var profile = new PracticeFiles(dir);
        var backup = profile.backup(dir);
        assertFalse(Files.exists(backup.resolve("other.pgn")));
        assertEquals(-1, Files.mismatch(file, backup.resolve("italian.progress")));
        assertEquals(24, profile.rows().size());
        profile.delete();
        assertTrue(Files.exists(backup.resolve("italian.progress")));
        assertTrue(Files.exists(dir.resolve("other.pgn")));
        assertFalse(Files.exists(file));
    }
}
