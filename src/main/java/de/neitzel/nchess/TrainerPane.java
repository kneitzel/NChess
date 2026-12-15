package de.neitzel.nchess;

import java.io.IOException;

import de.neitzel.chess.Side;
import de.neitzel.chess.Position;
import de.neitzel.chess.game.GameRules;
import de.neitzel.chess.game.DrawClaim;
import de.neitzel.chess.endgame.Syzygy;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import javafx.application.Platform;
import de.neitzel.chessfx.BoardOrientation;
import de.neitzel.chessfx.ChessBoard;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/** FX-thread view of a separate local practice board. */
final class TrainerPane extends BorderPane {
    /** Exercise state without access to the game or study. */
    private final TrainingSession session;
    /** Optional local table settings, never downloaded. */
    private final AppSettings settings;
    /** Probe result and draw information are distinct from lesson feedback. */
    private final Label status = new Label();
    /** Only an explicit click starts the local probe. */
    private final Button probe = new Button("Tabelle prüfen");
    /** Render version for discarding late answers. */
    private long revision;
    /** Local input control. */
    private final ChessBoard board = new ChessBoard();
    /** Visible learning goal. */
    private final Label goal = new Label();
    /** Feedback appears only after requesting a hint or trying a move. */
    private final Label feedback = new Label();
    /** Control for progressive hints. */
    private final Button hint = new Button("Hinweis");
    /** Enables independent play after a decision. */
    private final Button explore = new Button("Frei weiterspielen");

    /**
     * Connects the board to its session.
     * @param session independent practice session
     * @param settings existing display preferences
     */
    TrainerPane(TrainingSession session, AppSettings settings) {
        this.session = session;
        this.settings = settings;
        setPadding(new Insets(10));
        getStylesheets().add(TrainerPane.class.getResource("nchess.css").toExternalForm());
        MainView.applyTheme(board, settings.theme());
        board.reducedMotionProperty().set(settings.reducedMotion());
        board.setOnMoveRequested(move -> perform(() -> session.play(move)));
        var side = new ChoiceBox<String>();
        side.getItems().addAll("Weiß", "Schwarz");
        side.setValue(session.side() == Side.WHITE ? "Weiß" : "Schwarz");
        side.setDisable(session.deck(Side.WHITE).isEmpty() || session.deck(Side.BLACK).isEmpty());
        side.setOnAction(event -> perform(() -> session.select("Weiß".equals(side.getValue())
                ? Side.WHITE : Side.BLACK)));
        hint.setId("training-hint");
        hint.setOnAction(event -> perform(session::hint));
        var again = new Button("Zum Ausgangspunkt");
        again.setOnAction(event -> perform(session::reset));
        var next = new Button("Nächste Aufgabe");
        next.setOnAction(event -> perform(session::next));
        explore.setOnAction(event -> perform(session::explore));
        goal.setWrapText(true);
        goal.setStyle("-fx-font-weight: bold; -fx-font-size: 15px;");
        feedback.setWrapText(true);
        feedback.setMinHeight(65);
        var actions = new FlowPane(8, 8, side, hint, again, explore, next);
        setTop(new VBox(8, actions, goal));
        setCenter(board);
        status.setWrapText(true);
        probe.setOnAction(event -> probe());
        if (session.card().id().contains(".endings.")) {
            setBottom(new VBox(4, feedback, status, probe));
        } else {
            setBottom(feedback);
        }
        setPrefSize(680, 600);
        refresh();
    }

    /**
     * Describes the actual half-move clock, including automatic game endings.
     * @param position displayed position
     * @return rule status without positional evaluation
     */
    static String clock(Position position) {
        var path = List.of(position);
        String label = "50-Züge-Regel · " + position.halfmoveClock() + " von 100 Halbzügen";
        if (GameRules.automaticResult(path).isPresent()) {
            return label + " · Partie beendet";
        }
        return label + (GameRules.canClaim(path, DrawClaim.FIFTY_MOVE_RULE, Optional.empty())
                ? " · Remis beanspruchbar" : "");
    }

    /** Queries the configured local installation away from the FX thread. */
    private void probe() {
        var position = session.board();
        var version = revision;
        probe.setDisable(true);
        var local = new Syzygy(settings.fathom().orElseThrow(), settings.tables().orElseThrow(),
                Duration.ofSeconds(2));
        Thread.startVirtualThread(() -> {
            var result = local.probe(position);
            Platform.runLater(() -> {
                if (revision == version && getScene() != null) {
                    var value = result.wdl().map(w -> switch (w) {
                        case WIN -> "Gewinn";
                        case LOSS -> "Verlust";
                        case DRAW -> "Remis";
                        case CURSED_WIN, BLESSED_LOSS -> "Remis mit 50-Züge-Regel";
                    }).orElse("Keine passende Tabelle oder Antwort");
                    status.setText(clock(position) + " · Syzygy für die Seite am Zug · " + value);
                    probe.setDisable(false);
                }
            });
        });
    }

    /** Updates both presentation and input after the current action. */
    private void refresh() {
        revision++;
        var list = session.deck(session.side());
        boolean configured = settings.fathom().isPresent() && settings.tables().isPresent();
        probe.setDisable(!configured || GameRules.automaticResult(List.of(session.board())).isPresent());
        status.setText(clock(session.board()) + (configured ? " · Lokale Tabellen eingestellt"
                : " · Keine lokalen Tabellen eingestellt"));
        goal.setText((list.indexOf(session.card()) + 1) + "/" + list.size() + " · " + session.card().plan().goal());
        board.setOrientation(session.side() == Side.WHITE ? BoardOrientation.WHITE : BoardOrientation.BLACK);
        board.setPosition(session.board());
        board.setEditable(session.ready());
        hint.setDisable(session.exploring() || !session.ready() || session.hints() >= session.card().hints().size());
        hint.setText("Hinweis " + session.hints() + "/" + session.card().hints().size());
        explore.setDisable(session.exploring());
        feedback.setText(session.feedback().isEmpty() ? "Spiele deinen Zug auf dem Brett." : session.feedback());
    }

    /**
     * Reports local write failures without touching the original game.
     * @param action user command
     */
    private void perform(Action action) {
        try {
            action.run();
            refresh();
        } catch (IOException failure) {
            refresh();
            feedback.setText("Lernstand nicht gespeichert. " + failure.getMessage());
        }
    }

    /**
     * Opens a modal exercise with its own local progress file.
     * @param owner application window
     * @param session validated exercise data
     * @param settings display options
     * @param title name of the lesson
     */
    static void open(Window owner, TrainingSession session, AppSettings settings, String title) {
        var dialog = new Dialog<ButtonType>();
        dialog.initOwner(owner);
        dialog.setTitle(title);
        dialog.setResizable(true);
        dialog.getDialogPane().setContent(new TrainerPane(session, settings));
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        ((Button) dialog.getDialogPane().lookupButton(ButtonType.CLOSE)).setText("Schließen");
        dialog.showAndWait();
    }

    /** A local command that can persist a profile change. */
    private interface Action {
        /**
         * Applies the command.
         * @throws IOException if the local state could not be saved
         */
        void run() throws IOException;
    }
}
