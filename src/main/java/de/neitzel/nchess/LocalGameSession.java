package de.neitzel.nchess;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.Accessors;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.LongSupplier;

import de.neitzel.chess.ChessRules;
import de.neitzel.chess.Move;
import de.neitzel.chess.Position;
import de.neitzel.chess.Side;
import de.neitzel.chess.game.DrawClaim;
import de.neitzel.chess.game.Game;
import de.neitzel.chess.game.GameClock;
import de.neitzel.chess.game.GameResult;
import de.neitzel.chess.game.GameRules;
import de.neitzel.chess.search.SearchLimits;
import de.neitzel.chess.search.SearchReport;
import de.neitzel.chess.search.SearchResult;

/** Coordinates a game and its human or computer turns on the owning thread. */
@Accessors(fluent = true)
final class LocalGameSession {

    /**
     * Returns the configuration of the current game.
     *
     * @return current configuration
     */
    @Getter(AccessLevel.PACKAGE)
    private GameSetup setup;
    /** Source of legal game history and adjudication. */
    private Game game;
    /** Clock for the active game. */
    private GameClock clock;
    /** Injectable monotonic time source shared by clocks in this session. */
    private final LongSupplier time;
    /** Maximum time for a computer turn, including games without a clock. */
    private final Duration computerTimeLimit;
    /** Exact request that still has authority to play a computer move. */
    private ComputerTurn pending;

    /** Opens the default local game. */
    LocalGameSession() {
        this(System::nanoTime);
    }

    /**
     * Opens a local game with the given monotonic time source.
     *
     * @param time clock source in nanoseconds
     */
    LocalGameSession(LongSupplier time) {
        this(time, GameSetup.Level.STANDARD.limits().time());
    }

    /**
     * Opens a local game with the given clock source and search allowance.
     *
     * @param time clock source in nanoseconds
     * @param computerTimeLimit maximum duration of a computer turn
     */
    LocalGameSession(LongSupplier time, Duration computerTimeLimit) {
        this.time = time;
        this.computerTimeLimit = computerTimeLimit;
        start(GameSetup.DEFAULT);
    }

    /**
     * Replaces the game and invalidates any queued computer result.
     *
     * @param configuration starting position, opponent and level
     */
    void start(GameSetup configuration) {
        Game replacement = new Game(configuration.start());
        pending = null;
        setup = configuration;
        game = replacement;
        clock = new GameClock(configuration.timeControl(), replacement.position().sideToMove(), time);
        if (game.result().isPresent()) {
            clock.pause();
        }
    }

    /**
     * Restores a validated game and both clocks, pausing a timed game while opening it.
     *
     * @param checkpoint persisted session state
     */
    void restore(GameCheckpoint checkpoint) {
        Game replay = Game.restore(checkpoint.setup().start(), checkpoint.moves(), checkpoint.result());
        var savedClock = checkpoint.clock();
        boolean timedOut = replay.result().map(GameResult::reason)
                .filter(reason -> reason == GameResult.Reason.TIME_FORFEIT || reason == GameResult.Reason.TIME_FORFEIT_DRAW)
                .isPresent();
        if (replay.position().sideToMove() != savedClock.active() || savedClock.expired() != timedOut
                || timedOut && !replay.result().orElseThrow().equals(GameRules.timeForfeit(replay.position(), savedClock.active()))) {
            throw new IllegalArgumentException("Saved clocks conflict with the restored game");
        }
        var restoredClock = new GameClock(checkpoint.clock().paused(), time);
        pending = null;
        setup = checkpoint.setup();
        game = replay;
        clock = restoredClock;
    }

    /**
     * Takes a portable snapshot of the local game and its current clocks.
     *
     * @return data needed to reopen the game
     */
    GameCheckpoint checkpoint() {
        var sampled = clock.snapshot();
        if (sampled.expired() && result().isEmpty()) {
            applyFlag(sampled.active());
        }
        return new GameCheckpoint(setup, moves(), result(), sampled);
    }

    /**
     * Reads both clocks at one monotonic time.
     *
     * @return current two-player clock snapshot
     */
    GameClock.Snapshot clockSnapshot() {
        return clock.snapshot();
    }

    /** Removes the current request's authority before switching engines. */
    void invalidateComputerTurn() {
        pending = null;
    }

    /** Freezes the time and invalidates background work when opening the independent study. */
    void suspend() {
        adjudicateFlag();
        pending = null;
        clock.pause();
    }

    /**
     * Toggles time charging and invalidates a request paused mid-search.
     *
     * @return whether the clock could be toggled
     */
    boolean toggleClock() {
        if (!setup.timeControl().timed() || result().isPresent() || adjudicateFlag()) {
            return false;
        }
        if (clock.snapshot().running()) {
            pending = null;
            clock.pause();
        } else {
            clock.resume();
        }
        return true;
    }

    /**
     * Applies the current automatic flag rule, if time is exhausted.
     *
     * @return whether the game ended on this call
     */
    boolean adjudicateFlag() {
        if (result().isPresent()) {
            return false;
        }
        var flagged = clock.expired();
        if (flagged.isEmpty()) {
            return false;
        }
        applyFlag(flagged.orElseThrow());
        return true;
    }

    /**
     * Records the flag that was detected at a specific clock reading.
     *
     * @param flagged side whose time ran out
     */
    private void applyFlag(Side flagged) {
        pending = null;
        clock.pause();
        game.flagFell(flagged);
    }

    /**
     * Returns the active position.
     *
     * @return immutable position
     */
    Position position() {
        return game.position();
    }

    /**
     * Returns the current chronological game path.
     *
     * @return immutable history including the start
     */
    List<Position> positions() {
        return game.positions();
    }

    /**
     * Returns the moves of the current local game.
     *
     * @return immutable move history
     */
    List<Move> moves() {
        return game.moves();
    }

