package de.neitzel.nchess;

import javafx.animation.PauseTransition;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.util.Duration;

/** Advances only the displayed ply, using one cancellable delay on the FX thread. */
final class GamePlayback {
    /** Owner of the played line and read-only review cursor. */
    private final GameViewModel game;
    /** One outstanding delay, also reset when the user changes speed. */
    private final PauseTransition delay = new PauseTransition(Duration.seconds(1));
    /** A dismissed menu may resume only an unchanged, previously advancing review. */
    private boolean interrupted;
    /** Set only while a review is advancing. */
    private final ReadOnlyBooleanWrapper advancing = new ReadOnlyBooleanWrapper();

    /**
     * Stops on return to live play, including game replacement.
     *
     * @param game live game behind the review
     */
    GamePlayback(GameViewModel game) {
        this.game = game;
        delay.setOnFinished(event -> advance());
        game.reviewProperty().addListener((observable, old, ply) -> {
            if (interrupted || ply.intValue() < 0) {
                pause();
            }
        });
        game.notation().addListener((javafx.beans.InvalidationListener) change -> interrupted = false);
        game.inProgressProperty().addListener((observable, old, current) -> interrupted = false);
    }

    /** Suspends an advancing timer across any number of menu switches. */
    void openMenu() {
        if (advancing.get()) {
            pause();
            interrupted = true;
        }
    }

    /** Restarts with a full interval only if nothing invalidated the interruption. */
    void dismissMenu() {
        if (interrupted) {
            toggle();
        }
    }

    /**
     * Exposes playback independently of the live clock.
     *
     * @return true while automatic review is enabled
     */
    ReadOnlyBooleanProperty playingProperty() {
        return advancing.getReadOnlyProperty();
    }

    /** Starts at the root from live play, or resumes from the visible position. */
    void toggle() {
        interrupted = false;
        if (advancing.get()) {
            pause();
        } else if (!game.notation().isEmpty()) {
            if (game.reviewProperty().get() < 0) {
                game.browse(0);
            }
            advancing.set(true);
            delay.playFromStart();
        }
    }

    /** Stops without moving the cursor or changing the game clock. */
    void pause() {
        interrupted = false;
        advancing.set(false);
        delay.stop();
    }

    /**
     * Sets the time between moves while keeping the current position.
     *
     * @param seconds positive number of seconds per half-move
     */
    void interval(double seconds) {
        delay.stop();
        delay.setDuration(Duration.seconds(seconds));
        if (advancing.get()) {
            delay.playFromStart();
        }
    }

    /** Advances one step unless a simultaneous manual action cancelled the timer. */
    void advance() {
        if (advancing.get()) {
            game.browse(game.displayedPly() + 1);
            if (advancing.get()) {
                delay.playFromStart();
            }
        }
    }

    /**
     * Stops playback and visits a position.
     *
     * @param ply completed half-moves, zero for the starting position
     */
    void seek(int ply) {
        pause();
        game.browse(ply);
    }
}
