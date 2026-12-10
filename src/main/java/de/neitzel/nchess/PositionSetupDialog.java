package de.neitzel.nchess;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import de.neitzel.chess.CastlingRight;
import de.neitzel.chess.Piece;
import de.neitzel.chess.PieceType;
import de.neitzel.chess.Position;
import de.neitzel.chess.Side;
import de.neitzel.chess.Square;
import de.neitzel.chess.notation.Fen;
import de.neitzel.chessfx.ChessBoard;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/** Edits a draft board and all six FEN fields, applying only a validated position. */
final class PositionSetupDialog extends Dialog<PositionSetupDialog.Selection> {

    /** Current draft pieces, independent of the opened game or analysis. */
    private final Map<Square, Piece> pieces = new HashMap<>();
    /** Preview used as a placement canvas. */
    private final ChessBoard board = new ChessBoard();
    /** Next active player. */
    private final ChoiceBox<String> side = new ChoiceBox<>(FXCollections.observableArrayList("Weiß", "Schwarz"));
    /** Individual castling permissions. */
    private final Map<CastlingRight, CheckBox> rights = new EnumMap<>(CastlingRight.class);
    /** En passant coordinate or dash. */
    private final TextField enPassant = new TextField();
    /** Half-move clock. */
    private final TextField halfmove = new TextField();
    /** Next full-move number. */
    private final TextField fullmove = new TextField();
    /** FEN clipboard or direct entry field. */
    private final TextField fen = new TextField();
    /** Validation feedback without discarding the draft. */
    private final Label diagnostic = new Label();

