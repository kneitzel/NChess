package de.neitzel.nchess;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import de.neitzel.chess.ChessRules;
import de.neitzel.chess.Side;
import de.neitzel.chess.notation.San;
import de.neitzel.chess.study.VariationTree;
import de.neitzel.chessfx.BoardOrientation;
import de.neitzel.chessfx.ChessBoard;
import javafx.concurrent.Task;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/** Collects independent guesses before launching a private, cancellable comparison. */
final class ReviewDialog {
    /** Utility class. */
    private ReviewDialog() {}

    /**
     * Opens a local selection, never sending a board to a configured external engine.
     * @param owner main window
     * @param model original local game
     * @param study independent study snapshot
     * @param file private tasks
     */
    static void open(Window owner, GameViewModel model, VariationTree study, Path file) {
        var dialog = new Dialog<ButtonType>();
        dialog.setTitle("Eigene Partie auswerten");
        dialog.initOwner(owner);
        var local = model.copyGame().tree();
        var times = model.reviewTimes();
        var source = new ChoiceBox<String>();
        source.getItems().addAll("Lokale Partie", "Analyse · Hauptvariante");
        source.getSelectionModel().select(times.isPresent() ? 0 : 1);
        var color = new ChoiceBox<String>();
        color.getItems().addAll("Weiß", "Schwarz");
        color.getSelectionModel().selectFirst();
        var decisions = new ComboBox<PersonalReview.Point>();
        var moves = new ComboBox<String>();
        moves.setPromptText("Mein Zug (SAN)");
        var note = new TextField();
        note.setPromptText("Markierung, bis 200 Zeichen");
        var board = new ChessBoard();
        board.setEditable(false);
        board.setPrefSize(330, 330);
        var chosen = new ListView<PersonalReview.Pick>();
        chosen.setPrefSize(320, 95);
        var add = new Button("Merken");
        var remove = new Button("Entfernen");
        var search = new Button("Lokal vergleichen");
        var practice = new Button("Eigene Aufgaben öffnen");
        var consent = new CheckBox("Partie beendet und für meine lokale Nutzung erlaubt");
        var result = new TextArea();
        result.setEditable(false);
        result.setPrefRowCount(5);
        result.setWrapText(true);
        var inputs = new VBox(7, new HBox(8, source, color), decisions, moves, note,
                new HBox(8, add, remove), chosen, consent, search);
        moves.valueProperty().addListener((o, a, b) -> add.setDisable(b == null));
        add.setDisable(true);
        decisions.valueProperty().addListener((o, old, point) -> {
            moves.setValue(null);
            moves.getItems().clear();
            note.clear();
            board.setVisible(point != null);
            if (point != null) {
                var root = point.board();
                board.setPosition(root);
                board.setOrientation(root.sideToMove() == Side.WHITE ? BoardOrientation.WHITE : BoardOrientation.BLACK);
                moves.getItems().setAll(ChessRules.legalMoves(root).stream().map(m -> San.format(root, m)).sorted().toList());
            }
        });
        Runnable refresh = () -> {
            chosen.getItems().clear();
            consent.setSelected(false);
            boolean live = source.getSelectionModel().getSelectedIndex() == 0;
            var side = color.getSelectionModel().getSelectedIndex() == 0 ? Side.WHITE : Side.BLACK;
            var points = PersonalReview.points(live ? local : study, side, live ? times : Optional.empty());
            decisions.getItems().setAll(points);
            decisions.getSelectionModel().selectFirst();
            board.setVisible(!points.isEmpty());
            result.setText(points.isEmpty() ? "Keine abgeschlossene Partie mit Zügen dieser Farbe."
                    : "Wähle bis zu drei Stellen und jeweils zuerst deinen Zug. Der Vergleich speichert die Übungen lokal.");
        };
        source.setOnAction(e -> refresh.run());
        color.setOnAction(e -> refresh.run());
        refresh.run();
        add.setOnAction(e -> {
            var point = decisions.getValue();
            if (point == null || moves.getValue() == null) {
                return;
            }
            try {
                var pick = new PersonalReview.Pick(point, San.parse(point.board(), moves.getValue()), note.getText());
                chosen.getItems().removeIf(item -> item.point().equals(point));
                if (chosen.getItems().size() < 3) {
                    chosen.getItems().add(pick);
                } else {
                    result.setText("Bitte zuerst eine der drei Stellen entfernen.");
                }
            } catch (IllegalArgumentException invalid) {
                result.setText(invalid.getMessage());
            }
        });
        remove.setOnAction(e -> chosen.getItems().remove(chosen.getSelectionModel().getSelectedItem()));
        search.disableProperty().bind(consent.selectedProperty().not().or(javafx.beans.binding.Bindings.isEmpty(chosen.getItems())));
        search.setOnAction(e -> {
            var frozen = List.copyOf(chosen.getItems());
            var task = new Task<List<PersonalReview.Entry>>() {
                @Override protected List<PersonalReview.Entry> call() {
                    return PersonalReview.analyze(frozen, this::isCancelled);
                }
            };
            dialog.setOnHidden(event -> task.cancel());
            inputs.setDisable(true);
            result.setText("Lokale Suche · Schließen bricht ab.");
            task.setOnFailed(event -> {
                inputs.setDisable(false);
                result.setText("Vergleich abgebrochen. Prüfe Stellung und Partieende.");
            });
            task.setOnSucceeded(event -> {
                if (!dialog.isShowing()) {
                    return;
                }
                inputs.setDisable(false);
                try {
                    PersonalReview.append(file, task.getValue());
                    result.setText(task.getValue().stream().map(PersonalReview.Entry::evidence)
                            .collect(Collectors.joining("\n\n")));
                    chosen.getItems().clear();
                } catch (IOException failure) {
                    result.setText("Speichern fehlgeschlagen. " + failure.getMessage());
                }
            });
            Thread.startVirtualThread(task);
        });
        practice.disableProperty().bind(inputs.disableProperty());
        practice.setOnAction(e -> {
            try {
                var entries = PersonalReview.exercises(PersonalReview.load(file));
                if (entries.isEmpty()) {
                    result.setText("Noch keine eigenen Aufgaben gespeichert.");
                    return;
                }
                var session = new TrainingSession(entries.stream().map(Exercise::card).toList(),
                        file.resolveSibling("personal.progress"));
                ExercisePicker.choose(practice.getScene().getWindow(), "Eigene Aufgaben", entries, session, model.settings());
            } catch (IOException failure) {
                new Alert(Alert.AlertType.ERROR, failure.getMessage()).showAndWait();
            }
        });
        dialog.getDialogPane().setContent(new VBox(8, new HBox(12, board, inputs),
                new Label("Intern · je Zug höchstens 2 Antwort-Halbzüge, 4.000 Knoten, 2 Sekunden"), result, practice));
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.setResizable(true);
        dialog.showAndWait();
    }
}
