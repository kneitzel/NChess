package de.neitzel.nchess;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Properties;

import de.neitzel.chess.ChessRules;
import de.neitzel.chess.Position;
import de.neitzel.chess.notation.San;
import de.neitzel.chess.notation.UciMove;
import de.neitzel.chess.opening.Repertoire;
import de.neitzel.chess.study.Pgn;
import de.neitzel.chess.study.VariationTree;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Checks both the published line and branches needed to escape the illustrative trap. */
final class ItalianStudyTest {
    /** Creates the study fixture. */
    ItalianStudyTest() {}

    /**
     * Replays every edge independently.
     * @param tree lesson
     * @param id current node
     * @param moves SAN prefix
     * @param endings all leaf lines
     * @param junctions positions after the fifth white move in the quiet lines
     */
    private static void visit(VariationTree tree, long id, String moves, List<String> endings,
                              List<Position> junctions) {
        var node = tree.node(id);
        var p = node.position();
        if (moves.endsWith(" Nf6 d3") || moves.endsWith(" Nf6 c3") || moves.endsWith(" Bc5 c3")) {
            if (moves.split(" ").length == 10) {
                junctions.add(p);
            }
        }
        if (node.children().isEmpty()) {
            endings.add(moves);
            if (moves.endsWith("Nf3#")) {
                assertTrue(ChessRules.isInCheck(p, p.sideToMove()));
                assertTrue(ChessRules.legalMoves(p).isEmpty());
            } else {
                assertFalse(ChessRules.legalMoves(p).isEmpty());
            }
        }
        for (long child : node.children()) {
            var next = tree.node(child);
            var move = next.move().orElseThrow();
            assertEquals(ChessRules.play(p, move), next.position());
            visit(tree, child, moves + " " + San.format(p, move), endings, junctions);
        }
    }

    /**
     * Checks attribution, digest, transpositions and legal alternatives in the packaged study.
     * @throws IOException if the lesson is missing
     * @throws NoSuchAlgorithmException if SHA-256 is missing
     */
    @Tag("ITAL-01")
    @Test
    void verifiesAllPaths() throws IOException, NoSuchAlgorithmException {
        var metadata = new Properties();
        try (var in = getClass().getResourceAsStream("italian/lesson.properties")) {
            metadata.load(new java.io.InputStreamReader(in, StandardCharsets.UTF_8));
        }
        byte[] bytes;
        try (var in = getClass().getResourceAsStream("italian/lesson.pgn")) {
            bytes = in.readAllBytes();
        }
        assertEquals(metadata.getProperty("sha256"), HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(bytes)));
        var tree = Pgn.parse(new String(bytes, StandardCharsets.UTF_8)).getFirst();
        assertEquals("CC BY 4.0 https://creativecommons.org/licenses/by/4.0/", tree.tags().get("License"));
        assertEquals(tree.tags().get("License"), metadata.getProperty("license"));
        assertTrue(tree.tags().get("Copyright").contains("Konrad Neitzel"));
        var endings = new ArrayList<String>();
        var junctions = new ArrayList<Position>();
        visit(tree, VariationTree.ROOT, "", endings, junctions);
        assertEquals(9, endings.size());
        assertTrue(endings.stream().anyMatch(s -> s.endsWith("Nxf7 Qxg2 Rf1 Qxe4+ Be2 Nf3#")));
        assertTrue(endings.stream().anyMatch(s -> s.endsWith("Nxe5 Qg5 Nf3 Qxg2")));
        assertEquals(3, junctions.size());
        assertEquals(1, junctions.stream().map(Repertoire::key).distinct().count());
        for (String id : metadata.getProperty("tasks").split(" ")) {
            String[] parts = metadata.getProperty(id + ".choices").split("[|]");
            for (int i = 0; i < parts.length; i += 2) {
                var node = tree.node(VariationTree.ROOT);
                for (String token : (metadata.getProperty(id + ".path") + " " + parts[i]).split(" ")) {
                    var move = UciMove.parseLegal(node.position(), token);
                    node = node.children().stream().map(tree::node)
                            .filter(n -> n.move().orElseThrow().equals(move)).findFirst().orElseThrow();
                }
            }
        }
    }
}
