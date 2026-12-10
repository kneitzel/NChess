package de.neitzel.nchess;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.Accessors;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import de.neitzel.chess.Move;
import de.neitzel.chess.Position;
import de.neitzel.chess.Side;
import de.neitzel.chess.endgame.Syzygy;
import de.neitzel.chess.evaluation.PositionEvaluator;
import de.neitzel.chess.game.GameClock;
import de.neitzel.chess.game.GameResult;
import de.neitzel.chess.notation.San;
import de.neitzel.chess.notation.UciMove;
import de.neitzel.chess.opening.BookPlayer;
import de.neitzel.chess.search.IterativeSearch;
import de.neitzel.chess.search.Negamax;
import de.neitzel.chess.search.SearchLimits;
import de.neitzel.chess.search.SearchReport;
import de.neitzel.chess.search.SearchResult;
import de.neitzel.chess.study.GameDocument;
import de.neitzel.chess.study.VariationTree;
import de.neitzel.chess.uci.ExternalUciEngine;
import de.neitzel.chessfx.BoardMarkings;
import de.neitzel.chessfx.BoardOrientation;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

/** Owns observable play state and mediates between the FX thread and the reference engine. */
@Accessors(fluent = true)
final class GameViewModel {

    /** Local game, including authority for pending computer moves. */
    private final LocalGameSession session;
    /** Search configuration reused for independent requests. */
    private final IterativeSearch engine = new IterativeSearch(new Negamax(
            position -> PositionEvaluator.evaluate(position).activeScore(), Negamax.Horizon.QUIESCENCE, 4096));
    /** Position snapshot shown by the board. */
    private final ReadOnlyObjectWrapper<Position> boardSnapshot =
            new ReadOnlyObjectWrapper<>(this, "position", Position.initial());
    /** Side shown at the bottom of the board. */
    private final ReadOnlyObjectWrapper<BoardOrientation> bottomSide =
            new ReadOnlyObjectWrapper<>(this, "orientation", BoardOrientation.WHITE);
    /** Whether the board may request a local move. */
    private final ReadOnlyBooleanWrapper canPlay = new ReadOnlyBooleanWrapper(this, "humanTurn", true);
    /** Whether a game can still be adjudicated by the user. */
    private final ReadOnlyBooleanWrapper runningGame = new ReadOnlyBooleanWrapper(this, "inProgress", true);
    /** Clock display snapshot, sampled by the FX timer. */
    private final ReadOnlyObjectWrapper<GameClock.Snapshot> currentClock;
    /** Main turn or result label. */
    private final ReadOnlyStringWrapper message = new ReadOnlyStringWrapper(this, "status", "Weiß am Zug");
    /** Search activity or the result of the last computer turn. */
    private final ReadOnlyStringWrapper computerMessage = new ReadOnlyStringWrapper(this, "computerStatus", "Bereit");
    /** Complete board annotations for the current turn. */
    private final ReadOnlyObjectWrapper<BoardMarkings> moveMarkings =
            new ReadOnlyObjectWrapper<>(this, "markings", BoardMarkings.EMPTY);
    /** Notation rows of the local game. */
    private final ObservableList<String> moveRows = FXCollections.observableArrayList();
    /** Read-only view of the changing notation rows. */
    private final ObservableList<String> readonlyRows = FXCollections.unmodifiableObservableList(moveRows);
    /** Current background computation, interrupted whenever the game changes out from under it. */
    private ComputerWork worker;
    /** Whether the independent analysis workspace is active. */
    private boolean studying;
    /**
     * Returns a complete copyable preferences snapshot.
     *
     * @return configured engine, data and play defaults
     */
    @Getter(AccessLevel.PACKAGE)
    private AppSettings settings = AppSettings.DEFAULT;

    /** Creates the initial workspace with two local players and White below the board. */
    GameViewModel() {
        this(GameSetup.Level.STANDARD.limits().time());
    }

    /**
     * Creates a workspace with a time allowance for each computer move.
     *
     * @param computerTimeLimit maximum duration of a computer turn
     */
    GameViewModel(Duration computerTimeLimit) {
        session = new LocalGameSession(System::nanoTime, computerTimeLimit);
        currentClock = new ReadOnlyObjectWrapper<>(this, "clock", session.clockSnapshot());
    }

    /**
     * Changes the play backend and invalidates queued output from the previous engine.
     *
     * @param preferences saved local configuration
     */
    void configure(AppSettings preferences) {
        session.invalidateComputerTurn();
        stopWorker();
        settings = preferences;
        bottomSide.set(preferences.orientation());
        turnChanged();
        if (preferences.missingEngine()) {
            message.set("Externe Engine fehlt · In Einstellungen auswählen");
        }
    }

