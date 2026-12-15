package de.neitzel.nchess;

import java.util.List;

import de.neitzel.chess.Side;
import de.neitzel.chessfx.ChessBoard;
import javafx.beans.binding.Bindings;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Separates visual navigation, reversible live decisions and independent practice. */
final class NotationPane extends VBox {

    /** Owner of the played line. */
    private final GameViewModel model;
    /** Automatic cursor navigation independent of the live clock. */
    private final GamePlayback playback;
    /** Suppresses feedback from selecting the cursor row programmatically. */
    private boolean selecting;

    /**
     * Binds the notation list to the live game without changing it during review.
     *
     * @param model original local game
     * @param analyse opens a separate copy at the selected position
     */
    NotationPane(GameViewModel model, Runnable analyse) {
        super(7);
        this.model = model;
        playback = new GamePlayback(model);
        getStyleClass().add("notation-pane");
        var moves = new ListView<>(model.notation());
        moves.setOnMousePressed(event -> pausePlayback());
        moves.setPlaceholder(new Label("Noch keine Züge"));
        moves.setAccessibleText("Partienotation");
        moves.setMinHeight(42);
        setVgrow(moves, Priority.ALWAYS);
        moves.getSelectionModel().selectedIndexProperty().addListener((observable, old, selected) -> {
            if (!selecting && selected.intValue() >= 0) {
                playback.seek(selected.intValue() + 1);
            }
        });
        model.reviewProperty().addListener(observable -> {
            selecting = true;
            try {
                int row = model.displayedPly() - 1;
                if (model.reviewProperty().get() < 0 || row < 0) {
                    moves.getSelectionModel().clearSelection();
                } else {
                    moves.getSelectionModel().select(row);
                }
                moves.scrollTo(Math.max(0, row));
            } finally {
                selecting = false;
            }
        });
        var caption = new Label();
        caption.textProperty().bind(Bindings.createStringBinding(() -> {
            int ply = model.reviewProperty().get();
            if (ply < 0) {
                return "Aktuelle Stellung";
            }
            return ply == 0 ? "Rückblick · Anfang" : "Rückblick · " + model.notation().get(ply - 1);
        }, model.reviewProperty(), model.notation()));
        caption.getStyleClass().add("notation-position");
        var analysis = new MenuItem("In der Analyse üben");
        analysis.setOnAction(event -> analyse.run());
        var computer = new MenuItem("Gegen Computer üben …");
        computer.setOnAction(event -> choosePractice());
        var practice = new MenuButton("Hier üben", null, analysis, computer);
        practice.setId("practice");
        practice.setOnShowing(event -> pausePlayback());
        var heading = new HBox(6, caption, practice);
        caption.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(caption, Priority.ALWAYS);
        heading.setAlignment(Pos.CENTER_LEFT);
        getChildren().addAll(heading, moves, navigation(), transport(), decisions(model));
    }

    /**
     * Creates controls that move only the cursor, including the starting position.
     *
     * @return review controls
     */
    private HBox navigation() {
        var previous = new Button("←");
        previous.setId("review-back");
        previous.setAccessibleText("Vorherige Stellung");
        previous.setOnAction(event -> playback.seek(model.displayedPly() - 1));
        previous.disableProperty().bind(model.reviewProperty().isEqualTo(0).or(Bindings.isEmpty(model.notation())));
        var next = new Button("→");
        next.setId("review-next");
        next.setAccessibleText("Nächste Stellung");
        next.setOnAction(event -> playback.seek(model.displayedPly() + 1));
        var live = new Button("Zur Partie");
        live.setId("review-live");
        live.setOnAction(event -> playback.seek(model.notation().size()));
        next.disableProperty().bind(model.reviewProperty().lessThan(0));
        live.disableProperty().bind(next.disableProperty());
        var first = new Button("Anfang");
        first.setId("review-start");
        first.setOnAction(event -> playback.seek(0));
        first.disableProperty().bind(previous.disableProperty());
        return new HBox(5, first, previous, next, live);
    }

    /** Stops timed review before switching workspaces or opening a dialog. */
    void pausePlayback() {
        playback.pause();
    }

