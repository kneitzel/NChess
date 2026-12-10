package de.neitzel.nchess;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Optional;

import de.neitzel.chess.Position;
import de.neitzel.chess.Side;
import de.neitzel.chess.game.GameClock;
import de.neitzel.chess.notation.Fen;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.stage.Window;

/** Collects and validates the local opponent, side, level and starting position. */
final class NewGameDialog extends Dialog<GameSetup> {

    /**
     * Opens a configuration dialog with the current game's mode as defaults.
     *
     * @param owner main window
     * @param defaults current opponent side
     * @param settings persisted strength and clock defaults
     */
    NewGameDialog(Window owner, GameSetup defaults, AppSettings settings) {
        initOwner(owner);
        setTitle("Neue Partie");
        setHeaderText("Gegner und Startstellung wählen");
        var computer = new CheckBox("Gegen Computer spielen");
        computer.setSelected(defaults.humanSide().isPresent());
        var side = new ChoiceBox<>(FXCollections.observableArrayList("Weiß", "Schwarz"));
        side.getSelectionModel().select(defaults.humanSide().orElse(Side.WHITE) == Side.WHITE ? 0 : 1);
        side.disableProperty().bind(computer.selectedProperty().not());
        var level = new ChoiceBox<>(FXCollections.observableArrayList(GameSetup.Level.values()));
        level.setValue(settings.level());
        level.disableProperty().bind(computer.selectedProperty().not());
        var controls = new LinkedHashMap<String, GameClock.Settings>();
        controls.put("Standard aus Einstellungen", settings.clock());
        for (ClockPreset preset : ClockPreset.values()) {
            controls.put(preset.toString(), preset.settings);
        }
        var clock = new ChoiceBox<>(FXCollections.observableArrayList(controls.keySet()));
        clock.getSelectionModel().selectFirst();
        var fen = new TextField();
        fen.setPromptText(Fen.format(Position.initial()));
        fen.setAccessibleHelp("Leeres Feld startet die Grundstellung");
        fen.setPrefColumnCount(31);
        var validation = new Label();
        validation.setWrapText(true);
        var grid = new GridPane();
        grid.setPadding(new Insets(10));
        grid.setHgap(12);
        grid.setVgap(10);
        grid.add(computer, 0, 0, 2, 1);
        row(grid, 1, "Spielfarbe", side);
        row(grid, 2, "Spielstärke", level);
        row(grid, 3, "Bedenkzeit", clock);
        row(grid, 4, "Start-FEN", fen);
        grid.add(validation, 0, 5, 2, 1);
        getDialogPane().setContent(grid);
        var start = new ButtonType("Partie starten", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(start, ButtonType.CANCEL);
        getDialogPane().lookupButton(start).addEventFilter(ActionEvent.ACTION, event -> {
            try {
                position(fen);
            } catch (IllegalArgumentException invalid) {
                validation.setText("Ungültige Startstellung. " + invalid.getMessage());
                fen.requestFocus();
                event.consume();
            }
        });
        setResultConverter(action -> {
            if (action != start) {
                return null;
            }
            Optional<Side> human = computer.isSelected()
                    ? Optional.of(side.getSelectionModel().getSelectedIndex() == 0 ? Side.WHITE : Side.BLACK)
                    : Optional.empty();
            return new GameSetup(position(fen), human, level.getValue(), controls.get(clock.getValue()));
        });
    }

    /**
     * Places a form control next to an accessible label.
     *
     * @param grid form layout
     * @param row row index
     * @param text label text
     * @param control matching input
     */
    private static void row(GridPane grid, int row, String text, javafx.scene.control.Control control) {
        var label = new Label(text);
        label.setLabelFor(control);
        grid.addRow(row, label, control);
    }

    /**
     * Reads the requested FEN or uses the normal starting position.
     *
     * @param fen optional FEN text
     * @return validated starting position
     */
    private static Position position(TextField fen) {
        return fen.getText().isBlank() ? Position.initial() : Fen.parse(fen.getText().strip());
    }

    /** Offered local time controls. */
    private enum ClockPreset {
        /** No flag or move increment. */
        UNTIMED("Ohne Uhr", 0, 0),
        /** Five minutes per side without increment. */
        FIXED("5 Minuten", 5, 0),
        /** Three minutes per side plus two seconds per legal move. */
        FISCHER("3 Minuten + 2 Sekunden", 3, 2);

        /** Label shown in the configuration dialog. */
        private final String label;
        /** Core settings passed into the game session. */
        private final GameClock.Settings settings;

        /**
         * Creates a time preset.
         *
         * @param label visible time-control name
         * @param minutes initial time per player
         * @param incrementSeconds increment after a legal move
         */
        ClockPreset(String label, int minutes, int incrementSeconds) {
            this.label = label;
            settings = new GameClock.Settings(Duration.ofMinutes(minutes), Duration.ofSeconds(incrementSeconds));
        }

        /**
         * Returns the display name for this preset.
         *
         * @return localized time control label
         */
        @Override
        public String toString() {
            return label;
        }
    }
}
