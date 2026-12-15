package de.neitzel.nchess;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import de.neitzel.chess.Move;
import de.neitzel.chess.Position;
import de.neitzel.chess.Side;
import de.neitzel.chess.analysis.MoveAnalysis;
import de.neitzel.chess.analysis.TacticalMotifs;
import de.neitzel.chess.notation.San;
import de.neitzel.chess.search.SearchResult;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.geometry.Insets;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Displays candidate scores, feature explanations, and clickable evaluation history. */
final class AnalysisPane extends VBox {

    /** Independent study being analyzed and edited. */
    private final StudyViewModel study;
    /** Asynchronous analysis service for the current study. */
    private final AnalysisViewModel model;
    /** Rendered candidates for the selected history node. */
    private final ListView<CandidateRow> candidates = new ListView<>();
    /** Summary of the engine, budget and played move. */
    private final Label overview = new Label();
    /** Full variation and static change for the selected candidate. */
    private final Label details = new Label();
    /** Explicitly inserts the preview as a redactional variation. */
    private final Button adopt = new Button("Variante übernehmen");
    /** Persists the computed evidence independently of user comments. */
    private final Button retain = new Button("Befund speichern");
    /** Model move preview used to draw an arrow on the shared board. */
    private final ReadOnlyObjectWrapper<Move> previewMove = new ReadOnlyObjectWrapper<>();
    /** Plot series relative to White with clickable positions. */
    private final XYChart.Series<Number, Number> curve = new XYChart.Series<>();
    /** Plain-language motif and evidence displayed for the candidate. */
    private final Label motifText = new Label();
    /** Opens the legal evidence or its defending reply one move at a time. */
    private final Button playEvidence = new Button("Motivlinie abspielen");
    /** Independent playback that does not edit the game or cursor. */
    private final VariationPreview playback = new VariationPreview();
    /** Current motif worker, superseded when the candidate changes. */
    private Thread motifWorker;
    /** Evidence matching the selected candidate, if one is identified. */
    private TacticalMotifs.Evidence evidence;

    /**
     * Creates interactive analysis controls.
     *
     * @param study independent cursor and editor
     * @param model analysis worker for that study
     */
    AnalysisPane(StudyViewModel study, AnalysisViewModel model) {
        this.study = study;
        this.model = model;
        getStyleClass().add("analysis-pane");
        setPadding(new Insets(10));
        setSpacing(7);
        var level = new ChoiceBox<>(FXCollections.observableArrayList(GameSetup.Level.values()));
        level.setValue(GameSetup.Level.BEGINNER);
        level.setAccessibleText("Analysebudget je Zug");
        var current = new Button("Stellung");
        current.setOnAction(event -> model.analyzeCurrent(level.getValue()));
        var batch = new Button("Partie");
        batch.setOnAction(event -> model.analyzeGame(level.getValue()));
        var stop = new Button("Stopp");
        stop.setOnAction(event -> model.stop());
        var controls = new FlowPane(5, 5, level, current, batch, stop);
        var status = new Label();
        status.textProperty().bind(model.statusProperty());
        status.setWrapText(true);
        var progress = new ProgressBar();
        progress.setMaxWidth(Double.MAX_VALUE);
        progress.progressProperty().bind(model.progressProperty());

        candidates.setPlaceholder(new Label("Keine Kandidaten zur aktuellen Stellung"));
        candidates.setPrefHeight(135);
        candidates.setCellFactory(view -> new CandidateCell());
        candidates.getSelectionModel().selectedItemProperty().addListener(observable -> showCandidate());
        overview.setWrapText(true);
        details.setWrapText(true);
        adopt.setOnAction(event -> selectedLine().ifPresent(line -> study.insertVariation(line.variation())));
        retain.setOnAction(event -> {
            var finding = model.findingProperty().get();
            if (finding != null) {
                model.saveEvidence(finding);
            }
        });

        var halfmove = new NumberAxis("Halbzug", 0, 12, 4);
        halfmove.setAutoRanging(true);
        var score = new NumberAxis("Weiß (Bauern)", -11, 11, 5);
        var chart = new LineChart<>(halfmove, score);
        chart.setAnimated(false);
        chart.setLegendVisible(false);
        chart.getData().add(curve);
        chart.setMinHeight(120);
        chart.setPrefHeight(175);
        VBox.setVgrow(chart, Priority.ALWAYS);
        motifText.setWrapText(true);
        playEvidence.setVisible(false);
        playEvidence.managedProperty().bind(playEvidence.visibleProperty());
        playEvidence.setOnAction(event -> advanceEvidence());
        getChildren().addAll(controls, status, progress, overview, candidates, details, motifText,
                new FlowPane(6, 6, adopt, retain, playEvidence), chart);
        model.findingProperty().addListener(observable -> showReport());
        study.selectionProperty().addListener(observable -> showOverview());
        model.trend().addListener((ListChangeListener<AnalysisViewModel.Finding>) change -> showCurve());
        showReport();
    }

