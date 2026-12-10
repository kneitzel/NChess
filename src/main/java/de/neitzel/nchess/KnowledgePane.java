package de.neitzel.nchess;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import de.neitzel.chess.Move;
import de.neitzel.chess.Position;
import de.neitzel.chess.Square;
import de.neitzel.chess.notation.San;
import de.neitzel.chess.opening.OpeningBook;
import de.neitzel.chess.opening.OpeningBookFiles;
import de.neitzel.chess.opening.TeachingOpenings;
import de.neitzel.chess.study.VariationTree;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.VBox;

/** Displays opening observations and independently explained endgame lessons for the cursor. */
final class KnowledgePane extends VBox {

    /** Current study owner and source of legal variations. */
    private final StudyViewModel study;
    /** Source of saved local data paths. */
    private final Supplier<AppSettings> settings;
    /** Opening name, dataset and source information. */
    private final Label openingInfo = new Label();
    /** Recorded book candidates and statistics. */
    private final ListView<BookRow> bookMoves = new ListView<>();
    /** Candidate adoption action. */
    private final Button adopt = new Button("Buchzug als Variante");
    /** Endgame lessons distinguished by evidence type. */
    private final ListView<StudyKnowledge.Lesson> lessons = new ListView<>();
    /** Lesson explanation and current playback motivation. */
    private final Label description = new Label();
    /** Starts or continues a replayable teaching line. */
    private final Button play = new Button("Lehrlinie abspielen");
    /** Transient board preview, separate from the cursor. */
    private final VariationPreview preview = new VariationPreview();
    /** Model squares marked by the currently selected lesson. */
    private final ReadOnlyObjectWrapper<Map<Square, String>> marked = new ReadOnlyObjectWrapper<>(Map.of());
    /** Worker running for the current cursor and data configuration. */
    private Thread worker;
    /** Marks a request valid for the active selection until superseded. */
    private long epoch;
    /** Whether the learning tab is visible and should load data. */
    private boolean active;
    /** Read-once book cache with configuration and fallback provenance. */
    private volatile LoadedBook cachedBook;

    /**
     * Connects the learning presentation to the cursor and local settings.
     *
     * @param study independent cursor and variation editor
     * @param settings latest resource configuration
     */
    KnowledgePane(StudyViewModel study, Supplier<AppSettings> settings) {
        this.study = study;
        this.settings = settings;
        setPadding(new Insets(10));
        setSpacing(7);
        getStyleClass().add("study-pane");
        openingInfo.setWrapText(true);
        description.setWrapText(true);
        bookMoves.setPlaceholder(new Label("Keine Buchzüge für diese Stellung"));
        bookMoves.setPrefHeight(145);
        adopt.disableProperty().bind(bookMoves.getSelectionModel().selectedItemProperty().isNull());
        adopt.setOnAction(event -> study.insertVariation(List.of(bookMoves.getSelectionModel().getSelectedItem().move())));
        lessons.setPlaceholder(new Label("Keine Endspielhilfe für diese Stellung"));
        lessons.setPrefHeight(150);
        lessons.getSelectionModel().selectedItemProperty().addListener(observable -> selectLesson());
        play.setDisable(true);
        play.setOnAction(event -> advance());
        getChildren().addAll(openingInfo, bookMoves, adopt, new Label("Endspielhilfen"), lessons, description, play);
        study.selectionProperty().addListener(observable -> refresh());
    }

    /**
     * Enables loading while the learning tab is active.
     *
     * @param active whether the pane is currently visible
     */
    void setActive(boolean active) {
        this.active = active;
        refresh();
    }

    /** Discards data cached under the previous preference selection. */
    void settingsChanged() {
        cachedBook = null;
        refresh();
    }

    /**
     * Exposes transient positions to the shared board.
     *
     * @return preview frame observable
     */
    ReadOnlyObjectProperty<VariationPreview.Frame> replayProperty() {
        return preview.frameProperty();
    }

    /**
     * Exposes the current lesson marks.
     *
     * @return label for each relevant square
     */
    ReadOnlyObjectProperty<Map<Square, String>> marksProperty() {
        return marked.getReadOnlyProperty();
    }

