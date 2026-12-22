package de.neitzel.nchess;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;

import de.neitzel.chess.Position;
import de.neitzel.chess.Side;
import de.neitzel.chess.game.GameClock;
import de.neitzel.chess.notation.UciMove;
import de.neitzel.chess.search.SearchReport;
import de.neitzel.chessfx.BoardOrientation;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Checks persistence, missing executable handling and ownership when switching engines. */
final class AppSettingsTest {

    /** Creates the test suite. */
    AppSettingsTest() {
    }

    /**
     * Reopens all settings and recognizes that the configured engine can no longer run.
     *
     * @param data temporary application settings directory
     * @throws IOException if the preferences cannot be saved or loaded
     */
    @Tag("PREF-01")
    @Test
    void survivesRestartWithMissingExecutable(@TempDir Path data) throws IOException {
        var file = data.resolve("settings.properties");
        assertEquals(AppSettings.DEFAULT, AppSettings.load(file));
        var settings = new AppSettings(GameSetup.Level.DEEP,
                new GameClock.Settings(Duration.ofMinutes(2), Duration.ofSeconds(3)), BoardOrientation.BLACK,
                AppSettings.Theme.CONTRAST, PieceNotation.GERMAN, true, Optional.of(new LocalBook(data.resolve("book.tsv"), "")),
                Optional.of(data.resolve("fathom")),
                Optional.of(data.resolve("syzygy")), Optional.of(data.resolve("missing engine")), Map.of("Hash", "32"));
        settings.save(file);
        assertEquals(settings, AppSettings.load(file));
        assertTrue(AppSettings.load(file).missingEngine());
        AppSettings.DEFAULT.save(file);
        assertFalse(AppSettings.load(file).missingEngine());
    }

    /** Rejects the old engine's answer after its active computer request is invalidated. */
    @Tag("PREF-02")
    @Test
    void switchesEngineWithoutApplyingAnObsoleteMove() {
        var session = new LocalGameSession();
        session.start(new GameSetup(Position.initial(), Optional.of(Side.BLACK), GameSetup.Level.BEGINNER));
        var previous = session.prepareComputerTurn().orElseThrow();
        session.invalidateComputerTurn();
        var replacement = session.prepareComputerTurn().orElseThrow();
        var report = new SearchReport(Optional.empty(), 0, 0, 0, Optional.of(UciMove.parse("e2e4")),
                SearchReport.Reason.EXTERNAL_COMPLETION);
        assertEquals(LocalGameSession.Outcome.STALE, session.accept(previous, report));
        assertEquals(LocalGameSession.Outcome.APPLIED, session.accept(replacement, report));
    }
}