    /**
     * Provides the first move of the active preview to the board.
     *
     * @return observable move, null when no preview is selected
     */
    ReadOnlyObjectProperty<Move> previewProperty() {
        return previewMove.getReadOnlyProperty();
    }

    /**
     * Exposes the transient evidence replay to the shared board.
     *
     * @return independently stepped board frames
     */
    ReadOnlyObjectProperty<VariationPreview.Frame> replayProperty() {
        return playback.frameProperty();
    }

    /** Stops any old motif computation and closes the transient replay. */
    void stopPreview() {
        if (motifWorker != null) {
            motifWorker.interrupt();
            motifWorker = null;
        }
        playback.clear();
        evidence = null;
        motifText.setText("");
        playEvidence.setVisible(false);
        playEvidence.setText("Motivlinie abspielen");
    }

    /**
     * Calculates motif evidence for the selected candidate away from the FX thread.
     *
     * @param row immutable candidate and root
     */
    private void findMotif(CandidateRow row) {
        motifWorker = Thread.ofVirtual().name("nchess-tactical-motif").start(() -> {
            var motifs = TacticalMotifs.explain(row.root(), row.candidate().move());
            if (!Thread.currentThread().isInterrupted()) {
                Platform.runLater(() -> {
                    if (candidates.getSelectionModel().getSelectedItem() == row && !motifs.isEmpty()) {
                        evidence = motifs.getFirst();
                        motifText.setText(motifName(evidence.kind()) + " · " + switch (evidence.certainty()) {
                            case GEOMETRY -> "Stellungsmotiv";
                            case THREAT -> "Drohung mit legaler Verteidigung";
                            case CONFIRMED -> "Unmittelbare Fortsetzung geprüft";
                        } + " · " + String.join(", ", evidence.squares().stream().map(square -> square.notation()).toList()));
                        playEvidence.setVisible(true);
                    }
                });
            }
        });
    }

    /** Steps through the candidate's evidence, keeping the study itself unchanged. */
    private void advanceEvidence() {
        var row = candidates.getSelectionModel().getSelectedItem();
        if (row == null || evidence == null) {
            return;
        }
        playback.advance(row.root(), evidence.variation());
        var frame = playback.frameProperty().get();
        playEvidence.setText(frame == null ? "Motivlinie abspielen"
                : frame.step() == frame.total() ? "Zurück zur Stellung" : "Nächster Belegzug");
    }

    /**
     * Names one structured motif in the desktop interface.
     *
     * @param kind detected tactical pattern
     * @return localized name
     */
    private static String motifName(TacticalMotifs.Kind kind) {
        return switch (kind) {
            case FORK -> "Gabel";
            case PIN -> "Fesselung";
            case SKEWER -> "Spieß";
            case DISCOVERED_ATTACK -> "Abzugsangriff";
            case MATE_THREAT -> "Mattdrohung";
        };
    }

    /** Updates candidate rows when a valid report reaches the selected cursor. */
    private void showReport() {
        var finding = model.findingProperty().get();
        candidates.getItems().setAll(finding == null ? List.of() : finding.report().ranked().stream()
                .map(item -> new CandidateRow(finding.key().path().getLast(), item)).toList());
        candidates.getSelectionModel().selectFirst();
        showCandidate();
        showOverview();
    }

    /** Displays score provenance and a comparable played-move loss when available. */
    private void showOverview() {
        var finding = model.findingProperty().get();
        if (finding == null) {
            long id = study.selectionProperty().get().node().id();
            overview.setText(study.evidence(id).map(note -> note.engine() + " · Tiefe " + note.depth()
                    + "\n" + note.summary()).orElse(""));
            retain.setDisable(true);
            return;
        }
        retain.setDisable(false);
        var report = finding.report();
        String text = finding.engine() + " · " + (report.perspective() == Side.WHITE ? "Weiß" : "Schwarz")
                + "\nTiefe " + finding.limits().maxDepth() + " · " + finding.limits().maxNodes() + " Knoten je Antwort";
        if (report.played().isPresent()) {
            var loss = AnalysisText.loss(report);
            text += loss.isPresent() ? "\nBewertungsverlust des Partiezugs: " + loss.getAsInt() + " cp"
                    : "\nPartiezug und bester Zug: kein vergleichbarer Centipawn-Verlust";
        }
        overview.setText(text);
    }

