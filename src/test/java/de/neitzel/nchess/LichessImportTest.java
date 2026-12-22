package de.neitzel.nchess;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import de.neitzel.chess.study.GameArchive;
import de.neitzel.chess.study.GameDocument;
import de.neitzel.chess.study.NodeAnnotations;
import de.neitzel.chess.study.Pgn;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Offline fixtures only. No account data or provider responses. */
final class LichessImportTest {
    /** Synthetic PGN with removable text. */
    private static final String PGN = """
            [Site "https://lichess.org/Synth001"]
            [White "ExampleTest"]
            [Black "OpponentTest"]
            [Variant "Standard"]
            [Result "1-0"]

            1. e4 {remote note} e5 2. Bc4 Nc6 3. Qh5 d6 4. Qxf7# 1-0
            """;
    /** Fixed time source. */
    private static final Clock NOW = Clock.fixed(Instant.parse("2026-12-14T12:00:00Z"), ZoneOffset.UTC);
    /** Requested day. */
    private static final LichessImport.Page PAGE = new LichessImport.Page("ExampleTest", LocalDate.now(NOW), -1);

    /** Test fixture. */
    LichessImportTest() {}

    /**
     * Simulates a local response body.
     * @param status HTTP status
     * @param retry optional retry header
     * @param body synthetic response
     * @return isolated test response
     */
    private static LichessImport.Response response(int status, String retry, String body) {
        return new LichessImport.Response(status, retry, new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)), () -> {});
    }

    /**
     * Skips unrelated, ongoing and nonstandard games, preserves prior annotations across overlaps.
     * @param dir isolated storage
     * @throws Exception on test failure
     */
    @Test
    void profiles(@TempDir Path dir) throws Exception {
        var count = new AtomicInteger();
        var importer = new LichessImport(dir, NOW, uri -> {
            count.incrementAndGet();
            assertEquals("lichess.org", uri.getHost());
            assertTrue(uri.getQuery().contains("ongoing=false"));
            return response(200, "", PGN + PGN.replace("1-0", "*") + PGN.replace("Standard", "Atomic")
                    + PGN.replace("ExampleTest", "OtherTest"));
        });
        importer.fetch(PAGE, false, () -> false);
        assertEquals(0, count.get());
        assertTrue(importer.fetch(PAGE, true, () -> false).contains("3 ausgeschlossen"));
        var archive = new GameArchive(dir.resolve("archive"));
        var game = archive.open(archive.rebuild().entries().getFirst().id());
        var tree = game.tree();
        assertFalse(Pgn.format(tree).contains("remote note"));
        assertFalse(Pgn.format(tree).contains("Test"));
        tree.annotate(0, new NodeAnnotations(List.of(), List.of("local note"), List.of()));
        archive.save(new GameDocument(game.id(), tree, 0, game.played(), game.analysis()));
        var other = new LichessImport.Page(PAGE.user(), PAGE.day().minusDays(1), 23);
        assertNotEquals(PAGE.uri(), other.uri());
        assertTrue(importer.fetch(other, true, () -> false).contains("1 bereits"));
        assertTrue(Pgn.format(archive.open(game.id()).tree()).contains("local note"));
        assertThrows(IllegalArgumentException.class, () -> new LichessImport.Page("a?token=x", PAGE.day(), 0));
    }

    /**
     * Backoff applies across restarts. No scheduled retry runs.
     * @param dir isolated storage
     * @throws Exception on test failure
     */
    @Tag("ARCH-02")
    @Test
    void delay(@TempDir Path dir) throws Exception {
        var wait = new LichessImport(dir, NOW, uri -> response(429, "95", ""));
        assertTrue(wait.fetch(PAGE, true, () -> false).contains("12:01:35"));
        var tooEarly = new LichessImport(dir, Clock.offset(NOW, Duration.ofSeconds(94)), uri -> fail());
        assertTrue(tooEarly.fetch(PAGE, true, () -> false).contains("Wartefrist"));
        var ready = new LichessImport(dir, Clock.offset(NOW, Duration.ofSeconds(95)), uri -> response(200, "", PGN));
        assertTrue(ready.fetch(PAGE, true, () -> false).contains("1 neu"));
    }

    /**
     * Tests a delayed cancellation, a disconnected page and a clean restart.
     * @param dir isolated storage
     * @throws Exception on test failure
     */
    @Tag("ARCH-01")
    @Test
    void interruption(@TempDir Path dir) throws Exception {
        var late = new LichessImport(dir, NOW, uri -> response(200, "", PGN));
        var checks = new AtomicInteger();
        assertThrows(InterruptedException.class, () -> late.fetch(PAGE, true, () -> checks.incrementAndGet() == 2));
        var broken = new LichessImport(dir, NOW, uri -> response(200, "", PGN + "[Site"));
        assertThrows(IOException.class, () -> broken.fetch(PAGE, true, () -> false));
        assertTrue(new GameArchive(dir.resolve("archive")).rebuild().entries().isEmpty());
        assertTrue(late.fetch(PAGE, true, () -> false).contains("1 neu"));
    }
}
