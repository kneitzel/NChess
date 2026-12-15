package de.neitzel.nchess;

import java.io.IOException;
import java.nio.file.Path;

import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.Window;

/** Local calendar and explicit private profile maintenance. */
final class ProfileDialog {
    /** Utility class. */
    private ProfileDialog() {}

    /**
     * Opens a fresh view and refreshes it after each exercise.
     * @param owner main window
     * @param settings board options
     * @param folder private app data
     */
    static void open(Window owner, AppSettings settings, Path folder) {
        var profile = new PracticeFiles(folder);
        var dialog = new Dialog<ButtonType>();
        dialog.initOwner(owner);
        dialog.setTitle("Wiederholen und Profil");
        var list = new ListView<PracticeFiles.Row>();
        list.setPrefSize(700, 300);
        list.setPlaceholder(new Label("Für heute ist alles erledigt."));
        var due = new CheckBox("Nur fällige und neue Aufgaben");
        due.setSelected(true);
        var practice = new Button("Wiederholen");
        var pause = new Button("Pausieren");
        var backup = new Button("Privat sichern …");
        var delete = new Button("Profil löschen …");
        var status = new Label();
        status.setWrapText(true);
        Runnable selection = () -> {
            var row = list.getSelectionModel().getSelectedItem();
            practice.setDisable(row == null || !row.session().due().contains(row.card()));
            pause.setDisable(row == null);
            pause.setText(row != null && row.session().excluded(row.card()) ? "Wieder aufnehmen" : "Pausieren");
        };
        Runnable refresh = () -> {
            list.getItems().clear();
            try {
                var rows = profile.rows();
                var ready = rows.stream().filter(r -> r.session().due().contains(r.card())).toList();
                list.getItems().setAll(due.isSelected() ? ready : rows);
                list.getSelectionModel().selectFirst();
                status.setText(ready.size() + " von " + rows.size() + " fällig oder neu. Nach Hilfe oder Fehlversuch morgen,"
                        + " nach freier Lösung in 3, 7 oder 21 Tagen.");
            } catch (IOException failure) {
                status.setText(failure.getMessage());
            }
            selection.run();
        };
        list.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> selection.run());
        due.setOnAction(e -> refresh.run());
        pause.setOnAction(e -> {
            var row = list.getSelectionModel().getSelectedItem();
            try {
                row.session().exclude(row.card(), !row.session().excluded(row.card()));
                refresh.run();
            } catch (IOException failure) {
                status.setText(failure.getMessage());
            }
        });
        practice.setOnAction(e -> {
            var row = list.getSelectionModel().getSelectedItem();
            try {
                TrainerPane.open(list.getScene().getWindow(), row.session().repeat(row.card()), settings, row.title());
                refresh.run();
            } catch (IOException failure) {
                status.setText(failure.getMessage());
            }
        });
        backup.setOnAction(e -> {
            var chooser = new DirectoryChooser();
            chooser.setTitle("Privates Verzeichnis für Lernstand und eigene Stellungen");
            var directory = chooser.showDialog(list.getScene().getWindow());
            if (directory != null) {
                try {
                    status.setText("Privat gesichert in " + profile.backup(directory.toPath()));
                } catch (IOException failure) {
                    status.setText("Sicherung fehlgeschlagen. " + failure.getMessage());
                }
            }
        });
        delete.setOnAction(e -> {
            var confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Alle Lernstände, eigenen Übungen und Markierungen endgültig löschen? Partien und Sicherungen bleiben erhalten.",
                    ButtonType.CANCEL, ButtonType.YES);
            confirm.initOwner(list.getScene().getWindow());
            if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.YES) {
                try {
                    profile.delete();
                    refresh.run();
                } catch (IOException failure) {
                    refresh.run();
                    status.setText("Profil nicht vollständig gelöscht. " + failure.getMessage());
                }
            }
        });
        refresh.run();
        dialog.getDialogPane().setContent(new VBox(9, due, list, status, new HBox(8, practice, pause, backup, delete),
                new Label("Sicherungen enthalten private Stellungen und Notizen. Nur persönlich verwenden.")));
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.setResizable(true);
        dialog.showAndWait();
    }
}