    /**
     * Returns the game's outcome if it has ended.
     *
     * @return game result or empty while play continues
     */
    Optional<GameResult> result() {
        return game.result();
    }

    /**
     * Indicates whether a human move is allowed.
     *
     * @return whether the game is live and controlled by a local player at this turn
     */
    boolean humanTurn() {
        return result().isEmpty() && clock.permitsMove()
                && setup.humanSide().map(side -> side == position().sideToMove()).orElse(true);
    }

    /**
     * Plays a legal move on a human turn.
     *
     * @param move requested move
     * @return whether the request was applied
     */
    boolean playHuman(Move move) {
        if (!humanTurn() || !ChessRules.isLegal(position(), move)) {
            return false;
        }
        return completeMove(move);
    }

    /**
     * Takes a snapshot for a new computer turn.
     *
     * @return search work when a live computer turn has no pending request
     */
    Optional<ComputerTurn> prepareComputerTurn() {
        if (result().isPresent() || !clock.permitsMove() || humanTurn() || pending != null) {
            return Optional.empty();
        }
        SearchLimits limits = setup.level().limits();
        Duration available = setup.timeControl().timed()
                ? clock.snapshot().remaining(position().sideToMove()) : limits.time();
        if (computerTimeLimit.compareTo(available) < 0) {
            available = computerTimeLimit;
        }
        limits = new SearchLimits(limits.maxDepth(), limits.maxNodes(), available, Duration.ZERO);
        pending = new ComputerTurn(game.positions(), game.moves(), limits);
        return Optional.of(pending);
    }

    /**
     * Commits a matching result on the owning thread.
     *
     * @param request original computer request
     * @param report completed search report
     * @return whether the move was applied, invalid or superseded
     */
    Outcome accept(ComputerTurn request, SearchReport report) {
        if (!abandon(request)) {
            return Outcome.STALE;
        }
        if (adjudicateFlag()) {
            return Outcome.APPLIED;
        }
        Optional<SearchResult.Claim> claim = report.completed().flatMap(SearchResult::claim);
        if (claim.isPresent() && game.claimDraw(claim.get().rule(), claim.get().announcedMove())) {
            clock.pause();
            return Outcome.APPLIED;
        }
        Optional<Move> move = report.bestMove().or(report::fallback);
        if (move.isEmpty() || !ChessRules.isLegal(game.position(), move.orElseThrow())) {
            return Outcome.INVALID;
        }
        return completeMove(move.orElseThrow()) || adjudicateFlag() ? Outcome.APPLIED : Outcome.INVALID;
    }

    /**
     * Plays an already validated move and switches the clock atomically at its reading.
     *
     * @param move legal move for the current snapshot
     * @return whether the move finished before the flag
     */
    private boolean completeMove(Move move) {
        return clock.completeMove(position().sideToMove(), () -> {
            game.play(move);
            return result().isEmpty();
        });
    }

    /** Result of attempting to apply a completed computer request. */
    enum Outcome {
        /** A move or draw claim was applied. */
        APPLIED,
        /** The response did not contain a playable action. */
        INVALID,
        /** Another game or turn superseded this request. */
        STALE
    }

    /**
     * Drops one active computer request, accepting only the original object.
     *
     * @param request request associated with an outcome or cancellation
     * @return whether the request was current
     */
    boolean abandon(ComputerTurn request) {
        if (request != pending || request == null) {
            return false;
        }
        pending = null;
        return true;
    }

    /**
     * Lists draw claims currently available to the human, including claims with an announced move.
     *
     * @return immutable available claims
     */
    List<SearchResult.Claim> drawClaims() {
        if (!humanTurn()) {
            return List.of();
        }
        List<Position> history = game.positions();
        List<Move> legal = ChessRules.legalMoves(game.position());
        var claims = new ArrayList<SearchResult.Claim>();
        for (DrawClaim rule : DrawClaim.values()) {
            if (GameRules.canClaim(history, rule, Optional.empty())) {
                claims.add(new SearchResult.Claim(rule, Optional.empty()));
            } else {
                for (Move move : legal) {
                    var announced = Optional.of(move);
                    if (GameRules.canClaim(history, rule, announced)) {
                        claims.add(new SearchResult.Claim(rule, announced));
                    }
                }
            }
        }
        return List.copyOf(claims);
    }

    /**
     * Applies a selected draw claim on a human turn.
     *
     * @param claim rule and optionally announced move
     * @return whether the draw claim was valid and the game ended
     */
    boolean claim(SearchResult.Claim claim) {
        if (!humanTurn() || !game.claimDraw(claim.rule(), claim.announcedMove())) {
            return false;
        }
        clock.pause();
        return true;
    }

    /**
     * Records resignation by the human side or the current player in a hotseat game.
     *
     * @return whether an active game ended
     */
    boolean resign() {
        if (adjudicateFlag()) {
            return true;
        }
        if (result().isPresent()) {
            return false;
        }
        pending = null;
        clock.pause();
        game.resign(setup.humanSide().orElse(game.position().sideToMove()));
        return true;
    }

    /**
     * Records a mutually accepted draw between the two local players.
     *
     * @return whether this was a live hotseat game
     */
    boolean agreeDraw() {
        if (adjudicateFlag()) {
            return true;
        }
        if (result().isPresent() || setup.humanSide().isPresent()) {
            return false;
        }
        clock.pause();
        game.agreeDraw();
        return true;
    }

    /**
     * Immutable search input passed to one worker.
     *
     * @param path known chronology, from the game start to the turn to search
     * @param moves chronological moves for UCI transmission
     * @param limits limits for the current engine strength preset
     */
    record ComputerTurn(List<Position> path, List<Move> moves, SearchLimits limits) {
    }
}
