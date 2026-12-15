package de.neitzel.nchess;

import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import de.neitzel.chess.game.GameClock;
import de.neitzel.chessfx.BoardOrientation;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Window;

/** Allows replacing local resources, engine settings, and play defaults. */
final class SettingsDialog extends Dialog<AppSettings> {

    /** Default level for new games. */
    private final ChoiceBox<GameSetup.Level> level = new ChoiceBox<>(FXCollections.observableArrayList(GameSetup.Level.values()));
    /** Preferred board orientation. */
    private final ChoiceBox<String> orientation = new ChoiceBox<>(FXCollections.observableArrayList("Weiß", "Schwarz"));
    /** Board color preset. */
    private final ChoiceBox<AppSettings.Theme> theme = new ChoiceBox<>(FXCollections.observableArrayList(AppSettings.Theme.values()));
    /** Display language of piece initials. */
    private final ChoiceBox<PieceNotation> notation = new ChoiceBox<>(FXCollections.observableArrayList(PieceNotation.values()));
    /** Stationary piece artwork while dragging. */
    private final CheckBox still = new CheckBox("Bewegung beim Ziehen reduzieren");
    /** Default time in whole seconds. */
    private final TextField initial = new TextField();
    /** Default increment in whole seconds. */
    private final TextField increment = new TextField();
    /** User-installed opening database. */
    private final TextField book = new TextField();
    /** Optional SHA-256 pin for the selected content. */
    private final TextField checksum = new TextField();
    /** User-installed Fathom executable. */
    private final TextField fathom = new TextField();
    /** User-installed Syzygy data directory. */
    private final TextField tables = new TextField();
    /** Optional external UCI executable. */
    private final TextField engine = new TextField();
    /** External preferences written one option per line. */
    private final TextArea options = new TextArea();
    /** Validation and unavailable path feedback. */
    private final Label diagnostic = new Label();

