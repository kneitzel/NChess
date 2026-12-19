package de.neitzel.nchess;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import de.neitzel.chess.Position;
import de.neitzel.chess.notation.Fen;
import de.neitzel.chess.notation.San;
import de.neitzel.chess.search.SearchResult;
import de.neitzel.chess.study.VariationTree;
import de.neitzel.chessfx.BoardMarkings;
import de.neitzel.chessfx.ChessBoard;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

/** Arranges the board, game status, notation and analysis panes. */
final class MainView extends BorderPane {

    /** Main board shared by the live game and independent workspaces. */
    private final ChessBoard board = new ChessBoard();
    /** Navigation and the lifetime of timed review. */
    private final NotationPane notation;
    /** Independent analysis document and cursor. */
    private final StudyViewModel study = new StudyViewModel();
    /** Visible mode selector and its associated tools. */
    private final TabPane tabs;
    /** Study pane and its archive recovery service. */
    private final StudyPane studyPane;
    /** Asynchronous analyses bound to the independent study cursor. */
    private final AnalysisViewModel analysis = new AnalysisViewModel(study, Platform::runLater);
    /** Engine controls and preview arrow selection. */
    private final AnalysisPane analysisPane;
    /** Opening explorer and endgame teaching pane. */
    private final KnowledgePane knowledgePane;
    /** Path used to load and replace the saved preferences. */
    private final Path preferencesFile;

    /** One owned information window at a time. */
    private AboutWindow about;

    /**
     * Builds the workspace and binds it to its view model.
     *
     * @param model workspace state and UI commands
     * @param data local application data directory
     * @param recoveryEnabled whether automatic recovery files are enabled
     * @param browse explicit browser action for reviewed links
     */
    MainView(GameViewModel model, Path data, boolean recoveryEnabled, Consumer<String> browse) {
        preferencesFile = data.resolve("settings.properties");
        getStyleClass().add("nchess");
        applyTheme(board, model.settings().theme());
        board.drawingEnabledProperty().set(true);
        board.reducedMotionProperty().set(model.settings().reducedMotion());
        notation = new NotationPane(model, () -> practiseInStudy(model));
        board.drawingsProperty().addListener((observable, old, drawing) -> {
            if (!BoardMarkings.EMPTY.equals(drawing)) {
                notation.pausePlayback();
            }
        });
        analysis.configure(model.settings());
        getStylesheets().add(MainView.class.getResource("nchess.css").toExternalForm());

        studyPane = new StudyPane(study, model, data, recoveryEnabled);
        analysisPane = new AnalysisPane(study, analysis);
        knowledgePane = new KnowledgePane(study, model::settings);
        tabs = inspector(model);
        board.orientationProperty().bind(model.orientationProperty());
        board.editableProperty().bind(Bindings.createBooleanBinding(() ->
                isStudy() ? currentReplay() == null : model.humanTurnProperty().get(),
                tabs.getSelectionModel().selectedIndexProperty(), model.humanTurnProperty(),
                analysisPane.replayProperty(), knowledgePane.replayProperty()));
        board.setOnMoveRequested(move -> {
            if (isStudy()) {
                study.play(move);
            } else {
                model.play(move);
            }
        });
        Runnable refresh = () -> renderBoard(model);
        model.positionProperty().addListener(observable -> refresh.run());
        model.markingsProperty().addListener(observable -> refresh.run());
        study.selectionProperty().addListener(observable -> refresh.run());
        analysisPane.previewProperty().addListener(observable -> refresh.run());
        analysisPane.replayProperty().addListener(observable -> refresh.run());
        knowledgePane.replayProperty().addListener(observable -> refresh.run());
        knowledgePane.marksProperty().addListener(observable -> refresh.run());
        tabs.getSelectionModel().selectedIndexProperty().addListener((observable, previous, current) -> {
            notation.pausePlayback();
            board.clearDrawings();
            if (current.intValue() > 0 && previous.intValue() == 0) {
                model.enterStudy();
                if (!study.opened()) {
                    study.open(model.copyGame());
                }
            } else if (current.intValue() == 0) {
                analysis.stop();
                analysisPane.stopPreview();
                model.exitStudy();
            }
            knowledgePane.setActive(current.intValue() == 3);
            refresh.run();
        });

        var boardFrame = new StackPane(board);
        boardFrame.getStyleClass().add("board-frame");
        var workspace = new SplitPane(boardFrame, tabs);
        workspace.setDividerPositions(0.65);
        SplitPane.setResizableWithParent(tabs, false);
        setTop(new VBox(menuBar(model, browse), toolbar(model)));
        setCenter(workspace);
        setBottom(new VBox(clockBar(model), computerStatusBar(model)));
        refresh.run();
    }

