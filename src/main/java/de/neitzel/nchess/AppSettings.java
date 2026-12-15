package de.neitzel.nchess;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;

import de.neitzel.chess.game.GameClock;
import de.neitzel.chessfx.BoardOrientation;

/**
 * Persisted application preferences and optional local engine/data configuration.
 *
 * @param level default playing strength
 * @param clock default time control
 * @param orientation preferred board side
 * @param theme board color theme
 * @param notation display initials for chess pieces
 * @param reducedMotion whether to suppress the moving piece preview
 * @param book locally built opening book
 * @param fathom local Syzygy probe executable
 * @param tables local Syzygy directory
 * @param external selected external UCI executable, empty for built-in
 * @param options configured external UCI option values
 */
record AppSettings(GameSetup.Level level, GameClock.Settings clock, BoardOrientation orientation, Theme theme,
                   PieceNotation notation, boolean reducedMotion,
                   Optional<LocalBook> book, Optional<Path> fathom, Optional<Path> tables, Optional<Path> external,
                   Map<String, String> options) {

    /** Initial defaults for a new workspace. */
    static final AppSettings DEFAULT = new AppSettings(GameSetup.Level.STANDARD, GameClock.Settings.UNTIMED,
            BoardOrientation.WHITE, Theme.SAGE, PieceNotation.INTERNATIONAL, false,
            Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
            Map.of());

    /** Freezes the configured option values with the other settings. */
    AppSettings {
        options = Map.copyOf(options);
    }

    /**
     * Reads saved preferences, using application defaults if the file does not exist.
     *
     * @param file preferences file
     * @return configured application settings
     * @throws IOException if existing data cannot be read or is invalid
     */
    static AppSettings load(Path file) throws IOException {
        if (Files.notExists(file)) {
            return DEFAULT;
        }
        try (var reader = Files.newBufferedReader(file)) {
            var fields = new Properties();
            fields.load(reader);
            if (!"1".equals(fields.getProperty("schema"))) {
                throw new IllegalArgumentException("Unbekannte Einstellungsversion");
            }
            var control = new GameClock.Settings(Duration.ofNanos(Long.parseLong(fields.getProperty("initial", "0"))),
                    Duration.ofNanos(Long.parseLong(fields.getProperty("increment", "0"))));
            var options = new LinkedHashMap<String, String>();
            for (String key : fields.stringPropertyNames()) {
                if (key.startsWith("option.")) {
                    options.put(key.substring("option.".length()), fields.getProperty(key));
                }
            }
            return new AppSettings(GameSetup.Level.valueOf(fields.getProperty("level")),
                    control, BoardOrientation.valueOf(fields.getProperty("orientation")),
                    Theme.valueOf(fields.getProperty("theme")),
                    PieceNotation.valueOf(fields.getProperty("notation", PieceNotation.INTERNATIONAL.name())),
                    switch (fields.getProperty("reducedMotion", "false")) {
                        case "true" -> true;
                        case "false" -> false;
                        default -> throw new IllegalArgumentException("Unbekannte Bewegungsoption");
                    }, path(fields.getProperty("book")).map(path ->
                            new LocalBook(path, fields.getProperty("book.sha256", ""))),
                    path(fields.getProperty("fathom")), path(fields.getProperty("tables")),
                    path(fields.getProperty("external")), options);
        } catch (IllegalArgumentException | ArithmeticException | NullPointerException malformed) {
            throw new IOException("Einstellungen konnten nicht gelesen werden", malformed);
        }
    }

    /**
     * Prepares a complete successor on a worker before any settings are saved.
     *
     * @param previous currently active version
     * @return the same preferences with a pinned, loaded book
     * @throws IOException if the book cannot be activated
     */
    AppSettings prepareBook(Optional<LocalBook> previous) throws IOException {
        if (book.isEmpty()) {
            return this;
        }
        return new AppSettings(level, clock, orientation, theme, notation, reducedMotion,
                Optional.of(book.get().prepare(previous)), fathom, tables, external, options);
    }

    /**
     * Saves preferences with an atomic replacement.
     *
     * @param file preferences file
     * @throws IOException if the file cannot be safely written
     */
    void save(Path file) throws IOException {
        var fields = new Properties();
        fields.setProperty("schema", "1");
        fields.setProperty("level", level.name());
        fields.setProperty("initial", Long.toString(clock.initial().toNanos()));
        fields.setProperty("increment", Long.toString(clock.increment().toNanos()));
        fields.setProperty("orientation", orientation.name());
        fields.setProperty("theme", theme.name());
        fields.setProperty("notation", notation.name());
        fields.setProperty("reducedMotion", Boolean.toString(reducedMotion));
        book.ifPresent(selection -> {
            fields.setProperty("book", selection.path().toString());
            fields.setProperty("book.sha256", selection.checksum());
        });
        fathom.ifPresent(path -> fields.setProperty("fathom", path.toString()));
        tables.ifPresent(path -> fields.setProperty("tables", path.toString()));
        external.ifPresent(path -> fields.setProperty("external", path.toString()));
        options.forEach((name, value) -> fields.setProperty("option." + name, value));
        Path absolute = file.toAbsolutePath();
        Files.createDirectories(absolute.getParent());
        Path pending = Files.createTempFile(absolute.getParent(), "settings-", ".pending");
        try {
            try (var writer = Files.newBufferedWriter(pending)) {
                fields.store(writer, "NChess local preferences");
            }
            Files.move(pending, absolute, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(pending);
        }
    }

    /**
     * Decodes an optional locally configured path.
     *
     * @param raw path text, which may be absent or blank
     * @return absolute path if configured
     */
    static Optional<Path> path(String raw) {
        return raw == null || raw.isBlank() ? Optional.empty() : Optional.of(Path.of(raw.strip()).toAbsolutePath());
    }

    /**
     * Reports whether the selected external engine is currently unusable.
     *
     * @return whether the executable is missing or cannot run
     */
    boolean missingEngine() {
        return external.filter(path -> !Files.isRegularFile(path) || !Files.isExecutable(path)).isPresent();
    }

    /** Available board themes. */
    enum Theme {
        /** Default warm and muted green. */
        SAGE("Salbei"),
        /** Higher-contrast blue and ivory. */
        BLUE("Blau"),
        /** Black outlines, light squares and deep navy squares. */
        CONTRAST("Hoher Kontrast");

        /** Visible localized theme name. */
        private final String label;

        /**
         * Creates a named preset.
         *
         * @param label visible theme name
         */
        Theme(String label) {
            this.label = label;
        }

        /**
         * Returns the display label.
         *
         * @return localized theme name
         */
        @Override
        public String toString() {
            return label;
        }
    }
}
