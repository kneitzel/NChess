package de.neitzel.nchess;

import java.io.IOException;
import java.nio.file.Files;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import de.neitzel.chess.Position;
import de.neitzel.chess.Side;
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
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuButton;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.control.TabPane;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.PickResult;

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
        // verifies: APP-01/A
        require(view.getScene().getWindow() instanceof javafx.stage.Stage stage
                && "NChess von Konrad Neitzel".equals(stage.getTitle()), "Missing author in window title");
        view.applyCss();
        view.layout();
        verifyAbout(view);
        var board = (ChessBoard) view.lookup(".chess-board");
        require(board != null && board.getPosition().equals(Position.initial())
                && board.lookupAll(".chess-square").size() == 64, "Initial board not rendered");
        // verifies: APP-02/A
        require(ChessBoard.class.getSuperclass().getModule().isNamed(), "JavaFX runtime must use named modules");
        // verifies: BOARD-02/A
        drag(board, "f2", "f3");
        require(board.getMarkings().lastMove().orElseThrow().equals(UciMove.parse("f2f3")),
                "Drag did not reach the live game");
        for (String token : List.of("e7e5", "g2g4", "d8h4")) {
            model.play(UciMove.parse(token));
        }
        // verifies: GAME-01
        require(!model.inProgressProperty().get() && !board.isEditable()
                && model.moveLabel(4).equals("2... Qh4#"), "Complete live game was not adjudicated");
        require(board.getMarkings().lastMove().orElseThrow().equals(UciMove.parse("d8h4")), "Last move marker missing");

        verifyPlayback(view, model, board);
        var clocks = new GameClock.Settings(Duration.ofMinutes(5), Duration.ZERO);
        verifyReplayStops(view, model, board, clocks);
        model.start(new GameSetup(Position.initial(), Optional.empty(), GameSetup.Level.BEGINNER, clocks));
        TabPane tabs = (TabPane) view.lookup(".tab-pane");
        tabs.getSelectionModel().select(1);
        require(!model.clockProperty().get().running() && !model.humanTurnProperty().get() && board.isEditable(),
                "Study mode did not freeze live play");
        var variation = UciMove.parse("d2d4");
        drag(board, "d2", "d4");
        require(board.getMarkings().lastMove().orElseThrow().equals(variation)
                && model.positionProperty().get().equals(Position.initial()), "A study edit changed the live game");
        tabs.getSelectionModel().selectFirst();
        require(!model.clockProperty().get().running() && board.getPosition().equals(Position.initial()),
                "Live game or paused clock changed");
        verifyTrainer(view, model);
        verifyHistory(view, model, board, clocks);
        view.openStudy(TeachingGame.load());
        verifyLesson(view.study());
        return "NChess offline check passed: legal game, paused live study, B20, defensive fork line, "
                + "exact rook mate, native document and annotated PGN round-trip.";
    }

    /**
     * Verifies the actual help action and original license documents without external navigation.
     * @param view current desktop
     * @throws IOException if a packaged notice or catalogue is missing
     */
    private static void verifyAbout(MainView view) throws IOException {
        var bar = (MenuBar) view.lookup("#main-menu");
        require(bar != null && bar.isVisible(), "Missing application menu");
        boolean mac = System.getProperty("os.name").startsWith("Mac");
        // verifies: ABOUT-01
        require(mac ? bar.isUseSystemMenuBar() : bar.getHeight() > 0 && !bar.isUseSystemMenuBar(),
                "Wrong application menu placement");
        require(bar.getMenus().getFirst().getText().equals("Datei"), "Missing file menu");
        var help = bar.getMenus().getLast();
        require(help.getText().equals("Hilfe") && help.getItems().getFirst().getText().equals("Über NChess"), "Missing help menu");
        // verifies: ABOUT-01/O
        help.getItems().getFirst().fire();
        var window = javafx.stage.Window.getWindows().stream().filter(AboutWindow.class::isInstance)
                .map(AboutWindow.class::cast).findFirst().orElseThrow();
        try {
            var tabs = (TabPane) ((javafx.scene.layout.BorderPane) window.getScene().getRoot()).getCenter();
            // verifies: ABOUT-02/T
            require(tabs.getTabs().size() == 4, "Missing information tab");
            tabs.getSelectionModel().select(1);
            var thanks = ((javafx.scene.control.ScrollPane) tabs.getTabs().get(1).getContent()).getContent();
            var license = thanks.lookupAll(".hyperlink").stream().map(javafx.scene.control.Hyperlink.class::cast)
                    .filter(link -> link.getText().equals("CC0 1.0")).findFirst().orElseThrow();
            license.fire();
            require(tabs.getSelectionModel().getSelectedIndex() == 2, "License navigation failed");
            var tab = tabs.getTabs().get(2).getContent();
            var viewer = (javafx.scene.control.TextArea) tab.lookup("#license-text");
            require(viewer.getText().contains("CC0 1.0"), "Opening license not displayed");
            var combo = (javafx.scene.control.ComboBox<?>) tab.lookup("#license-selector");
            int mit = combo.getItems().indexOf("LICENSE.md");
            // verifies: ABOUT-04/S
            combo.getSelectionModel().select(mit);
            require(viewer.getText().contains("MIT License") && !viewer.isEditable(), "MIT text not displayed");
            var credits = Credits.load();
            tabs.getSelectionModel().select(3);
            var system = ((javafx.scene.control.ScrollPane) tabs.getTabs().get(3).getContent()).getContent();
            var report = (javafx.scene.control.Label) system.lookup("#system-info");
            // verifies: ABOUT-02/V
            require(report.getText().contains(credits.version()) && system.lookup("#copy-system") != null,
                    "Missing system report");
            for (var row : credits.entries()) {
                for (String file : row.texts()) {
                    require(!Credits.document(file).isBlank(), "Missing license " + file);
                }
            }
            if (System.getProperty("jpackage.app-path") != null) {
                verifyLibraries(credits);
            }
        } finally {
            window.close();
        }
    }

    /**
     * Rejects uncredited runtime JARs, including transitive dependencies in a desktop image.
     * @param credits expected packaged libraries
     * @throws IOException if the launcher directory cannot be inspected
     */
    private static void verifyLibraries(Credits credits) throws IOException {
        java.nio.file.Path app;
        try {
            app = java.nio.file.Path.of(NChess.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getParent();
        } catch (java.net.URISyntaxException invalid) {
            throw new IOException(invalid);
        }
        var expected = new java.util.HashSet<String>();
        expected.add("nchess-" + credits.version());
        for (var row : credits.entries()) {
            if (row.group().equals("Application")) {
                for (String artifact : row.artifacts()) {
                    expected.add(artifact.split(":")[1] + "-" + row.version());
                }
            }
        }
        try (var paths = Files.walk(app)) {
            for (var path : paths.filter(file -> file.toString().endsWith(".jar")).toList()) {
                String stem = path.getFileName().toString().replaceFirst("[.]jar$", "");
                if (path.getParent().equals(app.resolve("fx"))) {
                    stem = stem.replaceFirst("-(mac|win|linux)(-aarch64)?$", "");
                }
                require(expected.remove(stem), "Uncredited or duplicate library " + path.getFileName());
            }
        }
        require(expected.isEmpty(), "Missing libraries " + expected);
    }

    /**
     * Exercises the packaged trainer with an isolated temporary profile on the FX thread.
     * @param view current desktop
     * @param model original game
     * @throws IOException if the course or test profile is unavailable
     */
    private static void verifyTrainer(MainView view, GameViewModel model) throws IOException {
        var directory = Files.createTempDirectory("nchess-lesson");
        var profile = directory.resolve("test.progress");
        var stage = new javafx.stage.Stage();
        try {
            var original = model.positionProperty().get();
            var study = view.study().selectionProperty().get();
            var session = new TrainingSession(TrainingCard.italian(), profile);
            var pane = new TrainerPane(session, AppSettings.DEFAULT);
            stage.setScene(new javafx.scene.Scene(pane, 680, 600));
            stage.show();
            pane.applyCss();
            pane.layout();
            ((Button) pane.lookup("#training-hint")).fire();
            drag((ChessBoard) pane.lookup(".chess-board"), "c2", "c3");
            var resumed = new TrainingSession(TrainingCard.italian(), profile);
            // verifies: ITAL-02
            require(resumed.hints() == 1 && resumed.first().orElseThrow().equals(UciMove.parse("c2c3")),
                    "Trainer did not persist the attempt");
            var drills = Exercise.load("tactics");
            var mate = drills.stream().filter(e -> e.theme().equals("Matt")).findFirst().orElseThrow();
            var tactics = new TrainingSession(List.of(mate.card()), directory.resolve("tactics.progress"));
            var practice = new TrainerPane(tactics, AppSettings.DEFAULT);
            stage.setScene(new javafx.scene.Scene(practice, 680, 600));
            practice.applyCss();
            practice.layout();
            drag((ChessBoard) practice.lookup(".chess-board"), "f5", "f8");
            // verifies: TACT-02
            require(tactics.feedback().contains("Auch möglich"), "Second mating solution rejected");
            var endings = Exercise.load("endings");
            // verifies: END-01
            require(endings.size() == 12, "Endgame deck incomplete");
            var end = new TrainingSession(endings.stream().map(Exercise::card).toList(),
                    directory.resolve("endings.progress"));
            end.select(Side.BLACK);
            var ending = new TrainerPane(end, AppSettings.DEFAULT);
            stage.setScene(new javafx.scene.Scene(ending, 680, 600));
            ending.applyCss();
            ending.layout();
            drag((ChessBoard) ending.lookup(".chess-board"), "d5", "e5");
            require(end.feedback().contains("Opposition"), "Mirrored training failed");
            require(original.equals(model.positionProperty().get()) && study == view.study().selectionProperty().get(),
                    "Trainer modified the game or the study");
        } finally {
            stage.close();
            Files.deleteIfExists(directory.resolve("tactics.progress"));
            Files.deleteIfExists(directory.resolve("endings.progress"));
            Files.deleteIfExists(profile);
            Files.deleteIfExists(directory);
        }
    }

    /**
     * Selects both moves on the first row of the finished game.
     *
     * @param table actual notation control
     * @param model owner of the displayed position
     * @param <T> row type of the control found in the scene
     */
    private static <T> void verifyNotation(TableView<T> table, GameViewModel model) {
        var columns = table.getColumns();
        require(table.getItems().size() == 2 && columns.get(1).getCellData(0).equals("f3")
                && columns.get(2).getCellData(0).equals("e5") && columns.get(2).getCellData(1).equals("Qh4#"),
                "Notation did not pair the moves");
        // verifies: REPLAY-01/C
        var selection = table.getSelectionModel();
        selection.clearAndSelect(0, columns.get(1));
        require(model.displayedPly() == 1, "White move did not select its position");
        selection.clearAndSelect(0, columns.get(2));
        require(model.displayedPly() == 2, "Black reply did not select its position");
        selection.clearAndSelect(1, columns.get(2));
        require(model.reviewProperty().get() == -1, "Last move did not return to live play");
    }

    /**
     * Exercises read-only playback and sketch input on the completed game.
     *
     * @param view current desktop
     * @param model owner of the finished game
     * @param board actual control in the packaged application
     */
    private static void verifyPlayback(MainView view, GameViewModel model, ChessBoard board) {
        String exported = Pgn.format(model.copyGame().tree());
        verifyNotation((TableView<?>) view.lookup("#notation-moves"), model);
        var play = (Button) view.lookup("#review-play");
        // verifies: REPLAY-03/S
        play.fire();
        require(model.displayedPly() == 0 && play.getText().equals("Pause"), "Review did not start");
        ((ChoiceBox<?>) view.lookup("#review-speed")).getSelectionModel().select(2);
        play.fire();
        require(model.displayedPly() == 0 && play.getText().equals("Abspielen"), "Review did not pause");
        submitJump(view, "1...");
        // verifies: REPLAY-05
        require(model.displayedPly() == 2, "Jump to Black failed");
        model.flipBoard();
        board.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.M, false, false, false, false));
        require(!board.drawingsProperty().get().markedSquares().isEmpty(), "Cannot mark reviewed board");
        ((Button) view.lookup("#clear-drawings")).fire();
        require(board.drawingsProperty().get().markedSquares().isEmpty(), "Personal marks remained");
        play.fire();
        // verifies: REPLAY-06/G
        ((Button) view.lookup("#review-live")).fire();
        require(play.getText().equals("Abspielen") && !model.inProgressProperty().get()
                && Pgn.format(model.copyGame().tree()).equals(exported), "Review changed the game or PGN");
    }

    /**
     * Starts a fresh four-ply game and waits for replay to reach the first move.
     *
     * @param view desktop with the notation controls
     * @param model owner of the timed game
     * @param board displayed position
     * @param clocks time control for both local players
     * @return positions indexed by half-move, including the initial board
     */
    private static List<Position> startTimedReplay(MainView view, GameViewModel model, ChessBoard board,
                                                    GameClock.Settings clocks) {
        model.start(new GameSetup(Position.initial(), Optional.empty(), GameSetup.Level.BEGINNER, clocks));
        var positions = new ArrayList<Position>();
        positions.add(Position.initial());
        for (String token : List.of("e2e4", "e7e5", "g1f3", "b8c6")) {
            model.play(UciMove.parse(token));
            positions.add(board.getPosition());
        }
        var afterWhite = positions.get(1);
        var play = (Button) view.lookup("#review-play");
        var speed = (ChoiceBox<?>) view.lookup("#review-speed");
        speed.getSelectionModel().select(speed.getItems().indexOf("0,5 s"));
        require("0,5 s".equals(speed.getValue()), "Half-second replay interval unavailable");
        play.fire();
        require(model.displayedPly() == 0 && model.clockProperty().get().running(),
                "Timed replay did not start at the initial position");
        require(plyChangedWithin(model, 5) && model.displayedPly() == 1
                && board.getPosition().equals(afterWhite) && play.getText().equals("Pause"),
                "Active replay did not reach 1. e4");
        return positions;
    }

    /**
     * Checks replay stops and the independence of the live game clock.
     *
     * @param view desktop with the notation and clock controls
     * @param model owner of the timed game
     * @param board displayed position
     * @param clocks time control for both local players
     */
    private static void verifyReplayStops(MainView view, GameViewModel model, ChessBoard board,
                                          GameClock.Settings clocks) {
        var positions = startTimedReplay(view, model, board, clocks);
        var afterWhite = positions.get(1);
        var play = (Button) view.lookup("#review-play");
        // verifies: REPLAY-04/P
        play.fire();
        var running = model.clockProperty().get();
        require(model.displayedPly() == 1 && board.getPosition().equals(afterWhite)
                && play.getText().equals("Abspielen"), "Pause did not hold 1. e4 immediately");
        require(!plyChangedWithin(model, 1) && model.displayedPly() == 1
                && board.getPosition().equals(afterWhite) && play.getText().equals("Abspielen"),
                "Paused replay changed after the next move was due");
        var later = model.clockProperty().get();
        // verifies: REPLAY-04/C
        // verifies: REPLAY-02
        require(running.running() && later.running() && later.white().compareTo(running.white()) < 0
                && later.black().equals(running.black()), "Replay pause interrupted the live clock");

        // verifies: REPLAY-04/N
        var navigation = new ReplayNavigation(model, board, play, positions);
        navigation.check("Next", 2, () -> ((Button) view.lookup("#review-next")).fire());
        navigation.check("Previous", 0, () -> ((Button) view.lookup("#review-back")).fire());
        navigation.check("Select 2. Nf3", 3, () -> selectSecondWhiteMove((TableView<?>) view.lookup("#notation-moves")));
        navigation.check("Jump to 1... e5", 2, () -> submitJump(view, "1..."));

        var fresh = startTimedReplay(view, model, board, clocks);
        var clockPause = (Button) view.lookup(".chess-clocks").lookup(".button");
        require(model.clockProperty().get().running(), "Game clock stopped before clock pause");
        clockPause.fire();
        var paused = model.clockProperty().get();
        // verifies: REPLAY-04
        require(!paused.running() && model.displayedPly() == 1 && board.getPosition().equals(fresh.get(1))
                && play.getText().equals("Pause"), "Clock pause interrupted active replay");
        require(plyChangedWithin(model, 5) && model.displayedPly() == 2 && board.getPosition().equals(fresh.get(2))
                && play.getText().equals("Pause"), "Replay did not advance to 1... e5 with the clock paused");
        var advanced = model.clockProperty().get();
        require(!advanced.running() && advanced.white().equals(paused.white()) && advanced.black().equals(paused.black()),
                "Paused clock changed while replay advanced");
        play.fire();
    }

    /**
     * Submits the move number through the same action as the Enter key.
     *
     * @param view current desktop
     * @param text move number and side
     */
    private static void submitJump(MainView view, String text) {
        var jump = (TextField) view.lookup("#review-jump");
        jump.setText(text);
        jump.fireEvent(new javafx.event.ActionEvent());
    }

    /**
     * Selects an occupied cell directly so the mouse press handler cannot hide a missing stop.
     *
     * @param table notation of the four-ply game
     * @param <T> row type of the notation table
     */
    private static <T> void selectSecondWhiteMove(TableView<T> table) {
        table.getSelectionModel().clearAndSelect(1, table.getColumns().get(1));
    }

    /**
     * Observes the same timed game through the replay controls and board.
     *
     * @param model owner of the displayed cursor
     * @param board actual board in the desktop
     * @param play playback toggle
     * @param positions board positions recorded during live play, indexed by ply
     */
    private record ReplayNavigation(GameViewModel model, ChessBoard board, Button play, List<Position> positions) {
        /**
         * Starts active replay at ply one and checks the stop at the transition and after the deadline.
         *
         * @param name control under test
         * @param target expected ply in the played line
         * @param navigate user action on the control
         */
        void check(String name, int target, Runnable navigate) {
            model.browse(1);
            // verifies: REPLAY-03/R
            play.fire();
            require(model.displayedPly() == 1 && board.getPosition().equals(positions.get(1))
                    && play.getText().equals("Pause"), name + " requires active replay at 1. e4");
            var labels = new ArrayList<String>();
            var listener = model.reviewProperty().subscribe((old, current) -> labels.add(play.getText()));
            try {
                navigate.run();
            } finally {
                listener.unsubscribe();
            }
            require(labels.equals(List.of("Abspielen")), name + " must stop replay before moving the cursor");
            require(atTarget(target), name + " did not select the expected position");
            require(!plyChangedWithin(model, 1) && atTarget(target), name + " failed to hold the position");
        }

        /**
         * Checks the settled presentation independently of the transition listener.
         *
         * @param target expected ply
         * @return whether the paused control, cursor and board agree
         */
        private boolean atTarget(int target) {
            return model.displayedPly() == target && board.getPosition().equals(positions.get(target))
                    && play.getText().equals("Abspielen");
        }
    }

    /**
     * Processes FX events until the first cursor change or a deadline, whichever comes first.
     *
     * @param model game whose review cursor is observed
     * @param seconds maximum observation time
     * @return true if the cursor moved before the deadline
     */
    private static boolean plyChangedWithin(GameViewModel model, int seconds) {
        var deadline = new PauseTransition(javafx.util.Duration.seconds(seconds));
        deadline.setOnFinished(event -> Platform.exitNestedEventLoop(deadline, false));
        ChangeListener<Number> moved = (observable, previous, current) -> {
            deadline.stop();
            Platform.exitNestedEventLoop(deadline, true);
        };
        model.reviewProperty().addListener(moved);
        try {
            deadline.play();
            return (boolean) Platform.enterNestedEventLoop(deadline);
        } finally {
            deadline.stop();
            model.reviewProperty().removeListener(moved);
        }
    }

    /**
     * Exercises navigation and a pending computer takeback through the packaged controls.
     *
     * @param view current desktop
     * @param model owner of the played line
     * @param board live board
     * @param clocks time control to restore
     */
    private static void verifyHistory(MainView view, GameViewModel model, ChessBoard board, GameClock.Settings clocks) {
        model.start(new GameSetup(Position.initial(), Optional.of(Side.WHITE), GameSetup.Level.BEGINNER, clocks));
        drag(board, "e2", "e4");
        var after = board.getPosition();
        var undo = (Button) view.lookup("#take-back");
        var redo = (Button) view.lookup("#repeat-decision");
        require(undo.getParent().isVisible() && !undo.isDisabled(), "Takeback unavailable during search");
        ((Button) view.lookup("#review-back")).fire();
        require(!board.isEditable() && board.getPosition().equals(Position.initial())
                && model.clockProperty().get().running() && undo.isDisabled(), "Review changed live play");
        ((Button) view.lookup("#review-live")).fire();
        undo.fire();
        require(model.notation().isEmpty() && board.getMarkings().lastMove().isEmpty()
                && !model.clockProperty().get().running() && !redo.isDisabled(), "Takeback did not pause");
        redo.fire();
        require(model.notation().equals(List.of(new NotationRow(1, 1, "e4", ""))) && board.getPosition().equals(after)
                && !model.clockProperty().get().running() && redo.isDisabled(), "Redo did not restore the decision");
        require(((MenuButton) view.lookup("#practice")).getItems().size() == 2, "Practice options missing");
    }

    /**
     * Exercises the packaged skin and routes a drag through the active workspace.
     *
     * @param board displayed input control
     * @param from logical source square
     * @param to logical destination square
     */
    private static void drag(ChessBoard board, String from, String to) {
        var before = board.getPosition();
        for (var phase : List.of(MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_DRAGGED, MouseEvent.MOUSE_RELEASED)) {
            String square = phase == MouseEvent.MOUSE_PRESSED ? from : to;
            var cell = board.lookupAll(".chess-square").stream()
                    .filter(node -> node.getAccessibleText().startsWith(square + ", ")).findFirst().orElseThrow();
            var bounds = cell.getLayoutBounds();
            var point = cell.localToScene(bounds.getCenterX(), bounds.getCenterY());
            double x = point.getX();
            double y = point.getY();
            cell.fireEvent(new MouseEvent(phase, x, y, x, y, MouseButton.PRIMARY, 1, false, false, false, false,
                    phase != MouseEvent.MOUSE_RELEASED, false, false, false, false, phase == MouseEvent.MOUSE_PRESSED,
                    new PickResult(cell, x, y)));
            if (phase == MouseEvent.MOUSE_DRAGGED) {
                require(board.lookup(".chess-drag-preview") != null && board.getPosition() == before,
                        "Drag preview missing or position changed before release");
            }
        }
        require(board.lookup(".chess-drag-preview") == null, "Drag preview remained after release");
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
        var dictionary = LocalBook.Bundled.NAMES.book().orElseThrow();
        require(dictionary.size() == 3865, "Incomplete opening dictionary");
        require(dictionary.identify(history.subList(0, 3)).orElseThrow().eco().equals("B20"), "Missing bundled name");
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