    /**
     * Opens a draft initialized from the visible board.
     *
     * @param owner main window
     * @param position snapshot to use as the draft starting point
     */
    PositionSetupDialog(Window owner, Position position) {
        initOwner(owner);
        setTitle("Stellung bearbeiten");
        board.setPrefSize(310, 310);
        board.setMinSize(260, 260);
        var palette = new ChoiceBox<>(FXCollections.observableArrayList(choices()));
        palette.getSelectionModel().selectFirst();
        palette.setAccessibleText("Figur zum Platzieren");
        board.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY || event.getButton() == MouseButton.SECONDARY) {
                board.squareAt(event.getX(), event.getY()).ifPresent(square -> {
                    Piece piece = event.getButton() == MouseButton.SECONDARY ? null : palette.getValue().piece();
                    if (piece == null) {
                        pieces.remove(square);
                    } else {
                        pieces.put(square, piece);
                    }
                    render();
                });
            }
        });
        var options = new GridPane();
        options.setHgap(8);
        options.setVgap(7);
        row(options, 0, "Platzieren", palette);
        row(options, 1, "Am Zug", side);
        row(options, 2, "En passant", enPassant);
        row(options, 3, "Halbzugzähler", halfmove);
        row(options, 4, "Zugnummer", fullmove);
        var castling = new VBox(4);
        for (CastlingRight right : CastlingRight.values()) {
            var field = new CheckBox(switch (right) {
                case WHITE_KINGSIDE -> "Weiß kurz";
                case WHITE_QUEENSIDE -> "Weiß lang";
                case BLACK_KINGSIDE -> "Schwarz kurz";
                case BLACK_QUEENSIDE -> "Schwarz lang";
            });
            rights.put(right, field);
            castling.getChildren().add(field);
        }
        row(options, 5, "Rochade", castling);
        var readFen = new Button("FEN laden");
        readFen.setOnAction(event -> {
            try {
                reset(Fen.parse(fen.getText()));
                diagnostic.setText("");
            } catch (IllegalArgumentException invalid) {
                diagnostic.setText(invalid.getMessage());
            }
        });
        fen.setPrefColumnCount(42);
        fen.setAccessibleText("FEN der Stellung");
        diagnostic.setWrapText(true);
        var pane = new VBox(10, new HBox(14, board, options), new HBox(8, fen, readFen), diagnostic);
        pane.setPadding(new Insets(10));
        getDialogPane().setContent(pane);
        reset(position);
        var analyze = new ButtonType("In Analyse öffnen", ButtonBar.ButtonData.OK_DONE);
        var play = new ButtonType("Als Partie starten", ButtonBar.ButtonData.OTHER);
        getDialogPane().getButtonTypes().setAll(analyze, play, ButtonType.CANCEL);
        for (ButtonType action : new ButtonType[] {analyze, play}) {
            getDialogPane().lookupButton(action).addEventFilter(ActionEvent.ACTION, event -> {
                try {
                    checkedPosition();
                } catch (IllegalArgumentException invalid) {
                    diagnostic.setText(invalid.getMessage());
                    event.consume();
                }
            });
        }
        setResultConverter(action -> action == analyze || action == play ? new Selection(checkedPosition(), action == play)
                : null);
    }

    /**
     * Enumerates a clearing tool and the two colors of the six standard pieces.
     *
     * @return ordered palette choices
     */
    private static ArrayList<Choice> choices() {
        var choices = new ArrayList<Choice>();
        choices.add(new Choice("Feld leeren", null));
        for (Side side : Side.values()) {
            for (PieceType type : PieceType.values()) {
                String name = switch (type) {
                    case PAWN -> "Bauer";
                    case KNIGHT -> "Springer";
                    case BISHOP -> "Läufer";
                    case ROOK -> "Turm";
                    case QUEEN -> "Dame";
                    case KING -> "König";
                };
                choices.add(new Choice((side == Side.WHITE ? "Weiß " : "Schwarz ") + name, new Piece(side, type)));
            }
        }
        return choices;
    }

    /**
     * Updates the draft and controls after a successful FEN parse.
     *
     * @param position complete source position
     */
    private void reset(Position position) {
        pieces.clear();
        pieces.putAll(position.pieces());
        side.getSelectionModel().select(position.sideToMove() == Side.WHITE ? 0 : 1);
        rights.forEach((right, field) -> field.setSelected(position.castlingRights().contains(right)));
        enPassant.setText(position.enPassantTarget().map(Square::notation).orElse("-"));
        halfmove.setText(Integer.toString(position.halfmoveClock()));
        fullmove.setText(Integer.toString(position.fullmoveNumber()));
        fen.setText(Fen.format(position));
        render();
    }

    /** Updates only the visual placement preview, which can temporarily lack kings. */
    private void render() {
        board.setPosition(new Position(pieces, Side.WHITE, java.util.Set.of(), Optional.empty(), 0, 1));
    }

    /**
     * Builds a snapshot and lets the shared FEN parser validate the rule fields.
     *
     * @return valid position selected by the user
     * @throws IllegalArgumentException if draft parts do not form a supported FEN
     */
    private Position checkedPosition() {
        var selected = java.util.EnumSet.noneOf(CastlingRight.class);
        rights.forEach((right, field) -> {
            if (field.isSelected()) {
                selected.add(right);
            }
        });
        String target = enPassant.getText().strip();
        Optional<Square> ep = target.equals("-") || target.isBlank() ? Optional.empty() : Optional.of(Square.parse(target));
        return validate(pieces, side.getSelectionModel().getSelectedIndex() == 0 ? Side.WHITE : Side.BLACK, selected, ep,
                Integer.parseInt(halfmove.getText().strip()), Integer.parseInt(fullmove.getText().strip()));
    }

    /**
     * Validates all six FEN parts with the shared parser.
     *
     * @param pieces draft pieces
     * @param side active side
     * @param rights castling flags
     * @param ep en passant target, if applicable
     * @param halfmove half-move clock
     * @param fullmove positive move number
     * @return canonical validated position
     */
    static Position validate(Map<Square, Piece> pieces, Side side, java.util.Set<CastlingRight> rights, Optional<Square> ep,
                             int halfmove, int fullmove) {
        return Fen.parse(Fen.format(new Position(pieces, side, rights, ep, halfmove, fullmove)));
    }

    /**
     * Places an accessible form field under a text label.
     *
     * @param grid form layout
     * @param index row index
     * @param name displayed field name
     * @param field field associated with the label
     */
    private static void row(GridPane grid, int index, String name, javafx.scene.Node field) {
        var label = new Label(name);
        label.setLabelFor(field);
        grid.addRow(index, label, field);
    }

    /**
     * Validated result of the placement editor.
     *
     * @param position snapshot to open
     * @param play whether to start a live game instead of a study
     */
    record Selection(Position position, boolean play) {
    }

    /**
     * A piece placement option.
     *
     * @param label readable name
     * @param piece occupant to place, null for clearing
     */
    private record Choice(String label, Piece piece) {

        /**
         * Returns the palette label.
         *
         * @return visible option
         */
        @Override
        public String toString() {
            return label;
        }
    }
}
