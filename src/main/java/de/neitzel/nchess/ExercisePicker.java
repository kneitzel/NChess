package de.neitzel.nchess;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.ListView;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/** FX-thread filters for exercises and locally excluded tasks. */
final class ExercisePicker {
    /** Utility class. */
    private ExercisePicker() {}

    /**
     * Creates a button that opens the local chooser and independent training window.
     * @param deck resource name
     * @param name displayed course name
     * @param file local profile
     * @param model owner of the current display preferences
     * @return launch button
     */
    static Button button(String deck, String name, Path file, GameViewModel model) {
        var open = new Button(name + " …");
        open.setId(deck);
        open.setOnAction(event -> {
            var owner = open.getScene().getWindow();
            try {
                var entries = Exercise.load(deck);
                var session = new TrainingSession(entries.stream().map(Exercise::card).toList(), file);
                choose(owner, name, entries, session, model.settings());
            } catch (IOException failure) {
                var notice = new Alert(Alert.AlertType.ERROR, failure.getMessage());
                notice.initOwner(owner);
                notice.showAndWait();
            }
        });
        return open;
    }

    /**
     * Keeps the filter dialog available when the learner returns from the board.
     * @param owner main application window
     * @param name lesson name
     * @param entries checked deck
     * @param session progress and decision cursor
     * @param settings display options
     */
    static void choose(Window owner, String name, List<Exercise> entries,
                               TrainingSession session, AppSettings settings) {
        var dialog = new Dialog<ButtonType>();
        dialog.initOwner(owner);
        dialog.setTitle(name);
        var theme = new ChoiceBox<String>();
        theme.getItems().add("Alle Motive");
        theme.getItems().addAll(entries.stream().map(Exercise::theme).distinct().toList());
        theme.getSelectionModel().selectFirst();
        var level = new ChoiceBox<String>();
        level.getItems().add("Alle Schwierigkeitsgrade");
        level.getItems().addAll(entries.stream().map(Exercise::level).distinct().toList());
        level.getSelectionModel().selectFirst();
        var missed = new CheckBox("Mit Fehlversuch oder Hilfe");
        var hidden = new CheckBox("Ausgesetzte Aufgaben anzeigen");
        var list = new ListView<Exercise>();
        list.setPrefSize(400, 220);
        list.setPlaceholder(new javafx.scene.control.Label("Keine passenden Aufgaben"));
        var start = new Button("Aufgabe öffnen");
        var toggle = new Button();
        Runnable filter = () -> {
            toggle.setText(hidden.isSelected() ? "Wieder aufnehmen" : "Aufgabe aussetzen");
            list.getItems().setAll(entries.stream()
                    .filter(e -> theme.getSelectionModel().getSelectedIndex() == 0 || e.theme().equals(theme.getValue()))
                    .filter(e -> level.getSelectionModel().getSelectedIndex() == 0 || e.level().equals(level.getValue()))
                    .filter(e -> !missed.isSelected() || session.needsReview(e.card()))
                    .filter(e -> session.excluded(e.card()) == hidden.isSelected()).toList());
            list.getSelectionModel().selectFirst();
        };
        start.disableProperty().bind(list.getSelectionModel().selectedItemProperty().isNull().or(hidden.selectedProperty()));
        toggle.disableProperty().bind(list.getSelectionModel().selectedItemProperty().isNull());
        theme.setOnAction(event -> filter.run());
        level.setOnAction(event -> filter.run());
        missed.setOnAction(event -> filter.run());
        hidden.setOnAction(event -> filter.run());
        filter.run();
        start.setOnAction(event -> {
            try {
                var current = list.getSelectionModel().getSelectedItem();
                var subset = list.getItems().stream().map(Exercise::card).toList();
                var practice = session.subset(subset, current.card());
                TrainerPane.open(list.getScene().getWindow(), practice, settings, name);
                filter.run();
            } catch (IOException failure) {
                new Alert(Alert.AlertType.ERROR, failure.getMessage()).showAndWait();
            }
        });
        toggle.setOnAction(event -> {
            try {
                session.exclude(list.getSelectionModel().getSelectedItem().card(), !hidden.isSelected());
                filter.run();
            } catch (IOException failure) {
                new Alert(Alert.AlertType.ERROR, failure.getMessage()).showAndWait();
            }
        });
        dialog.getDialogPane().setContent(new VBox(9, theme, level, missed, hidden, list, start, toggle));
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        ((Button) dialog.getDialogPane().lookupButton(ButtonType.CLOSE)).setText("Schließen");
        dialog.showAndWait();
    }
}
