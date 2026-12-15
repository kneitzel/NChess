package de.neitzel.nchess;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

import de.neitzel.chess.Move;
import de.neitzel.chess.Position;
import de.neitzel.chess.analysis.MoveAnalysis;
import de.neitzel.chess.evaluation.PositionEvaluator;
import de.neitzel.chess.game.GameRules;
import de.neitzel.chess.search.IterativeSearch;
import de.neitzel.chess.search.Negamax;
import de.neitzel.chess.search.SearchLimits;
import de.neitzel.chess.study.GameDocument;
import de.neitzel.chess.study.VariationTree;
import de.neitzel.chess.uci.ExternalUciEngine;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.beans.property.ReadOnlyDoubleWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

/** Runs interactive and batch analyses against immutable revisions of the current study. */
final class AnalysisViewModel {

    /** Reference engine name displayed with report provenance. */
    static final String ENGINE = "NeitzelLib Referenzengine";
    /** Current study and owner of the variation cursor. */
    private final StudyViewModel study;
    /** Callback queue owned by the UI thread. */
    private final Consumer<Runnable> dispatch;
    /** Same evaluation for candidate search and term differences. */
    private final MoveAnalysis analysis = new MoveAnalysis(new IterativeSearch(new Negamax(
            position -> PositionEvaluator.evaluate(position).activeScore(), Negamax.Horizon.QUIESCENCE, 4096)),
            PositionEvaluator::evaluate);
    /** Completed reports indexed by full request key. */
    private final Map<Key, Finding> completed = new HashMap<>();
    /** Completed report for the visible node, if any. */
    private final ReadOnlyObjectWrapper<Finding> visible = new ReadOnlyObjectWrapper<>();
    /** Human-readable progress and search status. */
    private final ReadOnlyStringWrapper message = new ReadOnlyStringWrapper("Bereit zur Analyse");
    /** Fraction of batch positions completed. */
    private final ReadOnlyDoubleWrapper fraction = new ReadOnlyDoubleWrapper(0);
    /** Ordered batch findings used by the interactive evaluation curve. */
    private final ObservableList<Finding> trend = FXCollections.observableArrayList();
    /** Visible position and its comparison move. */
    private Key focused;
    /** Execution identity incremented on cancellation or superseding requests. */
    private long epoch;
    /** Search thread that owns the current request. */
    private Thread worker;
    /** Search implementation and options snapshotted for the next request. */
    private AppSettings settings = AppSettings.DEFAULT;

    /**
     * Creates study analysis with an owner-thread callback queue.
     *
     * @param study active document and selection
     * @param dispatch routes callbacks to the owner thread
     */
    AnalysisViewModel(StudyViewModel study, Consumer<Runnable> dispatch) {
        this.study = study;
        this.dispatch = dispatch;
        focused = key(study.selectionProperty().get());
        study.selectionProperty().addListener((observable, previous, current) -> follow(current));
    }

    /**
     * Replaces engine configuration and clears findings from the old analysis source.
     *
     * @param settings persisted engine configuration
     */
    void configure(AppSettings settings) {
        var previous = this.settings;
        this.settings = settings;
        if (previous.external().equals(settings.external()) && previous.options().equals(settings.options())) {
            return;
        }
        stop();
        completed.clear();
        trend.clear();
        visible.set(null);
        fraction.set(0);
        message.set("Bereit zur Analyse");
    }

    /**
     * Returns the display preference for candidates and variations.
     *
     * @return current piece initials
     */
    PieceNotation notation() {
        return settings.notation();
    }

    /**
     * Exposes the finding for the current cursor.
     *
     * @return observable analysis report
     */
    ReadOnlyObjectProperty<Finding> findingProperty() {
        return visible.getReadOnlyProperty();
    }

    /**
     * Exposes search state and progress messages.
     *
     * @return observable status
     */
    ReadOnlyStringProperty statusProperty() {
        return message.getReadOnlyProperty();
    }

    /**
     * Exposes the current batch progress.
     *
     * @return fraction completed from zero to one
     */
    ReadOnlyDoubleProperty progressProperty() {
        return fraction.getReadOnlyProperty();
    }

