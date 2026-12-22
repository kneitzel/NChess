package de.neitzel.nchess;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import de.neitzel.chess.Position;
import de.neitzel.chess.notation.UciMove;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Exercises the actual offline exchange format and rights boundaries. */
final class LessonPackageTest {
    /** Test fixture. */
    LessonPackageTest() {}

    /**
     * Builds two original exercises with a shared path.
     * @return test lesson
     */
    private static LessonPackage fixture() {
        var e4 = UciMove.parse("e2e4");
        var first = new LessonPackage.Question("center", 1, List.of(), "Zentrum?", "Bauer",
                List.of(e4, UciMove.parse("d2d4")), "Zwei Felder.");
        var second = new LessonPackage.Question("reply", 2, List.of(e4), "Antwort?", "Spiegle",
                List.of(UciMove.parse("e7e5")), "Kein <script> & kein Upload.");
        return new LessonPackage("local", "demo", 2, "NChess", "Eigene Studie", "Original",
                Position.initial(), List.of(first, second));
    }

    /**
     * Keeps provenance on each question, protects other files and requires independent review.
     * @param dir isolated storage
     * @throws IOException on write failure
     */
    @Tag("LESSON-01")
    @Test
    void roundTrip(@TempDir Path dir) throws IOException {
        var original = fixture();
        Files.writeString(dir.resolve("other.progress"), "private");
        var folder = original.write(dir, original.fingerprint(), true);
        var copy = LessonPackage.read(folder);
        assertEquals(original, copy);
        assertEquals(2, copy.cards().size());
        assertTrue(copy.metadata().contains("reply.side=BLACK"));
        assertTrue(copy.metadata().contains("center.license=" + LessonPackage.LICENSE));
        assertTrue(copy.sheet().contains("&lt;script&gt;"));
        assertFalse(copy.sheet().contains("<script>"));
        assertFalse(copy.metadata().contains("private"));
        assertThrows(IOException.class, () -> copy.write(dir, "", true));
        assertThrows(IOException.class, () -> copy.write(dir, copy.fingerprint(), false));
        var next = copy.write(dir, original.fingerprint(), true);
        assertNotEquals(folder, next);
        for (var name : List.of("lesson.pgn", "lesson.properties", "worksheet.html")) {
            assertEquals(-1, Files.mismatch(folder.resolve(name), next.resolve(name)));
        }
    }

    /**
     * Checks unknown rights, damaged contents, unauthorized extra fields and non-lesson files.
     * @param dir isolated storage
     * @throws IOException on fixture failure
     */
    @Tag("LESSON-02")
    @Test
    void rejectsChanges(@TempDir Path dir) throws IOException {
        var lesson = fixture();
        var folder = lesson.write(dir, lesson.fingerprint(), true);
        var meta = folder.resolve("lesson.properties");
        for (var invalid : List.of(lesson.metadata().replace("format=1", "format=2"),
                lesson.metadata().replace("local,print,share", "private"),
                lesson.metadata().replace("e7e5", "e7e1"), lesson.metadata().replace("BLACK", "WHITE"),
                lesson.metadata() + "personal.progress=1\n", lesson.metadata().replace("CC BY", "restricted"))) {
            Files.writeString(meta, invalid);
            assertThrows(IOException.class, () -> LessonPackage.read(folder));
        }
        Files.writeString(meta, lesson.metadata());
        Files.writeString(folder.resolve("lesson.pgn"), lesson.pgn() + "{extra}");
        assertThrows(IOException.class, () -> LessonPackage.read(folder));
        Files.writeString(folder.resolve("lesson.pgn"), lesson.pgn());
        Files.writeString(folder.resolve("profile.progress"), "private");
        assertThrows(IOException.class, () -> LessonPackage.read(folder));
        Files.delete(folder.resolve("profile.progress"));
        Files.writeString(folder.resolve("worksheet.html"), "<script>");
        assertThrows(IOException.class, () -> LessonPackage.read(folder));
    }
}
