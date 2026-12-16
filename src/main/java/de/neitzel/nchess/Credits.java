package de.neitzel.nchess;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/**
 * Offline credits, independent of user data and network services.
 * @param version Maven version of this application
 * @param entries reviewed rows in presentation order
 */
record Credits(String version, List<Entry> entries) {

    /**
     * One bilingual catalogue row. The documentation generator uses the English column.
     * @param id stable key
     * @param group component scope
     * @param name display name
     * @param version reviewed version or a dash
     * @param url public project or source link
     * @param license applicable terms
     * @param texts packaged license paths
     * @param artifacts Maven coordinates
     * @param description German explanation
     */
    record Entry(String id, String group, String name, String version, URI url, String license,
                 List<String> texts, List<String> artifacts, String description) {

        /**
         * Parses one row without allowing local files or custom protocol handlers as links.
         * @param line tab-delimited data
         * @return reviewed entry
         * @throws IOException if a field is invalid
         */
        static Entry parse(String line) throws IOException {
            var fields = line.split("\t", -1);
            if (fields.length != 11 || java.util.Arrays.stream(fields).anyMatch(String::isBlank)) {
                throw new IOException("Unvollständige Quellenangabe");
            }
            try {
                URI link = URI.create(fields[4]);
                if (!"https".equals(link.getScheme()) || link.getHost() == null || link.getUserInfo() != null) {
                    throw new IOException("Ungültiger Projektlink");
                }
                return new Entry(fields[0], fields[1], fields[2], fields[3], link, fields[5],
                        items(fields[6]), items(fields[7]), fields[9]);
            } catch (IllegalArgumentException invalid) {
                throw new IOException("Ungültiger Projektlink", invalid);
            }
        }

        /**
         * Reads an optional list column.
         * @param field comma-separated values or a dash
         * @return immutable values
         */
        private static List<String> items(String field) {
            return field.equals("-") ? List.of() : List.of(field.split(","));
        }
    }

    /**
     * Reads the packaged version and catalogue.
     * @return offline credits
     * @throws IOException on missing, inconsistent or empty data
     */
    static Credits load() throws IOException {
        var build = new Properties();
        build.load(new java.io.StringReader(resource("/nchess-build.properties")));
        var entries = new ArrayList<Entry>();
        for (String line : resource("credits.tsv").lines().skip(1).toList()) {
            entries.add(Entry.parse(line));
        }
        String version = build.getProperty("version", "");
        if (version.isBlank() || version.contains("$") || entries.isEmpty()
                || entries.stream().map(Entry::id).distinct().count() != entries.size()) {
            throw new IOException("Ungültige Versions- oder Quellenangabe");
        }
        return new Credits(version, List.copyOf(entries));
    }

    /**
     * Looks up a well-known project.
     * @param id catalogue key
     * @return matching entry
     */
    Entry entry(String id) {
        return entries.stream().filter(row -> row.id().equals(id)).findFirst().orElseThrow();
    }

    /**
     * Reads UTF-8 bytes from the application class path.
     * @param path resource location
     * @return unabridged text
     * @throws IOException if missing or unreadable
     */
    private static String resource(String path) throws IOException {
        try (var stream = Credits.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new IOException("Fehlender Text " + path);
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /**
     * Lists local texts by path, retaining the first display label for a shared license.
     * @return catalogue and additional module notices
     * @throws IOException if the runtime directory cannot be listed
     */
    Map<String, String> documents() throws IOException {
        var files = new LinkedHashMap<String, String>();
        for (var entry : entries) {
            for (String file : entry.texts()) {
                files.putIfAbsent(file, entry.name() + " · " + (file.startsWith("legal/") || entry.texts().size() > 1
                        ? file.substring(file.lastIndexOf('/') + 1) : entry.license()));
            }
        }
        files.put("THIRD-PARTY-NOTICES.md", "Alle Hinweise und Quellen (Englisch)");
        var home = Path.of(System.getProperty("java.home"));
        var legal = home.resolve("legal");
        if (Files.isDirectory(legal)) {
            try (var paths = Files.walk(legal)) {
                for (var path : paths.filter(Files::isRegularFile).sorted().toList()) {
                    String key = home.relativize(path).toString().replace('\\', '/');
                    files.putIfAbsent(key, "Java · " + key.substring("legal/".length()));
                }
            }
        }
        return files;
    }

    /**
     * Keeps the application notices separate from the actual JVM module notices.
     * @param key local catalogue or runtime path
     * @return complete original text
     * @throws IOException if the selected document cannot be read safely
     */
    static String document(String key) throws IOException {
        if (key.contains("..") || key.contains("\\") || key.startsWith("/")) {
            throw new IOException("Ungültiger Lizenzpfad");
        }
        if (key.startsWith("legal/")) {
            var base = Path.of(System.getProperty("java.home"), "legal").toRealPath();
            var file = base.resolve(key.substring(6)).toRealPath();
            if (!file.startsWith(base) || !Files.isRegularFile(file)) {
                throw new IOException("Ungültiger Laufzeitpfad");
            }
            return Files.readString(file);
        }
        // The chess libraries ship their own META-INF/LICENSE.md on the same class path.
        var location = Credits.class.getProtectionDomain().getCodeSource().getLocation();
        try (var own = new java.net.URLClassLoader(new java.net.URL[] {location}, null);
             var stream = own.getResourceAsStream("META-INF/" + key)) {
            if (stream == null) {
                throw new IOException("Fehlender Text " + key);
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /**
     * Produces a path-free report without invoking an engine or disclosing its options.
     * @param external whether the user selected an external analysis engine
     * @return the same text displayed and copied by the dialog
     */
    String systemInfo(boolean external) {
        var dictionary = LocalBook.Bundled.NAMES.book();
        String openings = dictionary.map(book -> String.format(Locale.GERMANY, "%,d Stellungen · %s",
                book.size(), book.metadata().version())).orElse("nicht verfügbar");
        return String.join("\n", "NChess " + version,
                "NeitzelLib " + entry("library").version(),
                "Java " + Runtime.version() + " · " + System.getProperty("java.vendor"),
                "JavaFX " + System.getProperty("javafx.runtime.version", entry("openjfx").version()),
                System.getProperty("os.name") + " " + System.getProperty("os.version")
                        + " · " + System.getProperty("os.arch"),
                "", "Spielgegner · " + AnalysisViewModel.ENGINE,
                "Analyse · " + (external ? "Externe UCI-Engine ausgewählt" : AnalysisViewModel.ENGINE),
                "Eröffnungsverzeichnis · " + openings);
    }
}