    /**
     * Exposes the current position snapshot to the view.
     *
     * @return observable position
     */
    ReadOnlyObjectProperty<Position> positionProperty() {
        return boardSnapshot.getReadOnlyProperty();
    }

    /**
     * Exposes the current orientation to the view.
     *
     * @return observable orientation
     */
    ReadOnlyObjectProperty<BoardOrientation> orientationProperty() {
        return bottomSide.getReadOnlyProperty();
    }

    /**
     * Exposes the interactive move-input flag.
     *
     * @return whether it is a human turn
     */
    ReadOnlyBooleanProperty humanTurnProperty() {
        return canPlay.getReadOnlyProperty();
    }

    /**
     * Exposes the game state for game actions.
     *
     * @return whether the game can still be ended by the user
     */
    ReadOnlyBooleanProperty inProgressProperty() {
        return runningGame.getReadOnlyProperty();
    }

    /**
     * Exposes both clocks to the view at a single reading.
     *
     * @return observable clock snapshot
     */
    ReadOnlyObjectProperty<GameClock.Snapshot> clockProperty() {
        return currentClock.getReadOnlyProperty();
    }

    /** Updates the displayed clocks and adjudicates a flag when time expires. */
    void sampleClocks() {
        if (session.adjudicateFlag()) {
            stopWorker();
            publish();
        } else if (session.setup().timeControl().timed() && session.result().isEmpty()) {
            currentClock.set(session.clockSnapshot());
        }
        refreshComputerStatus();
    }

    /** Pauses or resumes the local game and its background opponent. */
    void togglePause() {
        if (!studying && session.toggleClock()) {
            stopWorker();
            turnChanged();
        } else {
            publish();
        }
    }

    /** Freezes live play and invalidates work while the independent study is active. */
    void enterStudy() {
        studying = true;
        session.suspend();
        stopWorker();
        publish();
    }

    /** Returns to live play while leaving an explicitly paused clock stopped. */
    void exitStudy() {
        studying = false;
        turnChanged();
    }

    /**
     * Copies the played line into an independently editable variation tree.
     *
     * @return study document of the current local game and its clock state
     */
    GameDocument copyGame() {
        var copy = new VariationTree(session.positions().getFirst());
        long parent = VariationTree.ROOT;
        for (Move move : session.moves()) {
            parent = copy.append(parent, move).id();
        }
        String score = session.result().map(result -> result.winner().map(side ->
                side == Side.WHITE ? "1-0" : "0-1").orElse("1/2-1/2")).orElse("*");
        copy.setTags(Map.of("Result", score, "Date",
                LocalDate.now().format(DateTimeFormatter.ofPattern("uuuu.MM.dd", Locale.ROOT))));
        var played = new GameDocument.PlayedGame(session.moves(), session.result(), session.clockSnapshot());
        return new GameDocument(UUID.randomUUID(), copy, VariationTree.ROOT, Optional.of(played), Map.of());
    }

    /**
     * Saves the local game and both remaining clock values.
     *
     * @param destination user-selected checkpoint path
     * @throws IOException if the checkpoint could not be saved
     */
    void saveCheckpoint(Path destination) throws IOException {
        GameCheckpoint checkpoint = session.checkpoint();
        if (checkpoint.result().isPresent()) {
            stopWorker();
        }
        publish();
        checkpoint.write(destination);
    }

    /**
     * Opens a local game checkpoint after validating its full history and remaining time.
     *
     * @param source user-selected checkpoint path
     * @throws IOException if the checkpoint could not be opened
     * @throws IllegalArgumentException if the saved game is inconsistent
     */
    void loadCheckpoint(Path source) throws IOException {
        session.restore(GameCheckpoint.read(source));
        stopWorker();
        moveRows.clear();
        chooseOrientation();
        turnChanged();
    }

    /**
     * Exposes the latest game status.
     *
     * @return observable turn, engine status or result
     */
    ReadOnlyStringProperty statusProperty() {
        return message.getReadOnlyProperty();
    }

    /**
     * Exposes the computer activity sampled by the FX clock.
     *
     * @return the computer status text
     */
    ReadOnlyStringProperty computerStatusProperty() {
        return computerMessage.getReadOnlyProperty();
    }

    /**
     * Exposes board annotations for the current state.
     *
     * @return observable current-turn markings
     */
    ReadOnlyObjectProperty<BoardMarkings> markingsProperty() {
        return moveMarkings.getReadOnlyProperty();
    }