    /** Relabels the existing analysis without starting another engine search. */
    void refreshNotation() {
        candidates.refresh();
        showCandidate();
    }

    /** Displays and previews one candidate without modifying the study. */
    private void showCandidate() {
        stopPreview();
        var row = candidates.getSelectionModel().getSelectedItem();
        var finding = model.findingProperty().get();
        if (row == null || finding == null) {
            adopt.setDisable(true);
            previewMove.set(null);
            details.setText("");
            return;
        }
        var candidate = row.candidate();
        findMotif(row);
        var selected = candidate.line();
        adopt.setDisable(selected.isEmpty());
        previewMove.set(candidate.move());
        String pv = selected.map(line -> AnalysisText.variation(finding.key().path().getLast(), line.variation(), model.notation()))
                .orElse("Keine vollständig gesuchte Variante.");
        var terms = candidate.deltas().stream().sorted(Comparator.comparingLong(
                (MoveAnalysis.FeatureDelta term) -> Math.abs(term.numerator())).reversed()).limit(3)
                .map(term -> AnalysisText.feature(term.feature()) + " "
                        + String.format(Locale.GERMAN, "%+.1f cp", term.numerator() / 24.0)).toList();

        if (!candidate.featureDeltasAvailable()) {
            details.setText(pv + "\nBewertungsmerkmale sind für diese Engine nicht verfügbar.");
            return;
        }
        details.setText(terms.isEmpty() ? pv : pv + "\nStatische Änderung · " + String.join(" · ", terms));
    }

    /**
     * Returns the completed continuation from the visible candidate row.
     *
     * @return line that can be explicitly inserted into the study
     */
    private Optional<MoveAnalysis.Line> selectedLine() {
        var candidate = candidates.getSelectionModel().getSelectedItem();
        return candidate == null ? Optional.empty() : candidate.candidate().line();
    }

    /** Rebuilds the plot with exact scores and navigation back to the respective game nodes. */
    private void showCurve() {
        curve.getData().clear();
        for (var finding : model.trend()) {
            var best = finding.report().ranked().stream().findFirst().flatMap(MoveAnalysis.Candidate::line);
            best.filter(line -> line.bound() == SearchResult.Bound.EXACT).ifPresent(line -> {
                var value = new XYChart.Data<Number, Number>(finding.key().path().size() - 1,
                        AnalysisText.chart(finding.report().perspective(), line.score()));
                value.nodeProperty().addListener((observable, previous, current) -> {
                    if (current != null) {
                        String label = "Halbzug " + (finding.key().path().size() - 1) + " · "
                                + AnalysisText.score(line.score(), line.bound());
                        current.setAccessibleText(label);
                        Tooltip.install(current, new Tooltip(label));
                        current.setOnMouseClicked(event -> {
                            if (study.contains(finding.key().node())) {
                                study.select(finding.key().node());
                            }
                        });
                    }
                });
                curve.getData().add(value);
            });
        }
    }

    /**
     * A displayed candidate with the exact position used to format it.
     *
     * @param root corresponding analysis position
     * @param candidate legal move and available search details
     */
    private record CandidateRow(Position root, MoveAnalysis.Candidate candidate) {
    }

    /** Formats a candidate against the position captured with it. */
    private final class CandidateCell extends ListCell<CandidateRow> {

        /** Creates one virtualized candidate row. */
        CandidateCell() {
        }

        /**
         * Shows SAN with the reported value, depth and bound.
         *
         * @param item candidate for the root
         * @param empty whether the virtualized row has no candidate
         */
        @Override
        protected void updateItem(CandidateRow item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setText(null);
            } else {
                String score = item.candidate().line().map(line -> AnalysisText.score(line.score(), line.bound())
                        + " · Tiefe " + line.depth()).orElse("Keine fertige Tiefe");
                setText(model.notation().display(San.format(item.root(), item.candidate().move())) + "   " + score);
            }
        }
    }
}
