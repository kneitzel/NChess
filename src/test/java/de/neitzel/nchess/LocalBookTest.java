package de.neitzel.nchess;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import de.neitzel.chess.ChessRules;
import de.neitzel.chess.Position;
import de.neitzel.chess.notation.UciMove;
import de.neitzel.chess.opening.OpeningBook;
import de.neitzel.chess.opening.OpeningBookFiles;
import de.neitzel.chess.opening.TeachingOpenings;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Offline checks with invented results and user-owned temporary files. */
final class LocalBookTest {
    /** Constructs the test suite. */
    LocalBookTest() {
    }

    /** Verifies the pinned dictionary independently of any statistical data. */
    @Tag("BOOK-01")
    @Test
    void distinguishesAnExactNameFromAnEarlierOrMissingName() {
        var index = LocalBook.Bundled.NAMES.book().orElseThrow();
        assertEquals(3865, index.size());
        var path = new ArrayList<>(List.of(Position.initial()));
        assertTrue(index.identify(path).isEmpty());
        for (String move : List.of("e2e4", "e7e5", "g1f3", "b8c6", "f1c4")) {
            path.add(ChessRules.play(path.getLast(), UciMove.parse(move)));
        }
        var exact = StudyKnowledge.inspect(path, Optional.empty(), AppSettings.DEFAULT);
        assertEquals("Aktuelle Stellung\nC50 Italian Game", KnowledgePane.describe(exact.match().orElseThrow()));
        assertTrue(index.lookup(path.getLast()).orElseThrow().candidates().isEmpty());
        path.add(ChessRules.play(path.getLast(), UciMove.parse("c6b8")));
        var earlier = StudyKnowledge.inspect(path, Optional.empty(), AppSettings.DEFAULT);
        assertEquals("Zuletzt erkannt vor 1 Halbzug\nC50 Italian Game",
                KnowledgePane.describe(earlier.match().orElseThrow()));
        assertTrue(earlier.moves().isEmpty());
    }

    /**
     * Confirms isolated counts, transposition, side perspective and exclusion of unfinished games.
     * @param data test directory
     * @throws IOException if a test file cannot be processed
     */
    @Test
    void separatesLocalObservationsFromExamples(@TempDir Path data) throws IOException {
        var file = data.resolve("local.PGN");
        Files.writeString(file, "1. Nf3 d5 2. d4 Nf6 1-0\n1. d4 d5 2. Nf3 Nf6 1/2-1/2\n1. e4 *\n");
        var selected = new LocalBook(file, "").prepare(Optional.empty());
        var observed = selected.source().book().orElseThrow();
        var position = Position.initial();
        for (String move : List.of("d2d4", "d7d5", "g1f3")) {
            position = ChessRules.play(position, UciMove.parse(move));
        }
        var finding = StudyKnowledge.inspect(List.of(position), Optional.of(observed), AppSettings.DEFAULT);
        assertEquals("urn:nchess:local-pgn", finding.source().orElseThrow().statisticsSource().toString());
        assertEquals(List.of(new OpeningBook.Statistics(UciMove.parse("g8f6"), 0, 1, 1)), finding.moves());
        assertFalse(observed.lookup(Position.initial()).orElseThrow().candidates().stream()
                .anyMatch(item -> item.move().equals(UciMove.parse("e2e4"))));
        assertEquals(3L, LocalBook.Bundled.EXAMPLES.book().orElseThrow().lookup(Position.initial())
                .orElseThrow().candidates().getFirst().samples());
    }

    /**
     * Exercises pinning, restart, failure, same-path replacement and retention of an active snapshot.
     * @param data private directory
     * @throws IOException on an unexpected I/O failure
     */
    @Tag("BOOK-02")
    @Test
    void activatesOnlyWholeVerifiedVersions(@TempDir Path data) throws IOException {
        var file = data.resolve("local.book");
        OpeningBookFiles.write(file, TeachingOpenings.build());
        var current = new LocalBook(file, "").prepare(Optional.empty());
        var first = current.source().book().orElseThrow();
        assertEquals(64, current.checksum().length());
        assertSame(current, new LocalBook(file, "").prepare(Optional.of(current)));
        var defaults = AppSettings.DEFAULT;
        var settings = new AppSettings(defaults.level(), defaults.clock(), defaults.orientation(), defaults.theme(),
                defaults.notation(), false, Optional.of(current), Optional.empty(), Optional.empty(), Optional.empty(),
                defaults.options());
        var saved = data.resolve("settings.properties");
        settings.save(saved);
        assertEquals(settings, AppSettings.load(saved));
        String oldSettings = Files.readString(saved);
        Files.writeString(file, "bad file");
        assertThrows(IOException.class, () -> settings.prepareBook(settings.book()).save(saved));
        assertThrows(IOException.class, () -> new LocalBook(file, "").prepare(settings.book()));
        assertEquals(oldSettings, Files.readString(saved));
        assertSame(first, current.source().book().orElseThrow());
        OpeningBookFiles.write(file, LocalBook.Bundled.NAMES.book().orElseThrow());
        assertTrue(AppSettings.load(saved).book().orElseThrow().source().error().isPresent());
        assertThrows(IOException.class, () -> current.prepare(settings.book()));
        var next = new LocalBook(file, "").prepare(settings.book());
        var second = next.source().book().orElseThrow();
        assertNotSame(first, second);
        assertEquals(3865, second.size());
        Files.delete(file);
        assertSame(second, next.source().book().orElseThrow());
        assertThrows(IllegalArgumentException.class, () -> new LocalBook(file, "broken"));
    }
}
