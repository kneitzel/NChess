package de.neitzel.nchess;

/** Piece initials for display only. File formats always use the chess core's notation. */
enum PieceNotation {
    /** Standard international SAN. */
    INTERNATIONAL("International · K Q R B N"),
    /** German initials, including promotions. */
    GERMAN("Deutsch · K D T L S");

    /** Example shown in the preferences. */
    private final String label;

    /**
     * Names the preference.
     *
     * @param label visible choice
     */
    PieceNotation(String label) {
        this.label = label;
    }

    /**
     * Converts a single SAN token, retaining files, castling, checks and disambiguation.
     *
     * @param san canonical move from the notation writer
     * @return text for display
     */
    String display(String san) {
        return this == INTERNATIONAL ? san : san.replace('Q', 'D').replace('R', 'T').replace('B', 'L').replace('N', 'S');
    }

    @Override
    public String toString() {
        return label;
    }
}
