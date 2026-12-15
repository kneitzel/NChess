package de.neitzel.nchess;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import de.neitzel.chess.Move;
import de.neitzel.chess.Position;
import de.neitzel.chess.Side;
import de.neitzel.chess.Square;
import de.neitzel.chess.notation.San;
import de.neitzel.chess.opening.OpeningBook;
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
    /** Origin and selection for every displayed count. */
    private final Label observationInfo = new Label();
    /** Full naming sources for all matching aliases. */
    private final Label provenance = new Label();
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
        openingInfo.setStyle("-fx-font-weight: bold;");
        observationInfo.setWrapText(true);
        provenance.setWrapText(true);
        var sources = new javafx.scene.control.TitledPane("Quellen und Prüfsumme", provenance);
        sources.setExpanded(false);
        sources.setAnimated(false);
        description.setWrapText(true);
        bookMoves.managedProperty().bind(bookMoves.visibleProperty());
        adopt.managedProperty().bind(bookMoves.visibleProperty());
        adopt.visibleProperty().bind(bookMoves.visibleProperty());
        bookMoves.setPrefHeight(145);
        adopt.disableProperty().bind(bookMoves.getSelectionModel().selectedItemProperty().isNull());
        adopt.setOnAction(event -> study.insertVariation(List.of(bookMoves.getSelectionModel().getSelectedItem().move())));
        lessons.setPlaceholder(new Label("Keine Endspielhilfe für diese Stellung"));
        lessons.setPrefHeight(150);
        lessons.getSelectionModel().selectedItemProperty().addListener(observable -> selectLesson());
        play.setDisable(true);
        play.setOnAction(event -> advance());
        getChildren().addAll(openingInfo, observationInfo, bookMoves, adopt, sources,
                new javafx.scene.control.Separator(), new Label("Endspielhilfen"), lessons, description, play);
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

    /** Looks up the current position with the new immutable selection. */
    void settingsChanged() {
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
        bookMoves.setVisible(false);
        lessons.getItems().clear();
        if (!active) {
            return;
        }
        observationInfo.setText("");
        provenance.setText("");
        openingInfo.setText("Eröffnungsindex und Stellung werden geprüft");
        var path = study.selectionProperty().get().path().stream().map(VariationTree.Node::position).toList();
        AppSettings configuration = settings.get();
        worker = Thread.ofVirtual().name("nchess-teaching").start(() -> {
            var selected = configuration.book().map(LocalBook::source).orElse(LocalBook.Bundled.EXAMPLES);
            var source = selected.book().isPresent() ? selected : LocalBook.Bundled.EXAMPLES;
            var finding = StudyKnowledge.inspect(path, source.book(), configuration);
            if (!Thread.currentThread().isInterrupted()) {
                Platform.runLater(() -> {
                    if (epoch == request) {
                        show(finding, path.getLast(), source == LocalBook.Bundled.EXAMPLES,
                                selected.error().orElse(""));
                    }
                });
            }
        });
    }

    /**
     * Presents observations and lessons from a completed request.
     *
     * @param result findings tied to the current cursor
     * @param root root of the displayed candidate moves
     * @param synthetic whether the source is the bundled four-game demonstration
     * @param notice optional configuration feedback
     */
    private void show(StudyKnowledge.Findings result, Position root, boolean synthetic, String notice) {
        worker = null;
        openingInfo.setText(result.match().map(KnowledgePane::describe).orElse("Keine bekannte Eröffnung"));
        var local = settings.get().book();
        String selection = result.source().map(source -> synthetic
                ? "Lehrbeispiel · 4 Partien mit erfundenen Ergebnissen"
                : local.orElseThrow().description(source)).orElse("Keine Buchdaten verfügbar");
        String perspective = result.moves().isEmpty() ? "Keine Buchzüge für diese Stellung"
                : "Ergebnisse für " + (root.sideToMove() == Side.WHITE ? "Weiß" : "Schwarz")
                + " · keine Zugbewertung\nS/R/N = Siege / Remis / Niederlagen";
        observationInfo.setText(String.join("\n", List.of(LocalBook.Bundled.NAMES.error().orElse(""),
                notice, selection, perspective).stream().filter(text -> !text.isBlank()).toList()));
        String names = result.match().stream().flatMap(hit -> hit.names().stream())
                .map(item -> item.title() + " · " + item.source()).collect(Collectors.joining("\n"));
        String counts = result.source().map(source -> source.version() + " · " + source.statisticsSource()).orElse("");
        String pin = synthetic ? "" : local.map(LocalBook::checksum).filter(value -> !value.isEmpty())
                .map(value -> "SHA-256 · " + value).orElse("Alte Auswahl ohne hinterlegte Prüfsumme");
        provenance.setText(String.join("\n", List.of(names, counts, pin).stream().filter(text -> !text.isBlank()).toList()));
        bookMoves.getItems().setAll(result.moves().stream().map(candidate -> new BookRow(candidate.move(),
                settings.get().notation().display(San.format(root, candidate.move())) + " · " + candidate.samples()
                + (candidate.samples() == 1 ? " Beobachtung" : " Beobachtungen")
                + "\nS/R/N " + candidate.wins() + "/" + candidate.draws() + "/" + candidate.losses())).toList());
        bookMoves.setVisible(!result.moves().isEmpty());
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
     * Labels all aliases and distinguishes an exact match from earlier evidence.
     *
     * @param match last recognized point on the study path
     * @return visible heading including the distance in half-moves
     */
    static String describe(OpeningBook.Match match) {
        String scope = switch (match.distance()) {
            case 0 -> "Aktuelle Stellung";
            case 1 -> "Zuletzt erkannt vor 1 Halbzug";
            default -> "Zuletzt erkannt vor " + match.distance() + " Halbzügen";
        };
        return scope + "\n" + match.names().stream().map(item -> item.eco() + " " + item.title())
                .distinct().collect(Collectors.joining("\n"));
    }
}
