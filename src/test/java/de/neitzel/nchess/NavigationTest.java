package de.neitzel.nchess;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import de.neitzel.chess.Position;
import de.neitzel.chess.game.GameClock;
import de.neitzel.chess.notation.Fen;
import de.neitzel.chess.notation.UciMove;
import de.neitzel.chess.study.Pgn;
import de.neitzel.chessfx.BoardOrientation;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Covers presentation-only preferences, navigation and standard notation interchange. */
final class NavigationTest {
    /** Creates the navigation tests. */
    NavigationTest() {
    }

    /** FEN move numbers and a black first turn are independent of list indices. */
    @Tag("REPLAY-05")
    @Test
    void jumpsUseActualTurnNumbers() {
        var game = new GameViewModel();
        var start = Fen.parse("4k3/8/8/8/8/8/8/4K2R b K - 0 42");
        game.start(new GameSetup(start, Optional.empty(), GameSetup.Level.BEGINNER));
        for (String token : List.of("e8d7", "e1g1", "d7c6")) {
            game.play(UciMove.parse(token));
        }
        assertEquals(List.of(new NotationRow(42, 0, "", "Kd7"),
                new NotationRow(43, 2, "O-O", "Kc6")), game.notation());
        assertEquals("42... Kd7", game.moveLabel(1));
        assertEquals("43. O-O", game.moveLabel(2));
        assertTrue(game.jump("42"));
        assertEquals(1, game.displayedPly());
        assertTrue(game.jump("43."));
        assertEquals(2, game.displayedPly());
        for (String invalid : List.of("42.", "0", "43..", "44", "429496729600", "e4", "")) {
            assertFalse(game.jump(invalid));
            assertEquals(2, game.displayedPly());
        }
        assertTrue(game.jump(" 42... "));
        assertEquals(1, game.displayedPly());
        assertTrue(game.jump("43..."));
        assertEquals(-1, game.reviewProperty().get());
    }

    /** Localized labels cannot leak into PGN or replace a reviewed position. */
    @Test
    void localizesPresentationOnly() {
        var game = new GameViewModel();
        var clock = new GameClock.Settings(Duration.ofMinutes(5), Duration.ZERO);
        game.start(new GameSetup(Position.initial(), Optional.empty(), GameSetup.Level.STANDARD, clock));
        for (String token : List.of("e2e4", "e7e5", "g1f3", "b8c6", "f1b5")) {
            game.play(UciMove.parse(token));
        }
        String pgn = Pgn.format(game.copyGame().tree());
        assertTrue(pgn.contains("2. Nf3 2... Nc6"));
        assertTrue(game.jump("2..."));
        Position reviewed = game.positionProperty().get();
        var defaults = AppSettings.DEFAULT;
        game.configure(new AppSettings(defaults.level(), defaults.clock(), BoardOrientation.WHITE,
                AppSettings.Theme.CONTRAST, PieceNotation.GERMAN, true, Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty(), Map.of()));
        assertEquals(List.of(new NotationRow(1, 1, "e4", "e5"), new NotationRow(2, 3, "Sf3", "Sc6"),
                new NotationRow(3, 5, "Lb5", "")), game.notation());
        assertEquals(reviewed, game.positionProperty().get());
        assertEquals(4, game.displayedPly());
        assertTrue(game.clockProperty().get().running());
        assertEquals(pgn, Pgn.format(game.copyGame().tree()));
        var study = new StudyViewModel();
        study.open(game.copyGame(5));
        study.displayPieces(PieceNotation.GERMAN);
        assertEquals(java.util.stream.IntStream.rangeClosed(1, game.plyCount()).mapToObj(game::moveLabel).toList(),
                study.line(study.selectionProperty().get()));
        assertEquals(pgn, Pgn.format(study.snapshot()));
        assertFalse(study.edited());
        game.configure(defaults);
        assertEquals("2. Nf3", game.moveLabel(3));
    }

    /** File letters, mate suffixes and promotion choices retain their meaning. */
    @Test
    void preservesSpecialNotation() {
        var german = PieceNotation.GERMAN;
        assertEquals("bxa8=D+", german.display("bxa8=Q+"));
        assertEquals("Sbd2", german.display("Nbd2"));
        assertEquals("T1e2#", german.display("R1e2#"));
        assertEquals("O-O-O", german.display("O-O-O"));
        assertEquals("1. Sf3 Sc6", AnalysisText.variation(Position.initial(),
                List.of(UciMove.parse("g1f3"), UciMove.parse("b8c6")), german));
    }

    /**
     * Existing preferences still load with the previous appearance.
     *
     * @param dir isolated settings directory
     * @throws IOException if the test data cannot be written
     */
    @Test
    void supportsOlderPreferences(@TempDir Path dir) throws IOException {
        var file = dir.resolve("settings.properties");
        Files.writeString(file, "schema=1\nlevel=STANDARD\norientation=WHITE\ntheme=SAGE\n");
        assertEquals(AppSettings.DEFAULT, AppSettings.load(file));
        Files.writeString(file, Files.readString(file) + "reducedMotion=maybe\n");
        assertThrows(IOException.class, () -> AppSettings.load(file));
    }
}