    /** Flushes pending study recovery during desktop shutdown. */
    void close() {
        notation.pausePlayback();
        analysis.stop();
        analysisPane.stopPreview();
        knowledgePane.setActive(false);
        studyPane.close();
    }

    /**
     * Exposes the study to desktop integration and analysis tools.
     *
     * @return independently editable variation model
     */
    StudyViewModel study() {
        return study;
    }

    /**
     * Determines which model currently owns the displayed chessboard.
     *
     * @return whether the analysis tab is active
     */
    private boolean isStudy() {
        return tabs.getSelectionModel().getSelectedIndex() > 0;
    }

    /**
     * Returns the replay frame of the currently visible teaching or analysis pane.
     *
     * @return optional temporary board frame, null to display the normal cursor
     */
    private VariationPreview.Frame currentReplay() {
        return switch (tabs.getSelectionModel().getSelectedIndex()) {
            case 2 -> analysisPane.replayProperty().get();
            case 3 -> knowledgePane.replayProperty().get();
            default -> null;
        };
    }

    /**
     * Publishes the selected position from one workspace, including matching annotations.
     *
     * @param model live game and notation
     */
    private void renderBoard(GameViewModel model) {
        if (isStudy()) {
            var replay = currentReplay();
            if (replay != null) {
                board.showPosition(replay.position(),
                        new BoardMarkings(java.util.Optional.of(replay.lastMove()), Map.of(), List.of()));
                return;
            }
            var node = study.selectionProperty().get().node();
            var preview = tabs.getSelectionModel().getSelectedIndex() == 2 ? analysisPane.previewProperty().get() : null;
            List<BoardMarkings.Arrow> arrows = preview == null ? List.of()
                    : List.of(new BoardMarkings.Arrow(preview.from(), preview.to(), "Enginevorschlag"));
            var marks = tabs.getSelectionModel().getSelectedIndex() == 3 ? knowledgePane.marksProperty().get() : Map.<de.neitzel.chess.Square, String>of();
            board.showPosition(node.position(), new BoardMarkings(node.move(), marks, arrows));
        } else {
            board.showPosition(model.positionProperty().get(), model.markingsProperty().get());
        }
    }

    /**
     * Creates the main board actions and the active side indicator.
     *
     * @param model source of state and actions
     * @return toolbar for the workspace
     */
    private HBox toolbar(GameViewModel model) {
        var active = new Label();
        active.getStyleClass().add("active-side");
        active.textProperty().bind(model.statusProperty());

        var space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        var fresh = new Button("Neue Partie");
        fresh.setOnAction(event -> new NewGameDialog(getScene().getWindow(), model.setup(), model.settings())
                .showAndWait().ifPresent(setup -> {
                    board.clearDrawings();
                    model.start(setup);
                    tabs.getSelectionModel().selectFirst();
                }));
        var flip = new Button("Brett drehen");
        flip.setOnAction(event -> model.flipBoard());
        var resign = new Button("Aufgeben");
        resign.disableProperty().bind(model.inProgressProperty().not().or(model.reviewProperty().greaterThanOrEqualTo(0))
                .or(tabs.getSelectionModel().selectedIndexProperty().isNotEqualTo(0)));
        resign.setOnAction(event -> {
            var confirm = new Alert(Alert.AlertType.CONFIRMATION, "Partie aufgeben?", ButtonType.YES, ButtonType.NO);
            confirm.initOwner(getScene().getWindow());
            confirm.showAndWait().filter(ButtonType.YES::equals).ifPresent(button -> model.resign());
        });

        var settings = new Button("Einstellungen");
        settings.setOnAction(event -> settings(model));
        var toolbar = new HBox(8, fresh, active, space, drawMenu(model), resign, flip, settings);
        toolbar.getStyleClass().add("workspace-toolbar");
        toolbar.addEventFilter(javafx.event.ActionEvent.ACTION, event -> notation.pausePlayback());
        toolbar.addEventFilter(javafx.scene.input.MouseEvent.MOUSE_PRESSED, event -> notation.pausePlayback());
        toolbar.setAlignment(Pos.CENTER_LEFT);
        return toolbar;
    }

