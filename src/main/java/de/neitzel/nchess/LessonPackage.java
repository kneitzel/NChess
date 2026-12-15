package de.neitzel.nchess;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import de.neitzel.chess.ChessRules;
import de.neitzel.chess.Move;
import de.neitzel.chess.Position;
import de.neitzel.chess.notation.Fen;
import de.neitzel.chess.notation.San;
import de.neitzel.chess.notation.UciMove;
import de.neitzel.chess.opening.Repertoire.Choice;
import de.neitzel.chess.opening.Repertoire.Plan;
import de.neitzel.chess.opening.Repertoire.Route;
import de.neitzel.chess.study.NodeAnnotations;
import de.neitzel.chess.study.Pgn;
import de.neitzel.chess.study.VariationTree;

/**
 * Canonical, single-source teaching package. No path, script, account or profile from an input is copied.
 * @param publisher stable author namespace
 * @param course stable course identifier
 * @param revision content version
 * @param author attribution
 * @param source original publication reference
 * @param changes description of adaptations
 * @param root original position
 * @param questions checked decisions
 */
record LessonPackage(String publisher, String course, int revision, String author, String source,
                     String changes, Position root, List<Question> questions) {
    /** Only this license is accepted by the first version. */
    static final String LICENSE = "CC BY 4.0 https://creativecommons.org/licenses/by/4.0/";
    /** Permission declaration repeated on each decision. Never sufficient to authorize a transfer. */
    private static final String USES = "local,print,share";
    /** Fixed file names without any resolution relative to foreign data. */
    private static final Set<String> FILES = Set.of("lesson.pgn", "lesson.properties", "worksheet.html");
    /** Maximum byte size of an individual file. */
    private static final int LIMIT = 1_048_576;

    /**
     * A learning revision is independent of the overall content revision.
     * @param id stable objective
     * @param version learning revision
     * @param path legal moves to the question
     * @param goal learning prompt
     * @param hint independent hint
     * @param answers acceptable moves
     * @param note authored explanation
     */
    record Question(String id, int version, List<Move> path, String goal, String hint, List<Move> answers, String note) {
        /** Checks bounded input and freezes all moves. */
        Question {
            path = List.copyOf(path);
            answers = List.copyOf(answers);
            identifier(id);
            if (version < 1 || path.size() > 200 || answers.isEmpty() || answers.size() > 20) {
                throw new IllegalArgumentException("Unzulässiger Aufgabenumfang.");
            }
            text(goal);
            text(hint);
            text(note);
        }

        @Override public String toString() { return id + " · " + goal; }
    }

    /** Rejects incompatible sources and validates every move on construction. */
    LessonPackage {
        questions = List.copyOf(questions);
        identifier(publisher);
        identifier(course);
        text(author);
        text(source);
        text(changes);
        if (revision < 1 || questions.isEmpty() || questions.size() > 50
                || questions.stream().map(Question::id).distinct().count() != questions.size()
                || ChessRules.isInCheck(root, root.sideToMove().opposite())) {
            throw new IllegalArgumentException("Unzulässige Stellung, Version oder Aufgabenliste.");
        }
        for (var q : questions) {
            plan(root, q);
        }
    }

    /**
     * Rejects ambiguous fields and PGN comment delimiters.
     * @param value single-line prose
     */
    private static void text(String value) {
        if (value.isBlank() || value.length() > 500 || !value.equals(value.strip())
                || value.matches("(?s).*[{}\\p{Cntrl}].*")) {
            throw new IllegalArgumentException("Bitte einzeiligen Text ohne geschweifte Klammern eingeben.");
        }
    }

    /**
     * Checks a bounded identifier without access to the filesystem.
     * @param id requested identifier
     */
    private static void identifier(String id) {
        if (!id.matches("[A-Za-z0-9_-]{1,60}")) {
            throw new IllegalArgumentException("Kennung aus Buchstaben A–Z, Ziffern, Bindestrich oder Unterstrich bilden.");
        }
    }

    /**
     * Verifies every answer using ordinary chess rules.
     * @param root starting board
     * @param q task
     * @return validated choices
     */
    private static Plan plan(Position root, Question q) {
        return new Plan(List.of(new Route(root, q.path(), "")), q.goal(),
                q.answers().stream().map(m -> new Choice(m, q.note(), List.of())).toList());
    }

    /**
     * Projects only training fields. No external profile is loaded.
     * @return exercises with stable learning keys
     */
    List<TrainingCard> cards() {
        return questions.stream().map(q -> new TrainingCard("file." + publisher + "." + course + "." + q.id()
                + "." + q.version(), plan(root, q), List.of(q.hint()), Optional.empty())).toList();
    }

    /**
     * Reconstructs a clean PGN exclusively from declared tasks.
     * @return deterministic annotated main line and branches
     */
    String pgn() {
        var tree = new VariationTree(root);
        var tags = new LinkedHashMap<String, String>();
        tags.put("Event", course);
        tags.put("Author", author);
        tags.put("Source", source);
        tags.put("License", LICENSE);
        tags.put("Changes", changes);
        tags.put("Revision", Integer.toString(revision));
        tree.setTags(tags);
        for (var q : questions) {
            var node = tree.node(0);
            for (var move : q.path()) {
                node = tree.append(node.id(), move);
            }
            for (var answer : q.answers()) {
                var child = tree.append(node.id(), answer);
                var notes = new ArrayList<>(child.annotations().afterMove());
                notes.add(q.id() + " · " + q.note());
                tree.annotate(child.id(), new NodeAnnotations(List.of(), notes, List.of()));
            }
        }
        return Pgn.format(tree);
    }

    /**
     * Encodes a legal move list.
     * @param moves path or answers
     * @return UCI tokens
     */
    private static String moves(List<Move> moves) {
        return moves.stream().map(UciMove::format).collect(Collectors.joining(" "));
    }

    /**
     * Produces a flat, strict UTF-8 companion with no continuations.
     * @return canonical data, including the PGN digest
     */
    String metadata() {
        var fields = new LinkedHashMap<String, String>();
        fields.put("format", "1");
        fields.put("publisher", publisher);
        fields.put("course", course);
        fields.put("revision", Integer.toString(revision));
        fields.put("author", author);
        fields.put("source", source);
        fields.put("license", LICENSE);
        fields.put("changes", changes);
        fields.put("root", Fen.format(root));
        fields.put("sha256", hash(pgn()));
        fields.put("tasks", questions.stream().map(Question::id).collect(Collectors.joining(" ")));
        for (var q : questions) {
            var prefix = q.id() + ".";
            fields.put(prefix + "version", Integer.toString(q.version()));
            fields.put(prefix + "path", moves(q.path()));
            fields.put(prefix + "side", plan(root, q).position().sideToMove().name());
            fields.put(prefix + "goal", q.goal());
            fields.put(prefix + "hint", q.hint());
            fields.put(prefix + "answers", moves(q.answers()));
            fields.put(prefix + "note", q.note());
            fields.put(prefix + "author", author);
            fields.put(prefix + "source", source);
            fields.put(prefix + "license", LICENSE);
            fields.put(prefix + "changes", changes);
            fields.put(prefix + "uses", USES);
        }
        return fields.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue() + "\n").collect(Collectors.joining());
    }

    /**
     * Identifies the companion, which itself binds the PGN.
     * @return reference for independent review
     */
    String fingerprint() { return hash(metadata()); }

    /**
     * Computes SHA-256 over exact UTF-8.
     * @param value canonical text
     * @return hexadecimal digest
     */
    private static String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException unavailable) {
            throw new IllegalStateException(unavailable);
        }
    }

    /**
     * Escapes untrusted prose in text nodes only.
     * @param text original
     * @return inert HTML text
     */
    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /**
     * Draws a printable text board, without borrowed artwork, remote fonts or scripts.
     * @param board decision position
     * @return local static diagram
     */
    private static String diagram(Position board) {
        var result = new StringBuilder("<pre>");
        String[] rows = Fen.format(board).split(" ")[0].split("/");
        int rank = 8;
        for (var row : rows) {
            result.append(rank--).append("  ");
            for (char c : row.toCharArray()) {
                if (Character.isDigit(c)) {
                    result.append("· ".repeat(c - '0'));
                } else {
                    result.append("♔♕♖♗♘♙♚♛♜♝♞♟".charAt("KQRBNPkqrbnp".indexOf(c))).append(' ');
                }
            }
            result.append('\n');
        }
        return result.append("   a b c d e f g h</pre>").toString();
    }

    /**
     * Renders every attribution on both the exercise and the separate solution sheet.
     * @return printable standalone HTML
     */
    String sheet() {
        var html = new StringBuilder("""
                <!doctype html><html lang="de"><meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <title>Schachaufgaben</title>
                <style>body{font:1rem/1.5 system-ui;max-width:42rem;margin:auto;padding:1rem;overflow-wrap:anywhere}
                pre{font:1.2rem/1.3 monospace}section{break-inside:avoid}h2{break-before:page}</style>
                <h1>Schachaufgaben</h1>
                """);
        var solutions = new StringBuilder("<h2>Lösungen</h2>");
        var credit = "<p><small>" + escape(author + " · " + source + " · " + LICENSE + " · " + changes
                + " · " + course + " " + revision) + "</small></p></section>";
        for (var q : questions) {
            var p = plan(root, q).position();
            var label = "<section><h3>" + q.id() + " · " + escape(q.goal()) + "</h3>";
            html.append(label).append(p.sideToMove() == de.neitzel.chess.Side.WHITE ? "Weiß zieht" : "Schwarz zieht")
                    .append(diagram(p)).append("<p>Hinweis · ").append(escape(q.hint())).append("</p>").append(credit);
            solutions.append(label).append("<p>").append(q.answers().stream().map(m -> San.format(p, m))
                    .collect(Collectors.joining(" / "))).append(" · ").append(escape(q.note())).append("</p>").append(credit);
        }
        return html.append(solutions).append("</html>\n").toString();
    }

    /**
     * Exports to a fresh directory only after a separate review of the exact content.
     * @param parent local destination
     * @param reviewed independently checked digest for this version
     * @param permission explicit permission from the author or reviewer for all three uses
     * @return completed directory
     * @throws IOException if authorization or writing fails
     */
    Path write(Path parent, String reviewed, boolean permission) throws IOException {
        if (!permission || !fingerprint().equals(reviewed)) {
            throw new IOException("Keine bestätigte Weitergabe für diese Fassung.");
        }
        var dir = Files.createTempDirectory(parent, "NChess-");
        try {
            Files.writeString(dir.resolve("lesson.pgn"), pgn());
            Files.writeString(dir.resolve("lesson.properties"), metadata());
            Files.writeString(dir.resolve("worksheet.html"), sheet());
            if (!read(dir).equals(this)) {
                throw new IOException("Prüfung der Ausgabe fehlgeschlagen.");
            }
            return dir;
        } catch (IOException | RuntimeException error) {
            for (var name : FILES) {
                Files.deleteIfExists(dir.resolve(name));
            }
            Files.deleteIfExists(dir);
            throw error;
        }
    }

    /**
     * Validates files without opening an incoming HTML document in a browser.
     * @param folder selected local package
     * @return new immutable lesson
     * @throws IOException on invalid input or unsupported terms
     */
    static LessonPackage read(Path folder) throws IOException {
        try (var files = Files.list(folder)) {
            if (Files.isSymbolicLink(folder) || !files.limit(4).map(p -> p.getFileName().toString())
                    .collect(Collectors.toSet()).equals(FILES)) {
                throw new IOException("Genau drei reguläre Paketdateien erforderlich.");
            }
            var input = new LinkedHashMap<String, String>();
            for (var name : FILES) {
                var file = folder.resolve(name);
                if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) || Files.size(file) > LIMIT) {
                    throw new IOException("Unzulässige Datei.");
                }
                input.put(name, Files.readString(file));
            }
            String meta = input.get("lesson.properties");
            var values = new LinkedHashMap<String, String>();
            for (var line : meta.lines().toList()) {
                int split = line.indexOf('=');
                if (split < 1 || values.put(line.substring(0, split), line.substring(split + 1)) != null) {
                    throw new IOException("Fehlerhaftes Aufgabenfeld.");
                }
            }
            if (!"1".equals(values.get("format")) || !LICENSE.equals(values.get("license"))) {
                throw new IOException("Format oder Rechte nicht unterstützt.");
            }
            var tasks = new ArrayList<Question>();
            var ids = values.get("tasks").split(" ");
            if (ids.length > 50) {
                throw new IOException("Zu viele Aufgaben.");
            }
            for (var id : ids) {
                String prefix = id + ".";
                if (!USES.equals(values.get(prefix + "uses"))) {
                    throw new IOException("Eingeschränkte Nutzung.");
                }
                tasks.add(new Question(id, Integer.parseInt(values.get(prefix + "version")),
                        parse(values.get(prefix + "path")), values.get(prefix + "goal"), values.get(prefix + "hint"),
                        parse(values.get(prefix + "answers")), values.get(prefix + "note")));
            }
            var lesson = new LessonPackage(values.get("publisher"), values.get("course"),
                    Integer.parseInt(values.get("revision")), values.get("author"), values.get("source"),
                    values.get("changes"), Fen.parse(values.get("root")), tasks);
            var pgn = input.get("lesson.pgn");
            if (!lesson.metadata().equals(meta) || !lesson.pgn().equals(pgn)
                    || !lesson.sheet().equals(input.get("worksheet.html")) || Pgn.parse(pgn).size() != 1) {
                throw new IOException("Dateien, Lösungen oder Rechte stimmen nicht überein.");
            }
            return lesson;
        } catch (RuntimeException invalid) {
            throw new IOException("Ungültiges Lernpaket.", invalid);
        }
    }

    /**
     * Parses a bounded path or a set of answer tokens.
     * @param raw space-separated UCI
     * @return coordinate moves
     */
    private static List<Move> parse(String raw) {
        return raw.isEmpty() ? List.of() : Arrays.stream(raw.split(" ")).map(UciMove::parse).toList();
    }
}
