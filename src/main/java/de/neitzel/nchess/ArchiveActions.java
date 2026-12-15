package de.neitzel.nchess;

import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Supplier;

import de.neitzel.chess.study.GameArchive;
import de.neitzel.chess.study.GameDocument;
import de.neitzel.chess.study.GameDocuments;
import de.neitzel.chess.study.Pgn;
import de.neitzel.chess.study.VariationTree;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.GridPane;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.util.Duration;

/** Coordinates native study files, the archive directory and debounced recovery writes. */
final class ArchiveActions implements AutoCloseable {

    /** Editable standard tags and their German labels. */
    private static final Map<String, String> LABELS = Map.of("White", "Weiß", "Black", "Schwarz", "Date", "Datum",
            "Result", "Ergebnis", "ECO", "ECO", "Opening", "Eröffnung");
    /** Deterministic field order for the metadata editor. */
    private static final List<String> TAG_ORDER = List.of("White", "Black", "Date", "Result", "ECO", "Opening");
    /** Current study owner. */
    private final StudyViewModel study;
    /** Archive collection indexed by identity. */
    private final GameArchive archive;
    /** File containing the most recently edited recovery copy. */
    private final Path recoveryFile;
    /** Current desktop owner for file and archive dialogs. */
    private final Supplier<Window> owner;
    /** Presents failure or completion feedback in the study pane. */
    private final Consumer<String> message;
    /** Orders file writes and keeps native IO off the JavaFX thread. */
    private final ExecutorService worker = Executors.newSingleThreadExecutor(
            Thread.ofVirtual().name("nchess-archive").factory());
    /** Coalesces rapid study edits into one recovery write. */
    private final PauseTransition autosave = new PauseTransition(Duration.millis(600));
    /** Last revision submitted as recovery, or a revision not yet seen. */
    private long recoveredRevision = -1;
    /** Whether this desktop session should write automatic recovery data. */
    private final boolean recoveryEnabled;

    /**
     * Creates local archive operations for a study.
     *
     * @param study editor and cursor
     * @param data application data location
     * @param owner supplier of the current desktop window
     * @param message consumer of archive status
     * @param recoveryEnabled whether background recovery is enabled
     */
    ArchiveActions(StudyViewModel study, Path data, Supplier<Window> owner, Consumer<String> message,
                   boolean recoveryEnabled) {
        this.study = study;
        this.owner = owner;
        this.message = message;
        this.recoveryEnabled = recoveryEnabled;
        archive = new GameArchive(data.resolve("archive"));
        recoveryFile = data.resolve("recovery" + GameDocuments.EXTENSION);
        autosave.setOnFinished(event -> saveRecovery());
        study.selectionProperty().addListener((observable, previous, current) -> {
            if (recoveryEnabled && current.revision() != previous.revision()) {
                autosave.stop();
                if (study.edited()) {
                    autosave.playFromStart();
                }
            }
        });
    }

    /**
     * Builds file, archive, metadata and recovery commands.
     *
     * @return menu items to add to the analysis view
     */
    MenuItem[] menuItems() {
        return new MenuItem[] {item("Dokument öffnen", () -> chooseFile(false)),
            item("Dokument speichern unter …", () -> chooseFile(true)),
            item("Partiedaten bearbeiten", this::editMetadata),
            item("Im Partiearchiv speichern", this::saveArchive),
            item("Eigene Lichess-Partien …", () -> LichessDialog.open(owner.get(), recoveryFile.toAbsolutePath().getParent())),
            item("Partiearchiv durchsuchen", this::browse),
            item("Stellung und Struktur suchen …", () -> SearchDialog.open(owner.get(),
                    recoveryFile.toAbsolutePath().getParent(), study.selectionProperty().get().node().position())
                    .ifPresent(document -> {
                        saveRecovery();
                        study.open(document);
                    })),
            item("Autosicherung öffnen", () -> openAsync(() -> GameDocuments.read(recoveryFile)))};
    }