    /**
     * Exposes newly computed evaluation points.
     *
     * @return read-only list of findings for the current analysis document
     */
    ObservableList<Finding> trend() {
        return FXCollections.unmodifiableObservableList(trend);
    }

    /**
     * Starts a one-position search at the active cursor.
     *
     * @param level per-candidate analysis budget
     */
    void analyzeCurrent(GameSetup.Level level) {
        start(List.of(focused), level.limits(), false);
    }

    /**
     * Analyzes each position along the study's first continuation path.
     *
     * @param level per-candidate analysis budget
     */
    void analyzeGame(GameSetup.Level level) {
        var path = new ArrayList<Position>();
        var requests = new ArrayList<Key>();
        var moves = new ArrayList<Move>();
        VariationTree.Node node = study.node(VariationTree.ROOT);
        while (true) {
            path.add(node.position());
            Optional<Move> next = firstMove(node);
            requests.add(new Key(study.identity(), node.id(), List.copyOf(path), List.copyOf(moves), next));
            if (next.isEmpty()) {
                break;
            }
            moves.add(next.orElseThrow());
            node = study.node(node.children().getFirst());
        }
        trend.clear();
        start(requests, level.limits(), true);
    }

    /** Stops working without changing the existing study. */
    void stop() {
        if (worker != null) {
            worker.interrupt();
            worker = null;
            epoch++;
            message.set("Analyse angehalten");
        }
    }

    /**
     * Applies analysis evidence separately from PGN comments and tree moves.
     *
     * @param finding active completed report
     */
    void saveEvidence(Finding finding) {
        if (finding.key().equals(focused)) {
            var first = finding.report().ranked().stream().findFirst().flatMap(MoveAnalysis.Candidate::line);
            int depth = first.map(MoveAnalysis.Line::depth).orElse(0);
            String summary = first.map(line -> AnalysisText.score(line.score(), line.bound()))
                    .orElse("Keine bewertete Fortsetzung");
            study.recordAnalysis(focused.node(), new GameDocument.AnalysisNote(finding.engine(),
                    Map.of("maxDepth", Integer.toString(finding.limits().maxDepth()),
                            "maxNodesPerReply", Long.toString(finding.limits().maxNodes())), depth, "", summary));
        }
    }

    /**
     * Invalidates work as soon as the user changes position or comparison move.
     *
     * @param selection new cursor and chronology
     */
    private void follow(StudyViewModel.Selection selection) {
        Key next = key(selection);
        if (!focused.equals(next)) {
            stop();
            if (!focused.document().equals(next.document())) {
                trend.clear();
                completed.clear();
            }
            focused = next;
            visible.set(completed.get(next));
            message.set(visible.get() == null ? "Bereit zur Analyse" : "Analyse abgeschlossen");
            fraction.set(visible.get() == null ? 0 : 1);
        }
    }

    /**
     * Creates a request key for the visible study cursor.
     *
     * @param selection current cursor
     * @return document ID, node and exact position chronology
     */
    private Key key(StudyViewModel.Selection selection) {
        var path = selection.path().stream().map(VariationTree.Node::position).toList();
        var moves = selection.path().stream().flatMap(node -> node.move().stream()).toList();
        return new Key(study.identity(), selection.node().id(), path, moves, firstMove(selection.node()));
    }

    /**
     * Exposes a line's first continuation as the move to compare.
     *
     * @param node study node
     * @return selected main continuation, if present
     */
    private Optional<Move> firstMove(VariationTree.Node node) {
        return node.children().isEmpty() ? Optional.empty() : study.node(node.children().getFirst()).move();
    }

    /**
     * Freezes a new set of requests and schedules it on a separate worker.
     *
     * @param requests chronological nodes to analyze
     * @param limits budget for each candidate reply
     * @param batch whether to collect a curve
     */
    private void start(List<Key> requests, SearchLimits limits, boolean batch) {
        stop();
        long ticket = ++epoch;
        fraction.set(0);
        message.set(batch ? "Partieanalyse 0 / " + requests.size() : "Stellungsanalyse läuft");
        AppSettings configuration = settings;
        worker = Thread.ofVirtual().name("nchess-analysis")
                .start(() -> calculate(requests, limits, batch, ticket, configuration));
    }

