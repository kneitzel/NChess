package de.neitzel.nchess;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import de.neitzel.chess.Position;
import de.neitzel.chess.study.GameDocument;
import de.neitzel.chess.study.PositionIndex;
import javafx.concurrent.Task;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.Window;

/** Searches one local collection at a time without combining user and reference data. */
final class SearchDialog {
    /** Utility class. */
    private SearchDialog() {}

    /**
     * Searches against the currently selected study position.
     * @param owner main window
     * @param data application directory
     * @param board selected position
     * @return independent document at the selected hit
     */
    static Optional<GameDocument> open(Window owner, Path data, Position board) {
        var dialog = new Dialog<GameDocument>();
        dialog.initOwner(owner);
        dialog.setTitle("Stellung und Struktur suchen");
        var collection = new ChoiceBox<String>();
        collection.getItems().addAll("Eigenes Archiv", "Vergleichsgruppe", "Referenzbestand");
        collection.getSelectionModel().selectFirst();
        var exact = new CheckBox("Exakte Stellung");
        exact.setSelected(true);
        var color = new CheckBox("Gleiche Zugseite");
        var material = new CheckBox("Gleiches Material");
        var pawns = new CheckBox("Gleiche Bauern");
        var date = new TextField();
        date.setPromptText("Datum, z. B. 2026.12");
        var time = new TextField();
        time.setPromptText("Bedenkzeit, z. B. 300+2");
        var motif = new ChoiceBox<String>();
        motif.getItems().addAll("Alle Motive", "Schach", "Schlagzug", "Rochade", "Umwandlung");
        motif.getSelectionModel().selectFirst();
        var mode = new ChoiceBox<String>();
        mode.getItems().addAll("Direkter Durchlauf", "Index nutzen", "Index neu aufbauen");
        mode.getSelectionModel().selectFirst();
        var allowed = new CheckBox("Ich darf diese lokalen .nchess-Dateien lesen und wie gewählt indexieren.");
        var start = new Button("Suchen …");
        var purge = new Button("Index löschen …");
        var stop = new Button("Abbrechen");
        stop.setDisable(true);
        var status = new Label("Die Filter vergleichen mit der aktuellen Analysestellung. Leere Felder lassen alle Werte zu.");
        status.setWrapText(true);
        var hits = new ListView<PositionIndex.Hit>();
        hits.setPrefHeight(220);
        hits.setCellFactory(view -> new ListCell<>() {
            @Override protected void updateItem(PositionIndex.Hit hit, boolean empty) {
                super.updateItem(hit, empty);
                setText(empty || hit == null ? "" : hit.file().getFileName() + " · Halbzug " + hit.ply());
            }
        });
        var open = new Button("Treffer öffnen");
        open.disableProperty().bind(hits.getSelectionModel().selectedItemProperty().isNull());
        var inputs = new VBox(9, new HBox(8, collection, mode, purge), new HBox(8, exact, color, material, pawns),
                new HBox(8, date, time, motif), allowed, start);
        collection.setOnAction(event -> {
            hits.getItems().clear();
            allowed.setSelected(false);
        });
        mode.setOnAction(event -> allowed.setSelected(false));
        start.disableProperty().bind(allowed.selectedProperty().not());
        purge.setOnAction(event -> {
            var confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Nur den Suchindex dieser Kategorie löschen? Alle Originale bleiben erhalten.",
                    ButtonType.CANCEL, ButtonType.YES);
            confirm.initOwner(hits.getScene().getWindow());
            if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.YES) {
                try {
                    Files.deleteIfExists(cache(data, collection));
                    hits.getItems().clear();
                    status.setText("Index entfernt.");
                } catch (IOException failure) {
                    status.setText("Index konnte nicht entfernt werden.");
                }
            }
        });
        start.setOnAction(event -> {
            Path source = data.resolve("archive");
            if (collection.getSelectionModel().getSelectedIndex() != 0) {
                var chooser = new DirectoryChooser();
                chooser.setTitle("Genau einen berechtigten Bestand wählen");
                var selected = chooser.showDialog(hits.getScene().getWindow());
                if (selected == null) {
                    return;
                }
                source = selected.toPath();
            }
            hits.getItems().clear();
            if (!Files.isDirectory(source)) {
                status.setText("Noch kein Archiv vorhanden.");
                return;
            }
            PositionIndex index;
            try {
                index = new PositionIndex(source, cache(data, collection));
            } catch (IllegalArgumentException invalid) {
                status.setText("Bitte einen eigenen Unterordner für die Partien wählen.");
                return;
            }
            var query = new PositionIndex.Query(board, exact.isSelected(), color.isSelected(), material.isSelected(),
                    pawns.isSelected(), date.getText().strip(), time.getText().strip(),
                    PositionIndex.Motif.values()[motif.getSelectionModel().getSelectedIndex()]);
            int strategy = mode.getSelectionModel().getSelectedIndex();
            var task = new Task<List<PositionIndex.Hit>>() {
                @Override protected List<PositionIndex.Hit> call() throws IOException {
                    return index.search(query, strategy != 0, strategy == 2, this::isCancelled);
                }
            };
            allowed.setSelected(false);
            inputs.setDisable(true);
            status.setText("Suche läuft …");
            stop.setDisable(false);
            stop.setOnAction(e -> {
                task.cancel();
                stop.setDisable(true);
            });
            dialog.setOnHidden(e -> task.cancel());
            task.setOnSucceeded(e -> {
                hits.getItems().setAll(task.getValue());
                hits.getSelectionModel().selectFirst();
                status.setText(hits.getItems().size() + " Treffer in den Hauptvarianten.");
            });
            task.setOnCancelled(e -> status.setText("Suche abgebrochen."));
            task.setOnFailed(e -> status.setText("Bestand unlesbar oder geändert. Bitte Originale und Zugriffsrechte prüfen."));
            Thread.startVirtualThread(() -> {
                task.run();
                javafx.application.Platform.runLater(() -> {
                    inputs.setDisable(false);
                    stop.setDisable(true);
                });
            });
        });
        open.setOnAction(event -> {
            try {
                var doc = hits.getSelectionModel().getSelectedItem().open();
                if (collection.getSelectionModel().getSelectedIndex() != 0) {
                    doc = new GameDocument(UUID.randomUUID(), doc.tree(), doc.cursor(), Optional.empty(), Map.of());
                }
                dialog.setResult(doc);
                dialog.close();
            } catch (IOException | RuntimeException changed) {
                status.setText("Treffer nicht mehr aktuell. Bitte neu suchen.");
            }
        });
        dialog.getDialogPane().setContent(new VBox(10, inputs, new HBox(8, stop, open), status, hits));
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CANCEL);
        dialog.setResultConverter(action -> null);
        dialog.setResizable(true);
        return dialog.showAndWait();
    }

    /**
     * Allocates one replaceable slot per collection type.
     * @param data application directory
     * @param collection category selector
     * @return dedicated private index
     */
    private static Path cache(Path data, ChoiceBox<String> collection) {
        return data.resolve("archive-" + collection.getSelectionModel().getSelectedIndex() + ".positions");
    }
}