    /**
     * Provides document and help commands in the system menu on macOS and the window elsewhere.
     *
     * @param model workspace state and UI commands
     * @param browse external navigation for project links
     * @return main menu bar
     */
    private MenuBar menuBar(GameViewModel model, Consumer<String> browse) {
        var info = new MenuItem("Über NChess");
        info.setOnAction(event -> {
            if (about != null) {
                about.setIconified(false);
                about.toFront();
                return;
            }
            var owner = (javafx.stage.Stage) getScene().getWindow();
            try {
                about = new AboutWindow(owner, model.settings(), analysis.findingProperty().get(), browse);
                about.setOnHidden(hidden -> about = null);
                about.show();
            } catch (IOException failure) {
                var error = new Alert(Alert.AlertType.ERROR, "Die Projektinformationen konnten nicht geladen werden.");
                error.initOwner(owner);
                error.show();
            }
        });
        var file = checkpointMenu(model);
        var help = new Menu("Hilfe", null, info);
        file.setOnShowing(event -> notation.pausePlayback());
        help.setOnShowing(event -> notation.pausePlayback());
        var bar = new MenuBar(file, help);
        bar.setId("main-menu");
        bar.setUseSystemMenuBar(System.getProperty("os.name").startsWith("Mac"));
        return bar;
    }

    /**
     * Edits and applies persistent preferences, cancelling work from the previous engine.
     *
     * @param model owner of local settings and active play
     */
    private void settings(GameViewModel model) {
        var owner = getScene().getWindow();
        new SettingsDialog(owner, model.settings()).showAndWait().ifPresent(settings -> {
            try {
                settings.save(preferencesFile);
                boolean relabel = model.settings().notation() != settings.notation();
                model.configure(settings);
                analysis.configure(settings);
                applyTheme(board, settings.theme());
                board.reducedMotionProperty().set(settings.reducedMotion());
                if (relabel) {
                    studyPane.refreshNotation();
                    analysisPane.refreshNotation();
                }
                knowledgePane.settingsChanged();
            } catch (IOException failure) {
                var alert = new Alert(Alert.AlertType.ERROR, failure.getMessage());
                alert.initOwner(owner);
                alert.setHeaderText("Einstellungen konnten nicht gespeichert werden");
                alert.showAndWait();
            }
        });
    }

    /**
     * Applies a chessboard color preset through inherited looked-up CSS colors.
     *
     * @param board live or practice board
     * @param theme selected accessible color theme
     */
    static void applyTheme(ChessBoard board, AppSettings.Theme theme) {
        board.getStyleClass().removeAll("blue-theme", "contrast-theme");
        switch (theme) {
            case BLUE -> board.getStyleClass().add("blue-theme");
            case CONTRAST -> board.getStyleClass().add("contrast-theme");
            case SAGE -> { }
        }
    }

    /**
     * Creates local checkpoint actions.
     *
     * @param model owner of the saved game and clock state
     * @return save and reopen actions
     */
    private Menu checkpointMenu(GameViewModel model) {
        var save = new MenuItem("Spielstand speichern");
        save.setOnAction(event -> checkpoint(model, true));
        var open = new MenuItem("Spielstand öffnen");
        open.setOnAction(event -> checkpoint(model, false));
        var lesson = action("Lehrpartie öffnen", this::openTeachingGame);
        var pgnOpen = action("PGN öffnen", () -> studyPane.files().importPgn(false, this::openStudy));
        var pgnPaste = action("PGN einfügen", () -> studyPane.files().importPgn(true, this::openStudy));
        var pgnSave = action("PGN exportieren", () -> studyPane.files().exportPgn(exportTree(model), false));
        var pgnCopy = action("PGN kopieren", () -> studyPane.files().exportPgn(exportTree(model), true));
        var editFen = action("Stellung bearbeiten", () -> setUp(model, shownPosition(model)));
        var copyFen = action("FEN kopieren", () -> {
            var content = new ClipboardContent();
            content.putString(Fen.format(shownPosition(model)));
            Clipboard.getSystemClipboard().setContent(content);
        });
        var pasteFen = action("FEN einfügen", () -> pastePosition(model));
        return new Menu("Datei", null, lesson, new SeparatorMenuItem(), save, open, new SeparatorMenuItem(), pgnOpen, pgnPaste, pgnSave,
                pgnCopy, new SeparatorMenuItem(), editFen, copyFen, pasteFen);
    }

