package de.neitzel.nchess;

import java.io.IOException;
import java.nio.file.Files;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

import de.neitzel.chess.Position;
import de.neitzel.chess.analysis.TacticalMotifs;
import de.neitzel.chess.endgame.ElementaryMate;
import de.neitzel.chess.game.GameClock;
import de.neitzel.chess.game.GameResult;
import de.neitzel.chess.game.GameRules;
import de.neitzel.chess.notation.UciMove;
import de.neitzel.chess.opening.TeachingOpenings;
import de.neitzel.chess.study.GameDocuments;
import de.neitzel.chess.study.Pgn;
import de.neitzel.chess.study.VariationTree;
import de.neitzel.chessfx.ChessBoard;
import javafx.scene.control.TabPane;

/** Executable acceptance check for the packaged display and offline document workflow. */
final class DesktopChecks {

    /** Utility class. */
    private DesktopChecks() {
    }

    /**
     * Executes the play, study, extraction and file round-trip in the started desktop image.
     *
     * @param view current desktop view
     * @param model current game view model
     * @return the completed acceptance result
     * @throws IOException if the temporary archive or sample cannot be accessed
     */
    static String run(MainView view, GameViewModel model) throws IOException {
        view.applyCss();
        view.layout();
        var board = (ChessBoard) view.lookup(".chess-board");
        require(board != null && board.getPosition().equals(Position.initial())
                && board.lookupAll(".chess-square").size() == 64, "Initial board not rendered");
        require(ChessBoard.class.getSuperclass().getModule().isNamed(), "JavaFX runtime must use named modules");
        for (String token : List.of("f2f3", "e7e5", "g2g4", "d8h4")) {
            model.play(UciMove.parse(token));
        }
        require(!model.inProgressProperty().get() && !board.isEditable()
                && model.notation().getLast().equals("2... Qh4#"), "Complete live game was not adjudicated");
        require(board.getMarkings().lastMove().orElseThrow().equals(UciMove.parse("d8h4")), "Last move marker missing");

        var clocks = new GameClock.Settings(Duration.ofMinutes(5), Duration.ZERO);
        model.start(new GameSetup(Position.initial(), Optional.empty(), GameSetup.Level.BEGINNER, clocks));
        TabPane tabs = (TabPane) view.lookup(".tab-pane");
        tabs.getSelectionModel().select(1);
        require(!model.clockProperty().get().running() && !model.humanTurnProperty().get() && board.isEditable(),
                "Study mode did not freeze live play");
        var variation = UciMove.parse("d2d4");
        view.study().play(variation);
        require(board.getMarkings().lastMove().orElseThrow().equals(variation)
                && model.positionProperty().get().equals(Position.initial()), "A study edit changed the live game");
        tabs.getSelectionModel().selectFirst();
        require(!model.clockProperty().get().running() && board.getPosition().equals(Position.initial()),
                "Live game or paused clock changed");
        view.openStudy(TeachingGame.load());
        verifyLesson(view.study());
        return "NChess offline check passed: legal game, paused live study, B20, defensive fork line, "
                + "exact rook mate, native document and annotated PGN round-trip.";
    }

    /**
     * Validates teaching evidence and the same PGN export used by the desktop file command.
     *
     * @param study currently loaded teaching game
     * @throws IOException if reading or writing temporary files fails
     */
    static void verifyLesson(StudyViewModel study) throws IOException {
        VariationTree tree = study.snapshot();
        study.end();
        var path = study.selectionProperty().get().path();
        var history = path.stream().map(VariationTree.Node::position).toList();
        var book = TeachingOpenings.build();
        require(book.identify(history.subList(0, 3)).orElseThrow().eco().equals("B20"), "Opening not identified");
        require(path.size() == 94 && tree.node(path.get(1).id()).children().size() == 2, "Teaching line or branch missing");
        long outer = tree.node(path.get(1).id()).children().getLast();
        require(tree.node(outer).children().size() == 2, "Nested variation missing");
        var fork = TacticalMotifs.explain(history.get(20), path.get(21).move().orElseThrow()).stream()
                .filter(item -> item.kind() == TacticalMotifs.Kind.FORK).findFirst().orElseThrow();
        require(fork.certainty() == TacticalMotifs.Certainty.THREAT
                && fork.variation().getLast().equals(UciMove.parse("f7g6")), "Fork defense missing");
        var plan = ElementaryMate.plan(history.get(67)).orElseThrow();
        require(plan.distance() == 26 && GameRules.automaticResult(history).orElseThrow().reason() == GameResult.Reason.CHECKMATE,
                "Exact rook ending failed");
        var temp = Files.createTempDirectory("nchess-acceptance-");
        var pgn = temp.resolve("lesson.pgn");
        var nativeFile = temp.resolve("lesson.nchess");
        try {
            ArchiveActions.writePgn(pgn, tree);
            try (var input = Files.newBufferedReader(pgn)) {
                var report = Pgn.importGames(input);
                require(report.problems().isEmpty() && report.games().size() == 1
                        && Pgn.format(report.games().getFirst().tree()).equals(Pgn.format(tree)), "Annotated PGN round-trip failed");
            }
            var saved = study.document();
            GameDocuments.write(nativeFile, saved);
            var reopened = GameDocuments.read(nativeFile);
            require(saved.id().equals(reopened.id()) && saved.cursor() == reopened.cursor()
                    && reopened.tree().node(path.get(21).id()).annotations().equals(path.get(21).annotations())
                    && Pgn.format(reopened.tree()).equals(Pgn.format(tree)), "Native document round-trip failed");
        } finally {
            Files.deleteIfExists(pgn);
            Files.deleteIfExists(nativeFile);
            Files.deleteIfExists(temp);
        }
    }

    /**
     * Fails an explicit acceptance expectation.
     *
     * @param condition verified condition
     * @param diagnostic output for a failing scenario
     */
    private static void require(boolean condition, String diagnostic) {
        if (!condition) {
            throw new IllegalStateException(diagnostic);
        }
    }
}
