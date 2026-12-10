package de.neitzel.nchess;

import de.neitzel.chess.study.Pgn;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/** Presents successful imports and separate diagnostics for malformed PGN records. */
final class PgnImportDialog extends Dialog<Pgn.ImportedGame> {

    /**
     * Displays the successfully read games and any failures.
     *
     * @param owner main window
     * @param report tolerant PGN parse report
     */
    PgnImportDialog(Window owner, Pgn.ImportReport report) {
        initOwner(owner);
        setTitle("PGN importieren");
        var list = new ListView<Pgn.ImportedGame>();
        list.getItems().setAll(report.games());
        list.setPlaceholder(new Label("Keine gültige Partie"));
        list.setPrefHeight(200);
        list.setCellFactory(view -> new GameCell());
        list.getSelectionModel().selectFirst();
        var pane = new VBox(8, list);
        if (!report.problems().isEmpty()) {
            var problems = new TextArea(String.join("\n", report.problems().stream().map(Pgn.ImportProblem::diagnostic).toList()));
            problems.setEditable(false);
            problems.setWrapText(true);
            problems.setPrefRowCount(5);
            pane.getChildren().addAll(new Label(report.problems().size() + " fehlerhafte Partien"), problems);
        }
        pane.setPadding(new Insets(10));
        getDialogPane().setContent(pane);
        var open = new ButtonType("Öffnen", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().setAll(open, ButtonType.CANCEL);
        getDialogPane().lookupButton(open).disableProperty().bind(list.getSelectionModel().selectedItemProperty().isNull());
        setResultConverter(action -> action == open ? list.getSelectionModel().getSelectedItem() : null);
    }

    /** Displays source order and player names for PGN game selection. */
    private static final class GameCell extends ListCell<Pgn.ImportedGame> {

        /** Creates one virtualized selection row. */
        GameCell() {
        }

        /**
         * Presents one imported game.
         *
         * @param game successfully parsed PGN game
         * @param empty whether this row has no game
         */
        @Override
        protected void updateItem(Pgn.ImportedGame game, boolean empty) {
            super.updateItem(game, empty);
            if (empty || game == null) {
                setText(null);
            } else {
                var tags = game.tree().tags();
                setText(game.number() + ".  " + tags.getOrDefault("White", "?") + " – "
                        + tags.getOrDefault("Black", "?") + "  " + tags.getOrDefault("Result", "*"));
            }
        }
    }
}