    /**
     * Creates a named file or clipboard menu item.
     *
     * @param name displayed action
     * @param operation command to run
     * @return configured action
     */
    private static MenuItem action(String name, Runnable operation) {
        var item = new MenuItem(name);
        item.setOnAction(event -> operation.run());
        return item;
    }

    /**
     * Returns the position currently visible to the user.
     *
     * @param model live game
     * @return active study or game position
     */
    private Position shownPosition(GameViewModel model) {
        return isStudy() ? study.selectionProperty().get().node().position() : model.positionProperty().get();
    }

    /**
     * Copies the active study or live line for PGN export.
     *
     * @param model live game
     * @return independent exportable document
     */
    private VariationTree exportTree(GameViewModel model) {
        return isStudy() ? study.snapshot() : model.copyGame().tree();
    }

    /** Opens the original included teaching game using the normal study entry point. */
    private void openTeachingGame() {
        try {
            studyPane.files().saveRecovery();
            openStudy(TeachingGame.load());
        } catch (IOException failure) {
            var alert = new Alert(Alert.AlertType.ERROR, failure.getMessage());
            alert.initOwner(getScene().getWindow());
            alert.setHeaderText("Lehrpartie konnte nicht geöffnet werden");
            alert.showAndWait();
        }
    }

    /**
     * Opens a validated game in the independent analysis workspace.
     *
     * @param tree tree created from PGN or a position draft
     */
    void openStudy(VariationTree tree) {
        study.open(tree);
        tabs.getSelectionModel().select(1);
    }

    /**
     * Parses a clipboard FEN without damaging the current document on failure.
     *
     * @param model current live game
     */
    private void pastePosition(GameViewModel model) {
        try {
            String text = Clipboard.getSystemClipboard().getString();
            if (text == null || text.isBlank()) {
                throw new IllegalArgumentException("Zwischenablage enthält keine FEN.");
            }
            setUp(model, Fen.parse(text));
        } catch (IllegalArgumentException invalid) {
            var alert = new Alert(Alert.AlertType.ERROR, invalid.getMessage());
            alert.setHeaderText("FEN konnte nicht eingefügt werden");
            alert.initOwner(getScene().getWindow());
            alert.showAndWait();
        }
    }

    /**
     * Commits a verified draft either to a new study or as a new local game.
     *
     * @param model live game and current playing options
     * @param position snapshot to use for initial draft
     */
    private void setUp(GameViewModel model, Position position) {
        new PositionSetupDialog(getScene().getWindow(), position).showAndWait().ifPresent(selection -> {
            if (selection.play()) {
                var setup = model.setup();
                board.clearDrawings();
                model.start(new GameSetup(selection.position(), setup.humanSide(), setup.level(), setup.timeControl()));
                tabs.getSelectionModel().selectFirst();
            } else {
                studyPane.files().saveRecovery();
                openStudy(new VariationTree(selection.position()));
            }
        });
    }

    /**
     * Prompts for a checkpoint path and reports failures without replacing the open game.
     *
     * @param model owner of the current session
     * @param save whether to write the selected file
     */
    private void checkpoint(GameViewModel model, boolean save) {
        var picker = new FileChooser();
        picker.setTitle(save ? "Spielstand speichern" : "Spielstand öffnen");
        picker.getExtensionFilters().add(new FileChooser.ExtensionFilter("NChess-Spielstand", "*.nchess-state"));
        if (save) {
            picker.setInitialFileName("Partie.nchess-state");
        }
        var owner = getScene().getWindow();
        var file = save ? picker.showSaveDialog(owner) : picker.showOpenDialog(owner);
        if (file != null) {
            try {
                if (save) {
                    model.saveCheckpoint(file.toPath());
                } else {
                    model.loadCheckpoint(file.toPath());
                    board.clearDrawings();
                    tabs.getSelectionModel().selectFirst();
                }
            } catch (IOException | IllegalArgumentException | IllegalStateException failure) {
                var error = new Alert(Alert.AlertType.ERROR, failure.getMessage());
                error.setHeaderText(save ? "Spielstand konnte nicht gespeichert werden" : "Spielstand konnte nicht geöffnet werden");
                error.initOwner(owner);
                error.showAndWait();
            }
        }
    }