    /**
     * Exposes the current notation to a list view.
     *
     * @return read-only observable move rows
     */
    ObservableList<String> notation() {
        return readonlyRows;
    }

    /**
     * Exposes the new-game defaults implied by the current mode.
     *
     * @return game configuration
     */
    GameSetup setup() {
        return session.setup();
    }

    /** Switches the viewing angle independently of the position. */
    void flipBoard() {
        bottomSide.set(bottomSide.get() == BoardOrientation.WHITE ? BoardOrientation.BLACK : BoardOrientation.WHITE);
    }

    /**
     * Starts a new local game and launches the first computer turn when needed.
     *
     * @param setup starting position, human side and search level
     */
    void start(GameSetup setup) {
        stopWorker();
        session.start(setup);
        moveRows.clear();
        chooseOrientation();
        turnChanged();
    }

    /** Places the user's side below the board for a newly opened game. */
    private void chooseOrientation() {
        bottomSide.set(session.setup().humanSide().map(side ->
                side == Side.BLACK ? BoardOrientation.BLACK : BoardOrientation.WHITE).orElse(settings.orientation()));
    }

    /**
     * Plays a move requested by the board.
     *
     * @param move legal move for the current snapshot
     */
    void play(Move move) {
        if (!studying && session.playHuman(move)) {
            turnChanged();
        } else {
            sampleClocks();
        }
    }

    /** Ends the current game by resignation, when available. */
    void resign() {
        if (session.resign()) {
            stopWorker();
            publish();
        }
    }

    /** Records a mutually accepted draw in a live hotseat game. */
    void agreeDraw() {
        if (session.agreeDraw()) {
            publish();
        }
    }

    /**
     * Returns applicable draw claims for selection in the UI.
     *
     * @return legal current-position and announced-move claims
     */
    List<SearchResult.Claim> drawClaims() {
        return session.drawClaims();
    }

    /**
     * Makes the selected draw claim.
     *
     * @param claim legal claim and optional announced move
     */
    void claimDraw(SearchResult.Claim claim) {
        if (session.claim(claim)) {
            publish();
        }
    }

    /** Cancels background computation when the window is closed or a game stops. */
    void stopWorker() {
        if (worker != null) {
            worker.thread().interrupt();
            worker = null;
        }
        computerMessage.set("Bereit");
    }

    /** Publishes one game transition and schedules the next computer turn if present. */
    private void turnChanged() {
        publish();
        if (!studying) {
            AppSettings snapshot = settings;
            session.prepareComputerTurn().ifPresent(request -> {
                var progress = new AtomicReference<>(new ComputerProgress("Computerzug vorbereiten", Optional.empty()));
                var thread = Thread.ofVirtual().name("nchess-computer-turn")
                        .unstarted(() -> think(request, snapshot, progress));
                worker = new ComputerWork(thread, System.nanoTime(), request.limits(), progress);
                refreshComputerStatus();
                thread.start();
            });
        }
    }

    /**
     * Searches away from the FX thread and posts its final report back to the owner.
     *
     * @param request computer turn with immutable input
     * @param preferences engine and resource snapshot for this request
     * @param progress most recent immutable update from this search
     */
    private void think(LocalGameSession.ComputerTurn request, AppSettings preferences,
                       AtomicReference<ComputerProgress> progress) {
        try {
            ComputerAnswer answer = calculate(request, preferences, progress::set);
            if (!Thread.currentThread().isInterrupted()) {
                Platform.runLater(() -> {
                    switch (session.accept(request, answer.report())) {
                        case APPLIED -> {
                            worker = null;
                            computerMessage.set(completedComputerStatus(progress.get().phase(), answer.report()));
                            turnChanged();
                            if (!answer.notice().isBlank()) {
                                message.set(message.get() + " · " + answer.notice());
                            }
                        }
                        case INVALID -> {
                            worker = null;
                            message.set("Der Computer hat keinen legalen Zug geliefert.");
                            computerMessage.set(message.get());
                        }
                        case STALE -> { }
                    }
                });
            }
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException failure) {
            Platform.runLater(() -> {
                if (session.abandon(request)) {
                    worker = null;
                    message.set("Die Computersuche wurde abgebrochen.");
                    computerMessage.set(message.get());
                }
            });
        }
    }

