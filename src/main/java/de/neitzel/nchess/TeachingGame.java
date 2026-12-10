package de.neitzel.nchess;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import de.neitzel.chess.study.Pgn;
import de.neitzel.chess.study.VariationTree;

/** Loads the original offline teaching game shipped with NChess. */
final class TeachingGame {

    /** Utility class. */
    private TeachingGame() {
    }

    /**
     * Parses the packaged annotated example using the same importer as local PGN files.
     *
     * @return validated and independently editable game
     * @throws IOException if the packaged teaching game is absent or unreadable
     */
    static VariationTree load() throws IOException {
        var stream = TeachingGame.class.getResourceAsStream("teaching-game.pgn");
        if (stream == null) {
            throw new IOException("Die mitgelieferte Lehrpartie fehlt.");
        }
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            var report = Pgn.importGames(reader);
            if (report.games().size() != 1 || !report.problems().isEmpty()) {
                throw new IOException("Die mitgelieferte Lehrpartie konnte nicht gelesen werden.");
            }
            return report.games().getFirst().tree();
        }
    }
}