    /** Clears stale work and submits the current selected path if visible. */
    private void refresh() {
        long request = ++epoch;
        if (worker != null) {
            worker.interrupt();
            worker = null;
        }
        preview.clear();
        marked.set(Map.of());
        bookMoves.getItems().clear();
        lessons.getItems().clear();
        if (!active) {
            return;
        }
        openingInfo.setText("Eröffnungsindex und Stellung werden geprüft");
        var path = study.selectionProperty().get().path().stream().map(VariationTree.Node::position).toList();
        AppSettings configuration = settings.get();
        worker = Thread.ofVirtual().name("nchess-teaching").start(() -> {
            LoadedBook source = loadBook(configuration.book());
            var finding = StudyKnowledge.inspect(path, source.book(), configuration);
            if (!Thread.currentThread().isInterrupted()) {
                Platform.runLater(() -> {
                    if (epoch == request) {
                        show(finding, path.getLast(), source.notice());
                    }
                });
            }
        });
    }

    /**
     * Loads a configured opening index or the small built-in reference.
     *
     * @param path optional user-selected index
     * @return source and user-facing diagnostic
     */
    private LoadedBook loadBook(Optional<Path> path) {
        LoadedBook existing = cachedBook;
        if (existing != null && existing.path().equals(path)) {
            return existing;
        }
        String notice = "";
        Optional<OpeningBook> book = Optional.empty();
        if (path.isPresent()) {
            try {
                book = Optional.of(OpeningBookFiles.read(path.orElseThrow()));
            } catch (IOException invalid) {
                notice = "Gewähltes Eröffnungsbuch nicht verfügbar.";
            }
        }
        if (book.isEmpty()) {
            try {
                book = Optional.of(TeachingOpenings.build());
            } catch (IOException invalid) {
                notice = "Lehrbuch konnte nicht geladen werden.";
            }
        }
        var result = new LoadedBook(path, book, notice);
        cachedBook = result;
        return result;
    }

    /**
     * Presents observations and lessons from a completed request.
     *
     * @param result findings tied to the current cursor
     * @param root root of the displayed candidate moves
     * @param notice optional configuration feedback
     */
    private void show(StudyKnowledge.Findings result, Position root, String notice) {
        worker = null;
        String book = result.source().map(source -> source.version().equals(TeachingOpenings.VERSION)
                ? "Lehrbuch mit synthetischen Zählwerten · " + source.version()
                : "Buchhäufigkeit · " + source.version() + " · " + source.statisticsSource()).orElse("");
        String name = result.name().map(opening -> opening.eco() + " " + opening.title()).orElse("");
        openingInfo.setText(String.join("\n", List.of(name, book, notice).stream().filter(text -> !text.isBlank()).toList()));
        openingInfo.setAccessibleHelp(result.name().map(item -> item.source().toString()).orElse(""));
        bookMoves.getItems().setAll(result.moves().stream().map(candidate -> new BookRow(candidate.move(),
                San.format(root, candidate.move()) + " · " + candidate.samples() + " Beobachtungen"
                + "\nS/R/N " + candidate.wins() + "/" + candidate.draws() + "/" + candidate.losses())).toList());
        lessons.getItems().setAll(result.lessons());
    }

    /** Applies a lesson's named squares and returns to the original cursor position. */
    private void selectLesson() {
        preview.clear();
        StudyKnowledge.Lesson lesson = lessons.getSelectionModel().getSelectedItem();
        marked.set(lesson == null ? Map.of() : lesson.squares());
        description.setText(lesson == null ? "" : lesson.explanation());
        play.setDisable(lesson == null || lesson.moves().isEmpty());
        play.setText("Lehrlinie abspielen");
    }

    /** Advances through a line that the appropriate endgame source has checked. */
    private void advance() {
        var lesson = lessons.getSelectionModel().getSelectedItem();
        if (lesson == null) {
            return;
        }
        preview.advance(study.selectionProperty().get().node().position(), lesson.moves());
        var frame = preview.frameProperty().get();
        play.setText(frame == null ? "Lehrlinie abspielen"
                : frame.step() == frame.total() ? "Zurück zur Stellung" : "Nächster Lehrzug");
        description.setText(lesson.explanation() + (frame != null && lesson.steps().size() >= frame.step()
                ? "\n" + lesson.steps().get(frame.step() - 1) : ""));
    }

    /**
     * Opening candidate with readable observation counts.
     *
     * @param move legal continuation
     * @param label readable SAN and results
     */
    private record BookRow(Move move, String label) {

        /**
         * Displays the concise observations with the move.
         *
         * @return visible label
         */
        @Override
        public String toString() {
            return label;
        }
    }

    /**
     * Loaded local index and provenance notice.
     *
     * @param path configured source path
     * @param book independently rebuilt or configured index
     * @param notice feedback if the configured book failed
     */
    private record LoadedBook(Optional<Path> path, Optional<OpeningBook> book, String notice) {
    }
}
