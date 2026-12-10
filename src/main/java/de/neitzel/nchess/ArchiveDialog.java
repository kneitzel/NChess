package de.neitzel.nchess;

import java.util.Map;
import java.util.UUID;

import de.neitzel.chess.study.GameArchive;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/** Searches a rebuilt archive index and selects a game by its independent identity. */
final class ArchiveDialog extends Dialog<UUID> {

    /**
     * Displays filter fields and search results.
     *
     * @param owner main window
     * @param index immutable collection index
     */
    ArchiveDialog(Window owner, GameArchive.Index index) {
        initOwner(owner);
        setTitle("Partiearchiv");
        var player = new TextField();
        var date = new TextField();
        var result = new TextField();
        var opening = new TextField();
        var grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(5);
        row(grid, 0, "Spieler", player);
        row(grid, 1, "Datum", date);
        row(grid, 2, "Ergebnis", result);
        row(grid, 3, "Eröffnung oder ECO", opening);
        var list = new ListView<GameArchive.Entry>();
        list.setPlaceholder(new Label("Keine passenden Partien"));
        list.setPrefHeight(230);
        list.setCellFactory(view -> new EntryCell());
        Runnable search = () -> list.getItems().setAll(index.search(new GameArchive.Query(player.getText(),
                date.getText(), result.getText(), opening.getText())));
        for (TextField field : new TextField[] {player, date, result, opening}) {
            field.textProperty().addListener(observable -> search.run());
        }
        search.run();
        var pane = new VBox(10, grid, list);
        if (!index.unreadable().isEmpty()) {
            pane.getChildren().add(new Label(index.unreadable().size() + " Dateien konnten nicht indexiert werden."));
        }
        pane.setPadding(new Insets(10));
        getDialogPane().setContent(pane);
        var open = new ButtonType("Partie öffnen", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().setAll(open, ButtonType.CANCEL);
        getDialogPane().lookupButton(open).disableProperty()
                .bind(list.getSelectionModel().selectedItemProperty().isNull());
        setResultConverter(action -> action == open ? list.getSelectionModel().getSelectedItem().id() : null);
    }

    /**
     * Adds one accessible filter field.
     *
     * @param grid form layout
     * @param index visual row
     * @param name displayed field name
     * @param input matching text field
     */
    private static void row(GridPane grid, int index, String name, TextField input) {
        var label = new Label(name);
        label.setLabelFor(input);
        grid.addRow(index, label, input);
    }

    /** Displays players, date, result and opening while retaining the complete entry ID. */
    private static final class EntryCell extends ListCell<GameArchive.Entry> {

        /** Creates the result row. */
        EntryCell() {
        }

        /**
         * Presents one indexed game entry.
         *
         * @param entry indexed metadata
         * @param empty whether there is no entry in this row
         */
        @Override
        protected void updateItem(GameArchive.Entry entry, boolean empty) {
            super.updateItem(entry, empty);
            if (empty || entry == null) {
                setText(null);
            } else {
                Map<String, String> tags = entry.tags();
                setText(tags.getOrDefault("White", "?") + " – " + tags.getOrDefault("Black", "?")
                        + "  " + entry.date() + "  " + tags.getOrDefault("Result", "*") + "\n"
                        + tags.getOrDefault("ECO", "") + " " + tags.getOrDefault("Opening", "")
                        + "  " + entry.id().toString().substring(0, 8));
            }
        }
    }
}
