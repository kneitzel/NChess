package de.neitzel.nchess;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import de.neitzel.chess.Move;
import de.neitzel.chess.Side;
import de.neitzel.chess.game.Game;
import de.neitzel.chess.game.GameClock.Snapshot;

/**
 * Immutable local timeline. A turn starts immediately after the previous increment.
 * The active game owns the played prefix. Future moves never enter its rules or export.
 *
 * @param floor first ply with reliable clock evidence
 * @param starts paused balances from the floor through the last redo endpoint
 * @param redo removed decisions in restoration order
 */
record TurnHistory(int floor, List<Snapshot> starts, List<Step> redo) {

    /** Keeps snapshots independent of subsequent play. */
    TurnHistory {
        starts = List.copyOf(starts);
        redo = List.copyOf(redo);
        if (floor < 0 || starts.isEmpty()) {
            throw new IllegalArgumentException("Invalid clock history boundary");
        }
    }

    /**
     * Starts a timeline, also used to migrate an older checkpoint. Untimed
     * positions need only the active color, which alternates from the root.
     *
     * @param ply completed half-moves
     * @param clock only known clock reading
     * @return history with no invented time balances
     */
    static TurnHistory initial(int ply, Snapshot clock) {
        if (clock.settings().timed()) {
            return new TurnHistory(ply, List.of(clock.paused()), List.of());
        }
        var turns = new ArrayList<Snapshot>();
        for (int i = 0; i <= ply; i++) {
            Side side = (ply - i) % 2 == 0 ? clock.active() : clock.active().opposite();
            turns.add(new Snapshot(clock.settings(), side, Duration.ZERO, Duration.ZERO, false, false));
        }
        return new TurnHistory(0, turns, List.of());
    }

    /**
     * Records a new move and discards any previously removed continuation.
     *
     * @param ply active line length after the move
     * @param next exact balance after the increment
     * @return branched history
     */
    TurnHistory played(int ply, Snapshot next) {
        var kept = new ArrayList<>(starts.subList(0, ply - floor));
        kept.add(next.paused());
        return new TurnHistory(floor, kept, List.of());
    }

    /**
     * Retains a removed human decision with its original reply, if played.
     *
     * @param removed one or two consecutive half-moves
     * @param current both balances just before undo
     * @return history with this decision available first
     */
    TurnHistory removed(List<Move> removed, Snapshot current) {
        var future = new ArrayList<>(redo);
        future.addFirst(new Step(removed, current.paused()));
        return new TurnHistory(floor, starts, future);
    }

    /**
     * Keeps the recorded turns when the game ends and drops any abandoned continuation.
     *
     * @param ply completed half-moves in the final game
     * @return history limited to the played line
     */
    TurnHistory finished(int ply) {
        return redo.isEmpty() ? this : new TurnHistory(floor, starts.subList(0, ply - floor + 1), List.of());
    }

    /**
     * Consumes the nearest decision after the game has replayed its moves.
     *
     * @return history for the restored line
     */
    TurnHistory repeated() {
        return new TurnHistory(floor, starts, redo.subList(1, redo.size()));
    }

    /**
     * Looks up the exact beginning of a known turn.
     *
     * @param ply number of half-moves already played
     * @return paused clock before the side started thinking
     */
    Snapshot at(int ply) {
        return starts.get(ply - floor);
    }

    /**
     * Validates all stored moves and clock transitions before replacing a live session.
     *
     * @param setup starting position, opponent and time control
     * @param moves active line
     * @param current saved reading within the current turn
     * @throws IllegalArgumentException for inconsistent or impossible history
     */
    void validate(GameSetup setup, List<Move> moves, Snapshot current) {
        int ply = moves.size();
        if (floor > ply || !setup.timeControl().timed() && floor != 0
                || starts.size() != ply - floor + 1 + redo.stream().mapToInt(step -> step.moves().size()).sum()) {
            throw new IllegalArgumentException("Clock history does not cover the saved line");
        }
        Side side = setup.start().sideToMove();
        if (floor % 2 != 0) {
            side = side.opposite();
        }
        Snapshot first = starts.getFirst();
        if (setup.timeControl().timed()) {
            for (Side player : Side.values()) {
                int turns = floor / 2 + (player == setup.start().sideToMove() ? floor % 2 : 0);
                Duration maximum = setup.timeControl().initial().plus(setup.timeControl().increment().multipliedBy(turns));
                if (first.remaining(player).compareTo(maximum) > 0
                        || player != side && first.remaining(player).isZero()) {
                    throw new IllegalArgumentException("Invalid balance at the history boundary");
                }
            }
        }
        Snapshot previous = null;
        for (Snapshot start : starts) {
            if (start.active() != side || start.running() || !start.settings().equals(setup.timeControl())
                    || start.expired() && (starts.size() != 1 || !current.expired())) {
                throw new IllegalArgumentException("Invalid turn start");
            }
            if (previous != null) {
                validateTransition(previous, start);
            }
            previous = start;
            side = side.opposite();
        }
        validateReading(at(ply), current);
        if (!redo.isEmpty()) {
            var line = new ArrayList<>(moves);
            Side human = setup.humanSide().orElseThrow(() -> new IllegalArgumentException("No computer opponent"));
            for (Step step : redo) {
                if (at(line.size()).active() != human || step.clock().expired() || step.clock().running()) {
                    throw new IllegalArgumentException("Invalid saved decision");
                }
                line.addAll(step.moves());
                validateReading(at(line.size()), step.clock());
            }
            Game.restore(setup.start(), line, Optional.empty());
        }
    }

    /**
     * Checks that only the mover spent time and gained at most one increment.
     *
     * @param before start of the completed turn
     * @param after start of the following turn
     */
    private static void validateTransition(Snapshot before, Snapshot after) {
        Side mover = before.active();
        Duration balance = after.remaining(mover);
        if (!before.remaining(after.active()).equals(after.remaining(after.active()))
                || before.settings().timed() && (balance.isZero()
                || balance.minus(before.settings().increment()).compareTo(before.remaining(mover)) > 0
                || balance.compareTo(before.settings().increment()) <= 0 && balance.toNanos() != Long.MAX_VALUE)) {
            throw new IllegalArgumentException("Impossible clock transition");
        }
    }

    /**
     * Checks elapsed time within a single turn.
     *
     * @param start original turn boundary
     * @param reading later snapshot before a move
     */
    private static void validateReading(Snapshot start, Snapshot reading) {
        Side active = start.active();
        if (active != reading.active() || !start.settings().equals(reading.settings())
                || !start.remaining(active.opposite()).equals(reading.remaining(active.opposite()))
                || reading.remaining(active).compareTo(start.remaining(active)) > 0) {
            throw new IllegalArgumentException("Saved clocks conflict with the turn start");
        }
    }

    /**
     * One reversible decision, including time spent since the last move.
     *
     * @param moves human move and optional reply
     * @param clock exact paused balances before undo
     */
    record Step(List<Move> moves, Snapshot clock) {
        /** Requires a complete decision with at most one computer reply. */
        Step {
            moves = List.copyOf(moves);
            if (moves.isEmpty() || moves.size() > 2) {
                throw new IllegalArgumentException("Invalid decision length");
            }
        }
    }
}