    /**
     * Imports PGN from the selected file or the text clipboard.
     *
     * @param clipboard whether to use clipboard text
     * @param open receives the chosen legal study
     */
    void importPgn(boolean clipboard, Consumer<VariationTree> open) {
        Operation<Pgn.ImportReport> load;
        if (clipboard) {
            String text = Clipboard.getSystemClipboard().getString();
            if (text == null || text.isBlank()) {
                message.accept("Zwischenablage enthält keinen PGN-Text");
                return;
            }
            load = () -> Pgn.importGames(new StringReader(text));
        } else {
            var chooser = new FileChooser();
            chooser.setTitle("PGN öffnen");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Portable Game Notation", "*.pgn", "*.PGN"));
            var file = chooser.showOpenDialog(owner.get());
            if (file == null) {
                return;
            }
            load = () -> {
                try (var reader = Files.newBufferedReader(file.toPath())) {
                    return Pgn.importGames(reader);
                }
            };
        }
        long revision = study.selectionProperty().get().revision();
        run(load, report -> {
            if (study.selectionProperty().get().revision() != revision) {
                message.accept("Die Analyse wurde während des Imports bearbeitet.");
                return;
            }
            new PgnImportDialog(owner.get(), report).showAndWait().ifPresent(selected -> {
                saveRecovery();
                open.accept(selected.tree());
            });
        });
    }

    /**
     * Exports an independent study or live line as standard PGN.
     *
     * @param document source game tree
     * @param clipboard whether to copy the text instead of writing a file
     */
    void exportPgn(VariationTree document, boolean clipboard) {
        if (clipboard) {
            run(() -> Pgn.format(document), text -> {
                var content = new ClipboardContent();
                content.putString(text);
                Clipboard.getSystemClipboard().setContent(content);
                message.accept("PGN kopiert");
            });
            return;
        }
        var chooser = new FileChooser();
        chooser.setTitle("PGN speichern");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Portable Game Notation", "*.pgn"));
        chooser.setInitialFileName("Partie.pgn");
        var selected = chooser.showSaveDialog(owner.get());
        if (selected != null) {
            run(() -> {
                writePgn(selected.toPath(), document);
                return selected.getName();
            }, file -> message.accept("PGN gespeichert: " + file));
        }
    }

    /**
     * Writes an independent validated PGN snapshot to an explicitly chosen path.
     *
     * @param output chosen file
     * @param document independent variation tree
     * @throws IOException if the export cannot be written
     */
    static void writePgn(Path output, VariationTree document) throws IOException {
        Files.writeString(output, Pgn.format(document));
    }