    /**
     * Runs bounded candidate comparison off the owner thread.
     *
     * @param requests independent position histories
     * @param limits budget per candidate continuation
     * @param batch whether findings belong to the batch curve
     * @param ticket current execution identity
     * @param configuration current engine preferences
     */
    private void calculate(List<Key> requests, SearchLimits limits, boolean batch, long ticket,
                           AppSettings configuration) {
        try {
            for (int index = 0; index < requests.size() && !Thread.currentThread().isInterrupted(); index++) {
                Key key = requests.get(index);
                Finding result = analyze(key, limits, configuration);
                if (Thread.currentThread().isInterrupted()) {
                    return;
                }
                int complete = index + 1;
                dispatch.accept(() -> accept(ticket, result, complete, requests.size(), batch));
            }
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException failure) {
            dispatch.accept(() -> {
                if (epoch == ticket) {
                    worker = null;
                    message.set("Analyse konnte nicht abgeschlossen werden: " + failure.getMessage());
                }
            });
        }
    }

    /**
     * Obtains a structured report from the selected engine or the internal fallback.
     *
     * @param key exact position and move path
     * @param limits search limits
     * @param configuration selected external engine and UCI options
     * @return report with actual engine provenance
     * @throws InterruptedException if cancellation interrupts external IO
     */
    private Finding analyze(Key key, SearchLimits limits, AppSettings configuration) throws InterruptedException {
        if (GameRules.automaticResult(key.path()).isPresent()) {
            return new Finding(key, limits, new MoveAnalysis.Report(key.path().getLast().sideToMove(),
                    List.of(), Optional.empty(), true), ENGINE);
        }
        String source = ENGINE;
        if (configuration.external().isPresent()) {
            try {
                var executable = configuration.external().orElseThrow();
                var engine = new ExternalUciEngine(List.of(executable.toString()), Duration.ofSeconds(5),
                        configuration.options());
                var external = engine.analyze(key.path().getFirst(), key.moves(), limits, 3, key.played());
                return new Finding(key, limits, external.report(), external.engine().name());
            } catch (IOException unavailable) {
                source = ENGINE + " (externe Engine nicht verfügbar)";
            }
        }
        return new Finding(key, limits,
                analysis.analyze(key.path(), limits, 3, key.played(), Thread.currentThread()::isInterrupted), source);
    }

    /**
     * Applies a result only while its background request still owns the presentation.
     *
     * @param ticket execution identity
     * @param finding immutable report for one node
     * @param count completed positions within this request
     * @param total number of positions requested
     * @param batch whether to record chart data
     */
    private void accept(long ticket, Finding finding, int count, int total, boolean batch) {
        if (ticket != epoch) {
            return;
        }
        completed.put(finding.key(), finding);
        if (finding.key().equals(focused)) {
            visible.set(finding);
        }
        if (batch) {
            trend.add(finding);
        }
        fraction.set((double) count / total);
        if (count == total) {
            worker = null;
            message.set("Analyse abgeschlossen");
        } else {
            message.set("Partieanalyse " + count + " / " + total);
        }
    }

    /**
     * Full analysis identity, including distinct histories reaching the same position.
     *
     * @param document identity of the opened study
     * @param node stable cursor node ID
     * @param path full chronology
     * @param moves chronological moves transmitted to external engines
     * @param played actual move used for comparison
     */
    record Key(UUID document, long node, List<Position> path, List<Move> moves, Optional<Move> played) {
    }

    /**
     * Computed candidate comparison with its request parameters.
     *
     * @param key analyzed document and cursor
     * @param limits search budget per candidate continuation
     * @param report shared engine analysis report
     * @param engine actual source of this result
     */
    record Finding(Key key, SearchLimits limits, MoveAnalysis.Report report, String engine) {
    }
}