    /**
     * Opens the settings editor with the saved defaults and resource paths.
     *
     * @param owner main window
     * @param settings current settings
     */
    SettingsDialog(Window owner, AppSettings settings) {
        initOwner(owner);
        setTitle("Einstellungen");
        var grid = new GridPane();
        grid.setPadding(new Insets(10));
        grid.setHgap(9);
        grid.setVgap(7);
        level.setValue(settings.level());
        orientation.getSelectionModel().select(settings.orientation() == BoardOrientation.WHITE ? 0 : 1);
        theme.setValue(settings.theme());
        notation.setValue(settings.notation());
        still.setSelected(settings.reducedMotion());
        options.setPrefColumnCount(22);
        initial.setText(Long.toString(settings.clock().initial().toSeconds()));
        increment.setText(Long.toString(settings.clock().increment().toSeconds()));
        options.setPrefRowCount(3);
        options.setPromptText("Hash=32\nThreads=1");
        options.setText(settings.options().entrySet().stream().map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(Collectors.joining("\n")));
        row(grid, 0, "Spielstärke", level);
        row(grid, 1, "Startzeit (Sekunden, 0 ohne Uhr)", initial);
        row(grid, 2, "Fischer-Inkrement (Sekunden)", increment);
        row(grid, 3, "Brettunterseite", orientation);
        row(grid, 4, "Brettfarben", theme);
        row(grid, 5, "Figurenkürzel", notation);
        grid.add(still, 1, 6, 2, 1);
        resource(grid, 7, "Eröffnungsbuch oder PGN", book, settings.book().map(LocalBook::path), false);
        book.setPromptText("Leer für Lehrbeispiele");
        checksum.setText(settings.book().map(LocalBook::checksum).orElse(""));
        checksum.setPromptText("Leer für neue Version");
        book.textProperty().addListener(observable -> checksum.clear());
        row(grid, 8, "SHA-256 (optional)", checksum);
        var hint = new Label("Lokale Dateien für Lehre und Computer. Für einen Austausch am selben Pfad "
                + "die neue Prüfsumme eintragen oder das Feld leeren.");
        hint.setWrapText(true);
        hint.setMaxWidth(600);
        grid.add(hint, 0, 9, 3, 1);
        resource(grid, 10, "Syzygy-Abfrageprogramm", fathom, settings.fathom(), false);
        resource(grid, 11, "Syzygy-Datenordner", tables, settings.tables(), true);
        resource(grid, 12, "Externe UCI-Engine", engine, settings.external(), false);
        var internal = new Button("Integrierte Engine nutzen");
        internal.setOnAction(event -> {
            engine.clear();
            diagnostic.setText("");
        });
        grid.add(internal, 1, 13);
        row(grid, 14, "UCI-Optionen (Name=Wert)", options);
        if (settings.missingEngine()) {
            diagnostic.setText("Die externe Engine fehlt. Neue Datei wählen oder integrierte Engine nutzen.");
        }
        diagnostic.setWrapText(true);
        diagnostic.setMaxWidth(640);
        var scroll = new ScrollPane(grid);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(Math.clamp(owner.getHeight() - 150, 300, 540));
        scroll.setPrefViewportWidth(680);
        getDialogPane().setContent(new javafx.scene.layout.VBox(6, scroll, diagnostic));
        setResizable(true);
        var apply = new ButtonType("Speichern", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().setAll(apply, ButtonType.CANCEL);
        var save = getDialogPane().lookupButton(apply);
        save.addEventFilter(ActionEvent.ACTION, event -> {
            event.consume();
            try {
                var proposed = read();
                if (proposed.book().isEmpty()) {
                    setResult(proposed);
                    close();
                    return;
                }
                var task = new Task<AppSettings>() {
                    /** {@inheritDoc} */
                    @Override
                    protected AppSettings call() throws java.io.IOException {
                        return proposed.prepareBook(settings.book());
                    }
                };
                grid.setDisable(true);
                save.setDisable(true);
                diagnostic.setText("Eröffnungsdaten und Prüfsumme werden geprüft …");
                task.setOnSucceeded(done -> {
                    if (isShowing()) {
                        setResult(task.getValue());
                        close();
                    }
                });
                task.setOnFailed(done -> {
                    grid.setDisable(false);
                    save.setDisable(false);
                    diagnostic.setText(task.getException() instanceof java.io.IOException error
                            && error.getMessage() != null && error.getMessage().startsWith("SHA-256")
                            ? error.getMessage() : "Buch oder PGN konnte nicht geladen werden. Bisherige Auswahl bleibt erhalten.");
                });
                setOnHidden(hidden -> task.cancel());
                Thread.ofVirtual().name("nchess-book-import").start(task);
            } catch (IllegalArgumentException | ArithmeticException invalid) {
                diagnostic.setText(invalid.getMessage());
            }
        });
        setResultConverter(action -> null);
    }

    /**
     * Configures a path field with a native file or directory chooser.
     *
     * @param grid form layout
     * @param index form row
     * @param label visible resource label
     * @param field file path field
     * @param value initial value
     * @param directory whether choosing a directory
     */
    private void resource(GridPane grid, int index, String label, TextField field, Optional<Path> value, boolean directory) {
        field.setText(value.map(Path::toString).orElse(""));
        var browse = new Button("Auswählen");
        browse.setAccessibleText(label + " auswählen");
        browse.setOnAction(event -> {
            var window = getDialogPane().getScene().getWindow();
            java.io.File file = directory ? new DirectoryChooser().showDialog(window)
                    : new FileChooser().showOpenDialog(window);
            if (file != null) {
                field.setText(file.getAbsolutePath());
            }
        });
        row(grid, index, label, field);
        grid.add(new HBox(browse), 2, index);
    }

    /**
     * Places a field with its accessible label.
     *
     * @param grid form layout
     * @param index form row
     * @param name displayed field name
     * @param field corresponding input
     */
    private static void row(GridPane grid, int index, String name, javafx.scene.Node field) {
        var label = new Label(name);
        label.setLabelFor(field);
        grid.addRow(index, label, field);
    }

    /**
     * Parses the current form into a complete settings snapshot.
     *
     * @return validated local preferences
     */
    private AppSettings read() {
        var clock = new GameClock.Settings(Duration.ofSeconds(Long.parseLong(initial.getText().strip())),
                Duration.ofSeconds(Long.parseLong(increment.getText().strip())));
        var result = new AppSettings(level.getValue(), clock,
                orientation.getSelectionModel().getSelectedIndex() == 0 ? BoardOrientation.WHITE : BoardOrientation.BLACK,
                theme.getValue(), notation.getValue(), still.isSelected(),
                AppSettings.path(book.getText()).map(path -> new LocalBook(path, checksum.getText())),
                AppSettings.path(fathom.getText()),
                AppSettings.path(tables.getText()), AppSettings.path(engine.getText()), readOptions());
        if (result.missingEngine()) {
            throw new IllegalArgumentException("Diese Engine ist nicht ausführbar. Bitte eine andere Datei auswählen oder die integrierte Engine nutzen.");
        }
        return result;
    }

    /**
     * Reads the user-supplied UCI option list.
     *
     * @return option names and values without line breaks
     */
    private Map<String, String> readOptions() {
        var fields = new LinkedHashMap<String, String>();
        for (String line : options.getText().lines().toList()) {
            if (line.isBlank()) {
                continue;
            }
            int split = line.indexOf('=');
            if (split < 1 || line.substring(0, split).isBlank()) {
                throw new IllegalArgumentException("UCI-Optionen bitte als Name=Wert eingeben.");
            }
            fields.put(line.substring(0, split).strip(), line.substring(split + 1).strip());
        }
        return fields;
    }
}