    /**
     * Displays both clocks and an explicit pause and resume action for timed games.
     *
     * @param model owner of the clock and game state
     * @return clock bar that is hidden for games without a time control
     */
    private HBox clockBar(GameViewModel model) {
        var white = new Label();
        white.textProperty().bind(Bindings.createStringBinding(() ->
                "Weiß " + GameViewModel.clockLabel(model.clockProperty().get().white()), model.clockProperty()));
        var black = new Label();
        black.textProperty().bind(Bindings.createStringBinding(() ->
                "Schwarz " + GameViewModel.clockLabel(model.clockProperty().get().black()), model.clockProperty()));
        var pause = new Button();
        pause.textProperty().bind(Bindings.createStringBinding(() ->
                model.clockProperty().get().running() ? "Uhr pausieren" : "Fortsetzen", model.clockProperty()));
        pause.disableProperty().bind(model.inProgressProperty().not().or(tabs.getSelectionModel().selectedIndexProperty().isNotEqualTo(0)));
        pause.setOnAction(event -> model.togglePause());
        var clocks = new HBox(16, white, black, pause);
        clocks.getStyleClass().add("chess-clocks");
        clocks.setAlignment(Pos.CENTER_LEFT);
        clocks.visibleProperty().bind(Bindings.createBooleanBinding(() ->
                model.clockProperty().get().settings().timed(), model.clockProperty()));
        clocks.managedProperty().bind(clocks.visibleProperty());
        return clocks;
    }

    /**
     * Displays the current or most recently completed computer search.
     *
     * @param model owner of the search status
     * @return status strip below the board and clocks
     */
    private HBox computerStatusBar(GameViewModel model) {
        var text = new Label();
        text.textProperty().bind(model.computerStatusProperty());
        text.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(text, Priority.ALWAYS);
        var help = new Label("Rechtsklick für Ring · Mit rechter Taste ziehen für Pfeil");
        var keys = "M für Ring · A an Start und Ziel für Pfeil · Esc zum Abbrechen · Entf zum Löschen";
        help.setTooltip(new Tooltip(keys));
        board.setAccessibleHelp(keys);
        var clear = new Button("Markierungen löschen");
        clear.setId("clear-drawings");
        clear.setMinWidth(Region.USE_PREF_SIZE);
        clear.disableProperty().bind(board.drawingsProperty().isEqualTo(BoardMarkings.EMPTY));
        clear.setOnAction(event -> board.clearDrawings());
        var status = new HBox(10, text, help, clear);
        status.getStyleClass().add("computer-status");
        status.setAlignment(Pos.CENTER_LEFT);
        return status;
    }

    /**
     * Offers draw agreement in hotseat games and official draw claims in either mode.
     *
     * @param model owner of game state
     * @return draw action menu
     */
    private MenuButton drawMenu(GameViewModel model) {
        var claim = new MenuItem("Remis reklamieren");
        claim.setOnAction(event -> showDrawClaims(model));
        var agree = new MenuItem("Remis vereinbaren");
        agree.setOnAction(event -> {
            var confirm = new Alert(Alert.AlertType.CONFIRMATION, "Stimmen beide Spieler dem Remis zu?",
                    ButtonType.YES, ButtonType.NO);
            confirm.initOwner(getScene().getWindow());
            confirm.showAndWait().filter(ButtonType.YES::equals).ifPresent(button -> model.agreeDraw());
        });
        var menu = new MenuButton("Remis", null, claim, agree);
        menu.disableProperty().bind(model.inProgressProperty().not().or(model.reviewProperty().greaterThanOrEqualTo(0))
                .or(tabs.getSelectionModel().selectedIndexProperty().isNotEqualTo(0)));
        menu.setOnShowing(event -> {
            claim.setDisable(!model.humanTurnProperty().get());
            agree.setDisable(model.setup().humanSide().isPresent());
        });
        return menu;
    }

