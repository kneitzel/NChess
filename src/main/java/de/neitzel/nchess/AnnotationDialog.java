package de.neitzel.nchess;

import java.util.Arrays;
import java.util.List;

import de.neitzel.chess.study.NodeAnnotations;
import de.neitzel.chess.study.VariationTree;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/** Edits the comments and numeric glyphs at a single game-tree node. */
final class AnnotationDialog extends Dialog<NodeAnnotations> {

    /** Formats a sequence of distinct PGN comments without losing their text. */
    private static final String COMMENT_SEPARATOR = "\n\n";

    /**
     * Opens a dialog for one node, with move-only fields disabled at the root.
     *
     * @param owner main application window
     * @param node node being annotated
     */
    AnnotationDialog(Window owner, VariationTree.Node node) {
        initOwner(owner);
        setTitle("Knoten kommentieren");
        var annotations = node.annotations();
        var before = new TextArea(String.join(COMMENT_SEPARATOR, annotations.beforeMove()));
        before.setPrefRowCount(3);
        before.setWrapText(true);
        var after = new TextArea(String.join(COMMENT_SEPARATOR, annotations.afterMove()));
        after.setPrefRowCount(5);
        after.setWrapText(true);
        var glyphs = new TextField(String.join(" ", annotations.nags().stream().map(nag -> "$" + nag).toList()));
        var error = new Label();
        var content = new VBox(6, label("Kommentar vor dem Zug", before), before,
                label(node.move().isPresent() ? "Kommentar nach dem Zug" : "Kommentar zur Ausgangsstellung", after), after,
                label("NAGs, z. B. $1 $14", glyphs), glyphs, error);
        content.setPadding(new Insets(10));
        before.setDisable(node.move().isEmpty());
        glyphs.setDisable(node.move().isEmpty());
        getDialogPane().setContent(content);
        var save = new ButtonType("Übernehmen", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().setAll(save, ButtonType.CANCEL);
        getDialogPane().lookupButton(save).addEventFilter(ActionEvent.ACTION, event -> {
            try {
                read(annotations, before.getText(), after.getText(), glyphs.getText());
            } catch (IllegalArgumentException invalid) {
                error.setText("Erlaubt sind numerische NAGs von 0 bis 255.");
                glyphs.requestFocus();
                event.consume();
            }
        });
        setResultConverter(action -> action == save
                ? read(annotations, before.getText(), after.getText(), glyphs.getText()) : null);
    }

    /**
     * Associates a visible label with its field for keyboard and assistive use.
     *
     * @param text visible text
     * @param field field associated with the text
     * @return accessible label
     */
    private static Label label(String text, javafx.scene.control.Control field) {
        var label = new Label(text);
        label.setLabelFor(field);
        return label;
    }

    /**
     * Converts the form content into one immutable annotation replacement.
     *
     * @param original annotations before editing
     * @param before text for comments before the move
     * @param after text for comments after the move
     * @param glyphs text for numeric annotations separated by whitespace or comma
     * @return parsed complete annotation
     */
    private static NodeAnnotations read(NodeAnnotations original, String before, String after, String glyphs) {
        List<Integer> nags = glyphs.isBlank() ? List.of() : Arrays.stream(glyphs.strip().split("[\\s,]+"))
                .map(token -> token.startsWith("$") ? token.substring(1) : token).map(Integer::parseInt).toList();
        return new NodeAnnotations(comments(original.beforeMove(), before), comments(original.afterMove(), after), nags);
    }

    /**
     * Retains existing comment boundaries when the field was left untouched.
     *
     * @param original prior comments for the field
     * @param text current text
     * @return exact prior list or new blank-line-separated comments
     */
    private static List<String> comments(List<String> original, String text) {
        if (String.join(COMMENT_SEPARATOR, original).equals(text)) {
            return original;
        }
        return Arrays.stream(text.split(COMMENT_SEPARATOR)).filter(comment -> !comment.isBlank()).toList();
    }
}
