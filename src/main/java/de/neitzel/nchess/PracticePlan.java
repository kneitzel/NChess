package de.neitzel.nchess;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Properties;

/**
 * Calendar-based repetition of one learning objective.
 * @param data local progress properties
 * @param clock learner's calendar
 */
record PracticePlan(Properties data, Clock clock) {
    /** First outcome of a learning round. */
    enum Outcome {
        /** Matched independently. */
        FREE,
        /** Asked for a hint. */
        HELP,
        /** Did not match the reviewed objective. */
        MISS
    }

    /**
     * Records the first meaningful attempt. Replays before the due date do not advance a streak.
     * @param key stable decision identity
     * @param outcome first event for this round
     */
    void record(String key, Outcome outcome) {
        var today = LocalDate.now(clock);
        if (outcome == Outcome.FREE && due(key).isAfter(today)) {
            return;
        }
        int stage = outcome == Outcome.FREE ? Math.min(3, Integer.parseInt(data.getProperty(key + ".stage", "0")) + 1) : 0;
        int interval = switch (stage) {
            case 1 -> 3;
            case 2 -> 7;
            case 3 -> 21;
            default -> 1;
        };
        data.setProperty(key + ".stage", Integer.toString(stage));
        data.setProperty(key + ".due", today.plusDays(interval).toString());
        data.setProperty(key + ".outcome", outcome.name());
    }

    /**
     * Reads a calendar day. New tasks are immediately available.
     * @param key stable decision identity
     * @return next local review date
     */
    LocalDate due(String key) {
        return LocalDate.parse(data.getProperty(key + ".due", LocalDate.now(clock).toString()));
    }

    /**
     * Describes a stored attempt independently of translation-sensitive identifiers.
     * @param key stable decision identity
     * @return outcome and due date
     */
    String description(String key) {
        var raw = data.getProperty(key + ".outcome");
        if (raw == null) {
            return "Neu";
        }
        return switch (Outcome.valueOf(raw)) {
            case FREE -> "Frei gelöst";
            case HELP -> "Mit Hilfe";
            case MISS -> "Ziel verfehlt";
        } + " · " + due(key);
    }
}