    /**
     * Builds the automatic review controls and a jump field for numbered moves.
     *
     * @return playback, speed and direct navigation
     */
    private HBox transport() {
        var play = new Button();
        play.setId("review-play");
        play.textProperty().bind(Bindings.when(playback.playingProperty()).then("Pause").otherwise("Abspielen"));
        play.accessibleTextProperty().bind(Bindings.when(playback.playingProperty())
                .then("Wiedergabe pausieren").otherwise("Partie abspielen"));
        play.setTooltip(new Tooltip("Ab der gewählten Stellung nachspielen. Die Partie läuft weiter."));
        play.setOnAction(event -> playback.toggle());
        play.disableProperty().bind(Bindings.isEmpty(model.notation()));
        var speed = new ChoiceBox<String>();
        speed.setId("review-speed");
        speed.getItems().addAll("0,5 s", "1 s", "2 s", "4 s");
        speed.getSelectionModel().select(1);
        speed.setAccessibleText("Sekunden pro Halbzug");
        speed.setTooltip(new Tooltip("Sekunden pro Halbzug"));
        var intervals = List.of(0.5, 1.0, 2.0, 4.0);
        speed.setOnAction(event -> playback.interval(intervals.get(speed.getSelectionModel().getSelectedIndex())));
        var jump = new TextField();
        jump.setId("review-jump");
        jump.setPromptText("Zug …");
        jump.setPrefColumnCount(5);
        jump.setMinWidth(58);
        jump.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(jump, Priority.ALWAYS);
        String help = "Zugnummer und Eingabetaste, z. B. 12. für Weiß oder 12... für Schwarz";
        jump.setAccessibleText("Zu Zug springen");
        jump.setAccessibleHelp(help);
        jump.setTooltip(new Tooltip(help));
        jump.focusedProperty().addListener((observable, old, focused) -> {
            if (focused) {
                pausePlayback();
            }
        });
        jump.setOnAction(event -> {
            pausePlayback();
            if (model.jump(jump.getText())) {
                jump.clear();
            } else {
                jump.selectAll();
                jump.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("invalid"), true);
                jump.setAccessibleHelp("Zug nicht gefunden. " + help);
                jump.setTooltip(new Tooltip("Zug nicht gefunden. Beispiel 12 oder 12..."));
            }
        });
        jump.textProperty().addListener((observable, old, text) -> {
            jump.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("invalid"), false);
            jump.setTooltip(new Tooltip(help));
            jump.setAccessibleHelp(help);
        });
        jump.disableProperty().bind(play.disableProperty());
        speed.disableProperty().bind(play.disableProperty());
        var row = new HBox(5, play, speed, jump);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    /**
     * Keeps the same decision controls for live play and practice.
     *
     * @param game game receiving the requests
     * @return live history buttons with independent enablement
     */
    private static HBox decisions(GameViewModel game) {
        var undo = new Button("Zug zurücknehmen");
        undo.setId("take-back");
        undo.disableProperty().bind(game.undoableProperty().not());
        undo.setOnAction(event -> game.undo());
        var redo = new Button("Wiederholen");
        redo.setId("repeat-decision");
        redo.disableProperty().bind(game.repeatableProperty().not());
        redo.setOnAction(event -> game.redo());
        var actions = new HBox(6, undo, redo);
        actions.visibleProperty().bind(Bindings.createBooleanBinding(
                () -> game.setup().humanSide().isPresent() && game.inProgressProperty().get(),
                game.clockProperty(), game.inProgressProperty()));
        actions.managedProperty().bind(actions.visibleProperty());
        return actions;
    }

    /** Proposes an earlier start for a terminal position and lets the user choose a color. */
    private void choosePractice() {
        int selected = model.displayedPly();
        int playable = model.practicePly(selected);
        if (playable < 0) {
            var notice = new Alert(Alert.AlertType.INFORMATION,
                    "Die Partie enthält keine spielbare Stellung für eine Computerübung.");
            notice.initOwner(getScene().getWindow());
            notice.showAndWait();
            return;
        }
        String selectedSide = model.practiceSide(playable) == Side.WHITE ? "Weiß" : "Schwarz";
        var choice = new ChoiceDialog<>(selectedSide, List.of("Weiß", "Schwarz"));
        choice.initOwner(getScene().getWindow());
        choice.setTitle("Computerübung ohne Uhr");
        String origin = playable == 0 ? "Ausgangsstellung" : "Nach " + model.notation().get(playable - 1);
        choice.setHeaderText((playable == selected ? "" : "Vorherige spielbare Stellung\n") + origin);
        choice.setContentText("Deine Farbe");
        choice.showAndWait().ifPresent(color -> practice(model.practiceSetup(playable,
                color.equals("Weiß") ? Side.WHITE : Side.BLACK)));
    }

    /**
     * Runs a separate untimed computer game while the original is suspended.
     *
     * @param setup starting position and selected human color
     */
    private void practice(GameSetup setup) {
        var game = new GameViewModel();
        var board = new ChessBoard();
        board.drawingEnabledProperty().set(true);
        board.reducedMotionProperty().set(model.settings().reducedMotion());
        board.getStylesheets().add(NotationPane.class.getResource("nchess.css").toExternalForm());
        MainView.applyTheme(board, model.settings().theme());
        board.orientationProperty().bind(game.orientationProperty());
        board.editableProperty().bind(game.humanTurnProperty());
        board.setOnMoveRequested(game::play);
        Runnable refresh = () -> board.showPosition(game.positionProperty().get(), game.markingsProperty().get());
        game.markingsProperty().addListener(observable -> refresh.run());
        var status = new Label();
        status.textProperty().bind(game.statusProperty());
        var dialog = new Dialog<ButtonType>();
        dialog.initOwner(getScene().getWindow());
        dialog.setTitle("Computerübung ohne Uhr");
        dialog.getDialogPane().setContent(new VBox(8, status, board, decisions(game)));
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        ((Button) dialog.getDialogPane().lookupButton(ButtonType.CLOSE)).setText("Zurück zur Partie");
        model.enterStudy();
        try {
            game.start(setup);
            refresh.run();
            dialog.showAndWait();
        } finally {
            game.stopWorker();
            model.exitStudy();
        }
    }
}
