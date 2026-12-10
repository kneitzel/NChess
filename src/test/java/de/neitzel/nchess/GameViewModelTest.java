package de.neitzel.nchess;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import de.neitzel.chess.Position;
import de.neitzel.chessfx.BoardOrientation;
import org.junit.jupiter.api.Test;

/** Checks snapshot ownership and view-only orientation without starting the JavaFX toolkit. */
final class GameViewModelTest {

    /** Creates the test suite. */
    GameViewModelTest() {
    }

    /** Starts with the core's initial position and flips only the display orientation. */
    @Test
    void opensAndFlipsTheInitialPosition() {
        var model = new GameViewModel();
        Position snapshot = model.positionProperty().get();
        assertEquals(Position.initial(), snapshot);
        assertEquals(BoardOrientation.WHITE, model.orientationProperty().get());
        model.flipBoard();
        assertEquals(BoardOrientation.BLACK, model.orientationProperty().get());
        assertSame(snapshot, model.positionProperty().get());
    }
}
