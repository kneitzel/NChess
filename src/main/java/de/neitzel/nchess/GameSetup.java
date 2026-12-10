package de.neitzel.nchess;

import java.util.Objects;
import java.util.Optional;

import de.neitzel.chess.Position;
import de.neitzel.chess.Side;
import de.neitzel.chess.game.GameClock;
import de.neitzel.chess.search.SearchLimits;

/**
 * Configuration of a local game.
 *
 * @param start starting position
 * @param humanSide side played by the human, empty for two local players
 * @param level fixed-depth and node-budget preset for the built-in engine
 * @param timeControl clock configuration
 */
record GameSetup(Position start, Optional<Side> humanSide, Level level, GameClock.Settings timeControl) {

    /** Initial hotseat configuration. */
    static final GameSetup DEFAULT = new GameSetup(Position.initial(), Optional.empty(), Level.STANDARD);

    /**
     * Configures a game without a clock.
     *
     * @param start starting position
     * @param humanSide side played by the human, empty for hotseat
     * @param level fixed engine budget
     */
    GameSetup(Position start, Optional<Side> humanSide, Level level) {
        this(start, humanSide, level, GameClock.Settings.UNTIMED);
    }

    /** Validates the complete game configuration. */
    GameSetup {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(humanSide, "humanSide");
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(timeControl, "timeControl");
    }

    /** Reproducible search limits that do not depend on processor speed. */
    enum Level {
        /** A very short search. */
        BEGINNER("Einfach", 2, 1_500),
        /** A moderate search. */
        STANDARD("Mittel", 4, 12_000),
        /** A deeper search with a larger node allowance. */
        DEEP("Tief", 6, 48_000);

        /** Name shown in the new-game dialog. */
        private final String label;
        /** Limits passed to the iterative engine. */
        private final SearchLimits limits;

        /**
         * Creates the named fixed-budget preset.
         *
         * @param label visible label
         * @param depth maximum half-move depth
         * @param nodes maximum visited search nodes
         */
        Level(String label, int depth, long nodes) {
            SearchLimits full = SearchLimits.depth(depth);
            this.label = label;
            limits = new SearchLimits(depth, nodes, full.time(), full.reserve());
        }

        /**
         * Returns the configured search limits.
         *
         * @return depth and node budget
         */
        SearchLimits limits() {
            return limits;
        }

        /**
         * Returns the displayed level name.
         *
         * @return human-readable strength preset
         */
        @Override
        public String toString() {
            return label;
        }
    }
}
