package de.neitzel.nchess;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

import de.neitzel.chess.Side;
import de.neitzel.chess.analysis.TrainingGoals;
import de.neitzel.chess.endgame.RookEndgame;
import de.neitzel.chess.notation.Fen;
import de.neitzel.chess.notation.UciMove;
import de.neitzel.chess.opening.Repertoire.Choice;
import de.neitzel.chess.opening.Repertoire.Plan;
import de.neitzel.chess.opening.Repertoire.Route;

/**
 * One entry in a reviewed local deck.
 * @param theme teaching motif
 * @param level editorial difficulty
 * @param card decision after the optional prefix
 */
record Exercise(String theme, String level, TrainingCard card) {
    /**
     * Loads a packaged deck. No path is accepted from a user file.
     * @param deck built-in resource directory
     * @return checked exercises
     * @throws IOException if a task cannot be validated
     */
    static List<Exercise> load(String deck) throws IOException {
        var data = new Properties();
        try (var in = Exercise.class.getResourceAsStream(deck + "/lesson.properties")) {
            if (in == null) {
                throw new IOException("Fehlende Aufgaben.");
            }
            data.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            return validate(deck, data);
        } catch (RuntimeException invalid) {
            throw new IOException("Die Aufgaben konnten nicht geprüft werden.", invalid);
        }
    }

    /**
     * Rejects the entire deck on unsupported metadata, duplicate identities or invalid lines.
     * @param deck course namespace
     * @param data bundled fields
     * @return immutable decisions
     * @throws IllegalArgumentException on inconsistent data
     */
    static List<Exercise> validate(String deck, Properties data) {
        if (!"1".equals(data.getProperty("format")) || !"1".equals(data.getProperty("revision"))
                || !"CC BY 4.0 https://creativecommons.org/licenses/by/4.0/".equals(data.getProperty("license"))
                || !"Konrad Neitzel · NChess".equals(data.getProperty("author"))) {
            throw new IllegalArgumentException("Unbekannte Quelle oder Version");
        }
        var result = new ArrayList<Exercise>();
        var ids = new HashSet<String>();
        for (String id : data.getProperty("tasks", "").split(" ")) {
            if (id.isBlank() || !ids.add(id)) {
                throw new IllegalArgumentException("Doppelte oder fehlende Kennung");
            }
            var fields = id + ".";
            var start = Fen.parse(data.getProperty(fields + "fen"));
            var prefix = Optional.ofNullable(data.getProperty(fields + "prefix")).map(UciMove::parse).stream().toList();
            var position = TrainingGoals.replay(start, prefix);
            var choices = TrainingCard.choices(data.getProperty(fields + "choices"));
            if (id.startsWith("lucena") || id.startsWith("philidor")) {
                var expected = id.startsWith("lucena") ? RookEndgame.Outcome.PAWN_SIDE_WIN : RookEndgame.Outcome.DRAW;
                var evidence = RookEndgame.analyze(start).flatMap(RookEndgame.Plan::evidence)
                        .orElseThrow(() -> new IllegalArgumentException("Ungeprüfte Turmstellung"));
                int offset = prefix.size();
                if (evidence.outcome() != expected || !evidence.line().subList(0, offset).equals(prefix)
                        || choices.size() != 1 || !choices.getFirst().move().equals(evidence.line().get(offset))
                        || !choices.getFirst().replies().equals(List.of(evidence.line().get(offset + 1)))) {
                    throw new IllegalArgumentException("Abweichende Stellung");
                }
            }
            if (id.startsWith("mate") && !Set.copyOf(TrainingGoals.mates(position)).equals(
                    choices.stream().map(Choice::move).collect(Collectors.toSet()))) {
                throw new IllegalArgumentException("Mattlösungen unvollständig");
            }
            var plan = new Plan(List.of(new Route(start, prefix, "")), data.getProperty(fields + "goal"), choices);
            var card = new TrainingCard("de.neitzel.nchess." + deck + ".1." + id, plan,
                    List.of(data.getProperty(fields + "hints").split("[|]")), Optional.empty());
            var title = data.getProperty(fields + "title", "");
            var level = data.getProperty(fields + "level", "");
            if (title.isBlank() || level.isBlank()) {
                throw new IllegalArgumentException("Fehlende Aufgabengruppe");
            }
            result.add(new Exercise(title, level, card));
        }
        return List.copyOf(result);
    }

    @Override
    public String toString() {
        return theme + " · " + level + (card.plan().position().sideToMove() == Side.WHITE
                ? " · Weiß" : " · Schwarz");
    }
}