    /**
     * Opens a native document or saves a snapshot under a new path.
     *
     * @param save whether to open the save dialog
     */
    private void chooseFile(boolean save) {
        var chooser = new FileChooser();
        chooser.setTitle(save ? "Analysedokument speichern" : "Analysedokument öffnen");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("NChess-Dokument", "*" + GameDocuments.EXTENSION));
        if (save) {
            chooser.setInitialFileName("Partie" + GameDocuments.EXTENSION);
        }
        var file = save ? chooser.showSaveDialog(owner.get()) : chooser.showOpenDialog(owner.get());
        if (file != null && save) {
            GameDocument snapshot = study.document();
            run(() -> {
                GameDocuments.write(file.toPath(), snapshot);
                return file.getName();
            }, name -> message.accept("Gespeichert: " + name));
        } else if (file != null) {
            openAsync(() -> GameDocuments.read(file.toPath()));
        }
    }

    /** Updates standard metadata while preserving additional PGN tags. */
    private void editMetadata() {
        Map<String, String> tags = study.snapshot().tags();
        var dialog = new Dialog<Map<String, String>>();
        dialog.initOwner(owner.get());
        dialog.setTitle("Partiedaten");
        var fields = new LinkedHashMap<String, TextField>();
        var grid = new GridPane();
        grid.setPadding(new Insets(10));
        grid.setHgap(8);
        grid.setVgap(5);
        for (String tag : TAG_ORDER) {
            var field = new TextField(tags.getOrDefault(tag, ""));
            var label = new Label(LABELS.get(tag));
            label.setLabelFor(field);
            grid.addRow(fields.size(), label, field);
            fields.put(tag, field);
        }
        dialog.getDialogPane().setContent(grid);
        var save = new ButtonType("Übernehmen", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().setAll(save, ButtonType.CANCEL);
        dialog.setResultConverter(action -> {
            if (action != save) {
                return null;
            }
            var changed = new LinkedHashMap<String, String>();
            fields.forEach((key, field) -> changed.put(key, field.getText().strip()));
            return changed;
        });
        dialog.showAndWait().ifPresent(study::editTags);
    }

    /** Writes the current study to its identity-keyed archive location. */
    private void saveArchive() {
        GameDocument snapshot = study.document();
        run(() -> {
            archive.save(snapshot);
            return snapshot.id();
        }, id -> message.accept("Partie im Archiv gespeichert"));
    }

    /** Rebuilds the index in the background and asks which identified game to open. */
    private void browse() {
        run(archive::rebuild, index -> new ArchiveDialog(owner.get(), index).showAndWait()
                .ifPresent(id -> openAsync(() -> archive.open(id))));
    }

    /**
     * Loads a complete document before replacing the current study.
     *
     * @param reader file or archive read operation
     */
    private void openAsync(Operation<GameDocument> reader) {
        saveRecovery();
        long revision = study.selectionProperty().get().revision();
        run(reader, document -> {
            if (study.selectionProperty().get().revision() == revision) {
                study.open(document);
                message.accept("Partie geöffnet");
            } else {
                message.accept("Die Analyse wurde während des Öffnens bearbeitet.");
            }
        });
    }

    /** Writes a recovery snapshot only for a new locally edited revision. */
    void saveRecovery() {
        long revision = study.selectionProperty().get().revision();
        if (!recoveryEnabled || !study.edited() || revision == recoveredRevision) {
            return;
        }
        GameDocument snapshot = study.document();
        recoveredRevision = revision;
        run(() -> {
            Files.createDirectories(recoveryFile.getParent());
            GameDocuments.write(recoveryFile, snapshot);
            return revision;
        }, saved -> { });
    }

    /**
     * Runs bounded document IO on the ordered archive worker.
     *
     * @param operation background operation
     * @param completed FX-thread success handler
     * @param <T> result type of the operation
     */
    private <T> void run(Operation<T> operation, Consumer<T> completed) {
        worker.submit(() -> {
            try {
                T value = operation.run();
                Platform.runLater(() -> completed.accept(value));
            } catch (IOException | RuntimeException failure) {
                Platform.runLater(() -> message.accept("Partiedatei: " + failure.getMessage()));
            }
        });
    }

    /**
     * Makes a menu item with its action.
     *
     * @param name displayed action
     * @param action UI operation
     * @return configured menu item
     */
    private static MenuItem item(String name, Runnable action) {
        var item = new MenuItem(name);
        item.setOnAction(event -> action.run());
        return item;
    }

    /** Queues the latest recovery state before stopping the archive worker. */
    @Override
    public void close() {
        autosave.stop();
        saveRecovery();
        worker.shutdown();
        try {
            if (!worker.awaitTermination(3, TimeUnit.SECONDS)) {
                worker.shutdownNow();
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            worker.shutdownNow();
        }
    }

    /**
     * An archive operation that can fail with an IO diagnostic.
     *
     * @param <T> operation result
     */
    @FunctionalInterface
    private interface Operation<T> {

        /**
         * Performs the document operation.
         *
         * @return operation result
         * @throws IOException if the operation fails
         */
        T run() throws IOException;
    }
}
