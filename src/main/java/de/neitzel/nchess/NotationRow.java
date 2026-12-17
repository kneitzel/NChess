package de.neitzel.nchess;

/**
 * One numbered turn in the displayed game. A missing move has an empty cell.
 *
 * @param number full-move number from the game position
 * @param whitePly one-based index of White's move, zero for an initial Black turn
 * @param white localized move by White, empty if the game started with Black
 * @param black localized reply, empty while Black has yet to play
 */
record NotationRow(int number, int whitePly, String white, String black) {

    /**
     * Identifies the position after the last recorded move in this row.
     *
     * @return completed half-moves
     */
    int lastPly() {
        return black.isEmpty() ? whitePly : whitePly + 1;
    }

    /**
     * Formats a move for a caption outside the two-column notation.
     *
     * @param ply recorded half-move in this row
     * @return move with its number and side-specific punctuation
     */
    String label(int ply) {
        return ply == whitePly ? number + ". " + white : number + "... " + black;
    }
}
