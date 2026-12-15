package de.neitzel.nchess;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

import de.neitzel.chess.Move;
import de.neitzel.chess.Position;
import de.neitzel.chess.notation.UciMove;
import de.neitzel.chess.opening.Repertoire;
import de.neitzel.chess.opening.Repertoire.Choice;
import de.neitzel.chess.opening.Repertoire.Plan;
import de.neitzel.chess.opening.Repertoire.Route;

/**
 * One validated local question, independent of the current game and study.
 * @param id stable objective including publisher and learning revision
 * @param plan legal choices
 * @param hints gradual prompts
 * @param example illustrative deviation, never an automatic error verdict
 */
record TrainingCard(String id, Plan plan, List<String> hints, Optional<Choice> example) {
    /** Rejects empty tasks or invalid illustrative lines before showing them. */
    TrainingCard {
        hints = List.copyOf(hints);
        if (id.isBlank() || hints.isEmpty() || hints.stream().anyMatch(String::isBlank)) {
            throw new IllegalArgumentException("Unvollständige Aufgabe");
        }
        example.ifPresent(c -> new Plan(plan.routes(), plan.goal(), List.of(c)));
    }

    /**
     * Includes position, learner color and accepted moves in the local identity.
     * @return progress key unaffected by hints or move order
     */
    String key() {
        var solutions = plan.choices().stream().map(c -> UciMove.format(c.move())).sorted().toList();
        return id + ":" + Repertoire.key(plan.position()) + ":" + String.join(",", solutions);
    }

    /**
     * Loads only the reviewed built-in Italian lesson.
     * @return validated white and black decisions
     * @throws IOException for missing or damaged teaching material
     */
    static List<TrainingCard> italian() throws IOException {
        var data = new Properties();
        try (var stream = TrainingCard.class.getResourceAsStream("italian/lesson.properties")) {
            if (stream == null) {
                throw new IOException("Die Italienisch-Lektion fehlt.");
            }
            data.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
            if (!"1".equals(data.getProperty("format"))) {
                throw new IOException("Unbekannte Lektion.");
            }
            var cards = new ArrayList<TrainingCard>();
            for (String id : data.getProperty("tasks").split(" ")) {
                var moves = Arrays.stream(data.getProperty(id + ".path").split(" ")).map(UciMove::parse).toList();
                var route = new Route(Position.initial(), moves, "");
                var plan = new Plan(List.of(route), data.getProperty(id + ".goal"),
                        choices(data.getProperty(id + ".choices")));
                cards.add(new TrainingCard("de.neitzel.nchess.italian.1." + id, plan,
                        List.of(data.getProperty(id + ".hints").split("[|]")),
                        Optional.ofNullable(data.getProperty(id + ".example")).map(s -> choices(s).getFirst())));
            }
            return List.copyOf(cards);
        } catch (RuntimeException invalid) {
            throw new IOException("Fehler in der Italienisch-Lektion.", invalid);
        }
    }

    /**
     * Reads paired move sequences and teaching explanations.
     * @param text move and response separated by a space, explanation after a vertical bar
     * @return candidate moves with zero or one typical response
     */
    static List<Choice> choices(String text) {
        var result = new ArrayList<Choice>();
        var tokens = text.split("[|]", -1);
        for (int i = 0; i < tokens.length; i += 2) {
            List<Move> moves = Arrays.stream(tokens[i].split(" ")).map(UciMove::parse).toList();
            result.add(new Choice(moves.getFirst(), tokens[i + 1], moves.subList(1, moves.size())));
        }
        return result;
    }
}