    /**
     * Presents applicable direct or announced-move draw claims.
     *
     * @param model owner of active game history
     */
    private void showDrawClaims(GameViewModel model) {
        var byLabel = new LinkedHashMap<String, SearchResult.Claim>();
        for (var claim : model.drawClaims()) {
            String label = switch (claim.rule()) {
                case THREEFOLD_REPETITION -> "Dreifache Wiederholung";
                case FIFTY_MOVE_RULE -> "50-Züge-Regel";
            };
            label += claim.announcedMove()
                    .map(move -> " nach angekündigtem " + model.settings().notation().display(San.format(model.positionProperty().get(), move)))
                    .orElse("");
            byLabel.put(label, claim);
        }
        if (byLabel.isEmpty()) {
            var notice = new Alert(Alert.AlertType.INFORMATION, "Aktuell ist keine Remisreklamation möglich.");
            notice.initOwner(getScene().getWindow());
            notice.showAndWait();
            return;
        }
        var choose = new ChoiceDialog<>(byLabel.keySet().iterator().next(), FXCollections.observableArrayList(byLabel.keySet()));
        choose.initOwner(getScene().getWindow());
        choose.setTitle("Remis reklamieren");
        choose.setHeaderText("Verfügbare Reklamation auswählen");
        choose.showAndWait().map(byLabel::get).ifPresent(model::claimDraw);
    }

    /**
     * Replaces the study only with the user's consent and starts at the selected ply.
     *
     * @param model local game to copy
     */
    private void practiseInStudy(GameViewModel model) {
        int ply = model.displayedPly();
        if (study.edited()) {
            var confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Die bearbeitete Analyse durch eine Übungskopie ersetzen?", ButtonType.YES, ButtonType.CANCEL);
            confirm.initOwner(getScene().getWindow());
            if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.YES) {
                return;
            }
            studyPane.files().saveRecovery();
        }
        tabs.getSelectionModel().select(1);
        study.open(model.copyGame(ply));
    }

    /**
     * Reserves the adjacent desktop panes for notation and analysis results.
     *
     * @param model source of current display options
     * @return tab container
     */
    private TabPane inspector(GameViewModel model) {
        var trainer = new Button("Italienisch üben …");
        trainer.setId("italian-trainer");
        trainer.setOnAction(event -> {
            try {
                var session = new TrainingSession(TrainingCard.italian(), preferencesFile.resolveSibling("italian.progress"));
                TrainerPane.open(getScene().getWindow(), session, model.settings(), "Italienische Partie");
            } catch (IOException failure) {
                var notice = new Alert(Alert.AlertType.ERROR, failure.getMessage());
                notice.initOwner(getScene().getWindow());
                notice.showAndWait();
            }
        });
        var tactics = ExercisePicker.button("tactics", "Taktik üben",
                preferencesFile.resolveSibling("tactics.progress"), model);
        var endings = ExercisePicker.button("endings", "Endspiele üben",
                preferencesFile.resolveSibling("endings.progress"), model);
        var review = new Button("Partie auswerten …");
        review.setId("review");
        review.setOnAction(event -> ReviewDialog.open(getScene().getWindow(), model, study.snapshot(),
                preferencesFile.resolveSibling("personal.tasks")));
        var profile = new Button("Wiederholen und Profil …");
        profile.setId("profile");
        profile.setOnAction(event -> ProfileDialog.open(getScene().getWindow(), model.settings(),
                preferencesFile.toAbsolutePath().getParent()));
        var lesson = new Button("Lernpaket erstellen oder öffnen …");
        lesson.setId("lesson-file");
        lesson.setOnAction(event -> LessonDialog.open(getScene().getWindow(), study.selectionProperty().get().path(),
                preferencesFile.resolveSibling("lessons.progress"), model.settings()));
        var learning = new ScrollPane(new VBox(6, trainer, tactics, endings, review, profile, lesson, knowledgePane));
        learning.setFitToWidth(true);
        var tabs = new TabPane(new Tab("Notation", notation), new Tab("Analyse", studyPane),
                new Tab("Engine", analysisPane), new Tab("Lehre", learning));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.setMinWidth(270);
        return tabs;
    }
}