    /**
     * Selects configured external or local move sources within the request budget.
     *
     * @param request immutable move-search request
     * @param preferences saved resources for this search
     * @param publish receives the current phase and completed iterations
     * @return legal search report and fallback notice
     * @throws InterruptedException if an external request is cancelled
     */
    private ComputerAnswer calculate(LocalGameSession.ComputerTurn request, AppSettings preferences,
                                     Consumer<ComputerProgress> publish)
            throws InterruptedException {
        String notice = "";
        SearchLimits limits = request.limits();
        if (preferences.external().isPresent()) {
            publish.accept(new ComputerProgress("Externe Engine", Optional.empty()));
            long started = System.nanoTime();
            try {
                Path executable = preferences.external().orElseThrow();
                Duration timeout = limits.time().compareTo(Duration.ofSeconds(5)) < 0
                        ? limits.time() : Duration.ofSeconds(5);
                if (preferences.missingEngine() || timeout.toMillis() < 1) {
                    throw new IOException("Enginepfad fehlt oder Uhrzeit ist abgelaufen");
                }
                var adapter = new ExternalUciEngine(List.of(executable.toString()), timeout, preferences.options());
                var answer = adapter.analyze(request.path().getFirst(), request.moves(), limits, 1, Optional.empty());
                return new ComputerAnswer(externalReport(answer.bestMove()), "");
            } catch (IOException unavailable) {
                notice = "Externe Engine nicht verfügbar · Einstellungen";
                long remaining = Math.max(0, limits.time().toNanos() - (System.nanoTime() - started));
                limits = new SearchLimits(limits.maxDepth(), limits.maxNodes(), Duration.ofNanos(remaining), Duration.ZERO);
            }
        }
        var stop = Thread.currentThread();
        var root = request.path().getLast();
        Consumer<SearchReport> iteration = report ->
                publish.accept(new ComputerProgress("Interne Engine", Optional.of(report)));
        if (root.pieces().size() <= 7 && preferences.fathom().isPresent() && preferences.tables().isPresent()) {
            publish.accept(new ComputerProgress("Endspieldaten prüfen", Optional.empty()));
            var tables = new Syzygy(preferences.fathom().orElseThrow(), preferences.tables().orElseThrow(), Duration.ofMillis(750));
            var answer = tables.choose(request.path(), engine, limits, stop::isInterrupted, iteration);
            return new ComputerAnswer(answer.search().orElseGet(() -> externalReport(answer.move())), notice);
        }
        if (preferences.book().isPresent() && request.path().size() <= 24) {
            publish.accept(new ComputerProgress("Eröffnungsbuch prüfen", Optional.empty()));
            var book = new BookPlayer(BookPlayer.Source.load(preferences.book().orElseThrow()), engine);
            var choice = book.choose(request.path(), new BookPlayer.Settings(BookPlayer.Strategy.MOST_OBSERVED, 24, 1, 0),
                    limits, stop::isInterrupted, iteration);
            return new ComputerAnswer(choice.searchResult().orElseGet(() -> externalReport(choice.move())), notice);
        }
        publish.accept(new ComputerProgress("Interne Engine", Optional.empty()));
        return new ComputerAnswer(engine.search(request.path(), limits, stop::isInterrupted, iteration), notice);
    }

    /** Samples the current worker on the FX thread without queuing an event for each update. */
    private void refreshComputerStatus() {
        if (worker == null) {
            return;
        }
        var update = worker.progress().get();
        String elapsed = searchTime(System.nanoTime() - worker.started());
        if (!worker.limits().time().equals(GameSetup.Level.STANDARD.limits().time())) {
            elapsed += " / " + searchTime(worker.limits().time().toNanos());
        }
        String details = update.iteration().map(GameViewModel::searchDetails).orElse("");
        computerMessage.set(update.phase() + " · " + elapsed + details);
    }

    /**
     * Formats the terminal search result for the status line.
     *
     * @param phase last reported move source
     * @param report completed request
     * @return source, timing, completed depth and stop condition
     */
    private static String completedComputerStatus(String phase, SearchReport report) {
        String reason = switch (report.reason()) {
            case TIME_LIMIT -> report.completed().isPresent() ? "Zeitlimit" : "Zeitlimit · Reservezug";
            case NODE_LIMIT -> "Knotenlimit";
            case TRAVERSAL_LIMIT -> "Suchgrenze";
            case STOP_REQUESTED -> "Suche gestoppt";
            default -> "Computerzug gespielt";
        };
        if (report.reason() == SearchReport.Reason.EXTERNAL_COMPLETION) {
            return phase + " · " + reason;
        }
        return reason + " · " + searchTime(report.elapsedNanos()) + searchDetails(report);
    }

