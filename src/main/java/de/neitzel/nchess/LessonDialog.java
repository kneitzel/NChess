package de.neitzel.nchess;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import de.neitzel.chess.notation.San;
import de.neitzel.chess.study.VariationTree;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.Window;

/** File-only lesson authoring and review. User notes and game headers are never prefilled. */
final class LessonDialog {
    /** Utility class. */
    private LessonDialog() {}

    /**
     * Authors tasks at selected plies on the path from the root to the current cursor.
     * @param owner main window
     * @param path selected branch
     * @param progress private training state
     * @param settings local board preferences
     */
    static void open(Window owner, List<VariationTree.Node> path, Path progress, AppSettings settings) {
        var dialog = new Dialog<ButtonType>();
        dialog.initOwner(owner);
        dialog.setTitle("Lokales Lernpaket");
        var publisher = field("Herausgeber-ID");
        var course = field("Kurs-ID");
        var revision = field("Fassung");
        revision.setText("1");
        var author = field("Urheber");
        var source = field("Nachprüfbare Fundstelle");
        var changes = field("Bearbeitung oder Original");
        var point = new ComboBox<String>();
        point.getItems().add("Start");
        for (int i = 1; i < path.size(); i++) {
            point.getItems().add("Nach " + i + " · " + San.format(path.get(i - 1).position(), path.get(i).move().orElseThrow()));
        }
        var id = field("Ziel-ID");
        var version = field("Lernfassung");
        version.setText("1");
        var answers = field("Lösungen in SAN, mit Leerzeichen trennen");
        point.setOnAction(event -> {
            int i = point.getSelectionModel().getSelectedIndex();
            if (i >= 0) {
                answers.setText(i + 1 == path.size() ? ""
                        : San.format(path.get(i).position(), path.get(i + 1).move().orElseThrow()));
            }
        });
        point.getSelectionModel().select(Math.max(0, path.size() - 2));
        var goal = field("Aufgabe");
        var hint = field("Hinweis");
        var note = field("Erklärung");
        var list = new ListView<LessonPackage.Question>();
        list.setPrefHeight(95);
        var add = new Button("Aufgabe hinzufügen");
        var remove = new Button("Entfernen");
        var export = new Button("Eigene Fassung prüfen …");
        var load = new Button("Ordner überprüfen …");
        var status = new Label("Wähle einen Halbzug der aktuellen Variante. Übernimm nur eigene oder nachweislich erlaubte Inhalte.");
        status.setWrapText(true);
        var pane = new VBox(8, new Label("Paket · CC BY 4.0 · nur eine gemeinsame Quelle"),
                new HBox(6, publisher, course, revision), new HBox(6, author, source, changes),
                new Label("Frage vor dem Lösungszug · internationale Notation, z. B. Nf3"),
                new HBox(6, point, id, version), answers, goal, hint, note, new HBox(6, add, remove),
                list, new HBox(6, export, load), status);
        pane.setPrefWidth(640);
        add.setOnAction(event -> {
            int i = point.getSelectionModel().getSelectedIndex();
            try {
                var moves = path.subList(1, i + 1).stream().map(n -> n.move().orElseThrow()).toList();
                var solutions = java.util.Arrays.stream(answers.getText().strip().split(" +"))
                        .map(token -> San.parse(path.get(i).position(), token)).toList();
                var task = new LessonPackage.Question(id.getText(), Integer.parseInt(version.getText()), moves,
                        goal.getText(), hint.getText(), solutions, note.getText());
                if (list.getItems().stream().anyMatch(q -> q.id().equals(task.id()))) {
                    status.setText("Die Ziel-ID ist bereits vergeben.");
                    return;
                }
                list.getItems().add(task);
                status.setText("Aufgabe hinzugefügt. Ändere die Ziel-ID für die nächste Frage.");
            } catch (RuntimeException invalid) {
                status.setText("Bitte ID, Version, legale SAN-Lösungen und alle drei Texte prüfen.");
            }
        });
        remove.setOnAction(event -> list.getItems().remove(list.getSelectionModel().getSelectedItem()));
        export.setOnAction(event -> {
            try {
                var lesson = new LessonPackage(publisher.getText(), course.getText(), Integer.parseInt(revision.getText()),
                        author.getText(), source.getText(), changes.getText(), path.getFirst().position(), list.getItems());
                inspect(pane.getScene().getWindow(), lesson, true, progress, settings);
            } catch (RuntimeException invalid) {
                status.setText("Prüfe alle Herkunftsfelder, eindeutige Aufgaben, Fassung und Kennungen (A–Z, a–z, 0–9, -, _).");
            }
        });
        load.setOnAction(event -> {
            var selected = new DirectoryChooser().showDialog(pane.getScene().getWindow());
            if (selected != null) {
                try {
                    inspect(pane.getScene().getWindow(), LessonPackage.read(selected.toPath()), false, progress, settings);
                } catch (IOException failure) {
                    status.setText("Lesen fehlgeschlagen. " + failure.getMessage());
                }
            }
        });
        dialog.getDialogPane().setContent(pane);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.setResizable(true);
        dialog.showAndWait();
    }

