package de.neitzel.nchess;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Fixed private allowlist. Settings, PGNs, credentials and game saves never enter a backup.
 * @param folder application data directory
 */
record PracticeFiles(Path folder) {
    /** Files owned by the learning profile. */
    private static final List<String> NAMES = List.of("italian.progress", "tactics.progress", "endings.progress",
            "personal.progress", "personal.tasks", "lessons.progress");

    /**
     * Returns only regular local files without following links.
     * @return existing profile files
     * @throws IOException if a path has been replaced by a link or directory
     */
    private List<Path> files() throws IOException {
        var result = new ArrayList<Path>();
        for (var name : NAMES) {
            var path = folder.resolve(name);
            if (!Files.notExists(path, LinkOption.NOFOLLOW_LINKS)) {
                if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
                    throw new IOException("Unerwarteter Dateityp im Lernprofil.");
                }
                result.add(path);
            }
        }
        return result;
    }

    /**
     * Makes a private copy under a unique name. No existing file is replaced.
     * @param destination user-selected local parent
     * @return verified directory
     * @throws IOException on missing data, copy or verification failure
     */
    Path backup(Path destination) throws IOException {
        var sources = files();
        if (sources.isEmpty()) {
            throw new IOException("Noch kein Profil vorhanden.");
        }
        var target = Files.createTempDirectory(destination, "NChess-private-");
        try {
            for (var path : sources) {
                var copy = Files.copy(path, target.resolve(path.getFileName()), LinkOption.NOFOLLOW_LINKS);
                if (!Files.isRegularFile(copy, LinkOption.NOFOLLOW_LINKS) || Files.mismatch(path, copy) != -1) {
                    throw new IOException("Sicherung unvollständig.");
                }
            }
            return target;
        } catch (IOException failure) {
            for (var path : sources) {
                Files.deleteIfExists(target.resolve(path.getFileName()));
            }
            Files.deleteIfExists(target);
            throw failure;
        }
    }

    /**
     * Deletes only the known profile after explicit confirmation.
     * @throws IOException on a failed deletion
     */
    void delete() throws IOException {
        for (var path : files()) {
            Files.delete(path);
        }
    }

    /**
     * Loads private and built-in exercises with independent profiles.
     * @return display rows with their own progress store
     * @throws IOException on invalid resources or a damaged profile
     */
    List<Row> rows() throws IOException {
        var result = new ArrayList<Row>();
        var italian = new TrainingSession(TrainingCard.italian(), folder.resolve("italian.progress"));
        for (var card : TrainingCard.italian()) {
            result.add(new Row("Italienisch", italian, card));
        }
        for (var deck : List.of("tactics", "endings", "personal")) {
            var entries = deck.equals("personal") ? PersonalReview.exercises(PersonalReview.load(folder.resolve("personal.tasks")))
                    : Exercise.load(deck);
            if (!entries.isEmpty()) {
                var session = new TrainingSession(entries.stream().map(Exercise::card).toList(), folder.resolve(deck + ".progress"));
                for (var exercise : entries) {
                    result.add(new Row(exercise.toString(), session, exercise.card()));
                }
            }
        }
        return List.copyOf(result);
    }

    /**
     * Single selectable question.
     * @param title deck or motif
     * @param session local profile
     * @param card learning objective
     */
    record Row(String title, TrainingSession session, TrainingCard card) {
        @Override public String toString() {
            return title + " · " + (session.excluded(card) ? "Pausiert" : session.status(card))
                    + " · " + card.plan().goal();
        }
    }
}