    /**
     * Formats the visited nodes and uses the last completed line for the preview.
     *
     * @param report report from the current or completed search
     * @return available search details for the status line
     */
    private static String searchDetails(SearchReport report) {
        String line = report.completed().stream().flatMap(result -> result.principalVariation().stream())
                .limit(4).map(UciMove::format).collect(Collectors.joining(" "));
        return " · Tiefe " + report.depth() + " · " + report.visitedNodes() + " Knoten"
                + (line.isEmpty() ? "" : " · Variante " + line);
    }

    /**
     * Formats elapsed or allowed search time in seconds.
     *
     * @param nanos time in nanoseconds
     * @return elapsed or allowed time with one decimal place
     */
    private static String searchTime(long nanos) {
        long tenths = Math.round(nanos / 100_000_000.0);
        return (tenths / 10) + "," + (tenths % 10) + " s";
    }

    /**
     * One active computation and its handoff from the search thread to the FX thread.
     *
     * @param thread background search thread
     * @param started monotonic timestamp when the request was issued
     * @param limits request allowance
     * @param progress latest search-thread update
     */
    private record ComputerWork(Thread thread, long started, SearchLimits limits,
                                AtomicReference<ComputerProgress> progress) {
    }

    /**
     * Immutable update from the background worker.
     *
     * @param phase current move source or lookup
     * @param iteration last fully searched depth, if available
     */
    private record ComputerProgress(String phase, Optional<SearchReport> iteration) {
    }

    /**
     * Wraps an independently validated book, table or UCI move for the shared turn handler.
     *
     * @param move legal recommendation
     * @return report with the validated move and no local search score
     */
    private static SearchReport externalReport(Optional<Move> move) {
        return new SearchReport(Optional.empty(), 0, 0, 0, move, SearchReport.Reason.EXTERNAL_COMPLETION);
    }

    /**
     * Computer response and an optional fallback notice.
     *
     * @param report completed move result
     * @param notice user-visible fallback information
     */
    private record ComputerAnswer(SearchReport report, String notice) {
    }

    /** Updates the affected FX properties from the game's canonical model. */
    private void publish() {
        Position position = session.position();
        List<Move> moves = session.moves();
        List<Position> path = session.positions();
        boardSnapshot.set(position);
        moveMarkings.set(new BoardMarkings(moves.isEmpty() ? Optional.empty() : Optional.of(moves.getLast()),
                Map.of(), List.of()));
        for (int index = moveRows.size(); index < moves.size(); index++) {
            Position before = path.get(index);
            moveRows.add(before.fullmoveNumber() + (before.sideToMove() == Side.WHITE ? ". " : "... ")
                    + San.format(before, moves.get(index)));
        }
        canPlay.set(!studying && session.humanTurn());
        runningGame.set(session.result().isEmpty());
        var clock = session.clockSnapshot();
        currentClock.set(clock);
        message.set(session.result().map(GameViewModel::describe).orElseGet(() -> {
            if (studying || clock.settings().timed() && !clock.running()) {
                return "Partie pausiert";
            }
            return session.humanTurn() ? sideName(position.sideToMove()) + " am Zug" : "Computer überlegt";
        }));
    }

    /**
     * Formats remaining time as a clock label, rounding up while time remains.
     *
     * @param remaining nonnegative clock duration
     * @return visible minute and second reading
     */
    static String clockLabel(Duration remaining) {
        long seconds = remaining.toSeconds() + (remaining.getNano() == 0 ? 0 : 1);
        return String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60);
    }

    /**
     * Formats the outcome and its rule for the visible status.
     *
     * @param result completed game result
     * @return localized result and reason
     */
    private static String describe(GameResult result) {
        String reason = switch (result.reason()) {
            case CHECKMATE -> "Schachmatt";
            case STALEMATE -> "Patt";
            case DEAD_POSITION -> "tote Stellung";
            case THREEFOLD_REPETITION -> "dreifache Wiederholung";
            case FIVEFOLD_REPETITION -> "fünffache Wiederholung";
            case FIFTY_MOVE_RULE -> "50-Züge-Regel";
            case SEVENTY_FIVE_MOVE_RULE -> "75-Züge-Regel";
            case RESIGNATION, RESIGNATION_DRAW -> "Aufgabe";
            case DRAW_AGREEMENT -> "Vereinbarung";
            case TIME_FORFEIT, TIME_FORFEIT_DRAW -> "Zeitüberschreitung";
        };
        return result.winner().map(side -> sideName(side) + " gewinnt").orElse("Remis") + " · " + reason;
    }

    /**
     * Names a side for the German-language desktop view.
     *
     * @param side chess side
     * @return localized side name
     */
    private static String sideName(Side side) {
        return side == Side.WHITE ? "Weiß" : "Schwarz";
    }
}
