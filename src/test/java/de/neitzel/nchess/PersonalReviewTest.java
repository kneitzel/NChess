package de.neitzel.nchess;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import de.neitzel.chess.Side;
import de.neitzel.chess.game.GameClock;
import de.neitzel.chess.notation.Fen;
import de.neitzel.chess.notation.San;
import de.neitzel.chess.study.NodeAnnotations;
import de.neitzel.chess.study.VariationTree;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Exercises the actual learning profile using a private synthetic game. */
final class PersonalReviewTest {
    /** Test fixture. */
    PersonalReviewTest() {}

    /**
     * Verifies clock increments, completion, preservation and read failures.
     * @param dir isolated storage
     * @throws IOException on profile failure
     */
    @Tag("REVIEW-01")
    @Tag("REVIEW-02")
    @Test
    void review(@TempDir Path dir) throws IOException {
        var root = Fen.parse("6k1/5ppp/8/8/8/8/4BPPP/r5K1 w - - 0 1");
        var tree = new VariationTree(root);
        var node = tree.append(0, San.parse(root, "Bd1"));
        tree.append(node.id(), San.parse(node.position(), "Rxd1#"));
        var comments = new NodeAnnotations(List.of(), List.of("private game note"), List.of());
        tree.annotate(node.id(), comments);
        assertTrue(PersonalReview.points(tree, Side.WHITE, Optional.empty()).isEmpty());
        tree.setTags(Map.of("Result", "0-1"));
        var initial = Duration.ofSeconds(300);
        var settings = new GameClock.Settings(initial, Duration.ofSeconds(2));
        var turns = TurnHistory.initial(0, new GameClock.Snapshot(settings, Side.WHITE, initial, initial, false, false))
                .played(1, new GameClock.Snapshot(settings, Side.BLACK, Duration.ofSeconds(294), initial, false, false));
        var p = PersonalReview.points(tree, Side.WHITE, Optional.of(turns)).getFirst();
        assertEquals(Duration.ofSeconds(8), p.spent().orElseThrow());
        assertTrue(PersonalReview.points(tree, Side.BLACK, Optional.empty()).getFirst().spent().isEmpty());
        var pick = new PersonalReview.Pick(p, San.parse(root, "Bf1"), "Achtung");
        assertThrows(IllegalArgumentException.class, () -> PersonalReview.analyze(List.of(pick, pick), () -> false));
        var reviewed = PersonalReview.analyze(List.of(pick), () -> false);
        assertTrue(reviewed.getFirst().evidence().contains("Rxd1#"));
        assertTrue(reviewed.getFirst().mistake());
        assertEquals(comments, tree.node(node.id()).annotations());
        var file = dir.resolve("personal.tasks");
        PersonalReview.append(file, reviewed);
        assertEquals(reviewed, PersonalReview.load(file));
        assertFalse(Files.readString(file).contains("private game note"));
        PersonalReview.append(file, reviewed);
        assertEquals("2 Mattfehler", PersonalReview.exercises(PersonalReview.load(file)).getFirst().level());
        Files.writeString(file, "format=9");
        assertThrows(IOException.class, () -> PersonalReview.append(file, reviewed));
        assertEquals("format=9", Files.readString(file));
    }
}