    /**
     * Presents canonical text before any write, with separate authorization for imported files.
     * @param owner editor
     * @param lesson validated questions
     * @param created newly authored in this session
     * @param progress private profile file
     * @param settings board options
     */
    private static void inspect(Window owner, LessonPackage lesson, boolean created, Path progress, AppSettings settings) {
        var dialog = new Dialog<ButtonType>();
        dialog.initOwner(owner);
        dialog.setTitle("Quelle und Ausgaben prüfen");
        var content = new TextArea(lesson.pgn() + "\n" + lesson.metadata());
        content.setEditable(false);
        content.setWrapText(true);
        content.setPrefSize(650, 310);
        var privateUse = new CheckBox("Ich darf diese Fassung lokal üben.");
        var proof = field("Unabhängig belegte SHA-256 der Begleitdatei");
        var grant = new CheckBox(created ? "Ich bin Urheber und gebe alle Bestandteile unter CC BY 4.0 frei."
                : "Ich habe Quelle, Urheber und Erlaubnis für Kopie, Druck und Weitergabe unabhängig geprüft.");
        var status = new Label("Keine Kaufkurse, fremden Notizen oder privaten Daten weitergeben.");
        status.setWrapText(true);
        var save = new Button(created ? "Als Paket speichern …" : "Erneut ausgeben …");
        var practice = new Button("Lokal üben");
        practice.disableProperty().bind(privateUse.selectedProperty().not());
        save.disableProperty().bind(grant.selectedProperty().not().or(privateUse.selectedProperty().not()));
        var pane = new VBox(9, content, privateUse, grant);
        if (!created) {
            pane.getChildren().add(proof);
        }
        pane.getChildren().addAll(new HBox(8, practice, save), status);
        practice.setOnAction(e -> {
            try {
                var cards = lesson.cards();
                var session = new TrainingSession(cards, progress);
                TrainerPane.open(pane.getScene().getWindow(), session, settings, lesson.course());
            } catch (IOException failure) {
                status.setText("Lernstand nicht verfügbar.");
            }
        });
        save.setOnAction(e -> {
            var checked = created ? lesson.fingerprint() : proof.getText().strip();
            if (!checked.equals(lesson.fingerprint())) {
                status.setText("Kein passender unabhängiger Nachweis für diese Fassung.");
                return;
            }
            var directory = new DirectoryChooser().showDialog(pane.getScene().getWindow());
            if (directory != null) {
                try {
                    var written = lesson.write(directory.toPath(), checked, grant.isSelected() && privateUse.isSelected());
                    content.setText("SHA-256 · " + checked + "\n" + lesson.pgn() + "\n" + lesson.metadata());
                    status.setText("Gespeichert in " + written + ". Prüfsumme getrennt mitteilen.");
                } catch (IOException failure) {
                    status.setText(failure.getMessage());
                }
            }
        });
        dialog.getDialogPane().setContent(pane);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.setResizable(true);
        dialog.showAndWait();
    }

    /**
     * Gives authoring controls an accessible name even when filled in.
     * @param name displayed prompt
     * @return plain text input
     */
    private static TextField field(String name) {
        var field = new TextField();
        field.setAccessibleText(name);
        field.setPromptText(name);
        return field;
    }
}
