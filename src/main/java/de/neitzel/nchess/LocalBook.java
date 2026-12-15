package de.neitzel.nchess;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;

import de.neitzel.chess.Position;
import de.neitzel.chess.opening.BookPlayer;
import de.neitzel.chess.opening.OpeningBook;
import de.neitzel.chess.opening.OpeningBookFiles;
import de.neitzel.chess.opening.TeachingOpenings;
import de.neitzel.chess.study.Pgn;
import de.neitzel.chess.study.VariationTree;

/** Selection shared by play and study. Loading and validation run on workers. */
final class LocalBook {
    /** Digest of the checked-in names-only resource, independent of user data. */
    private static final String NAMES_SHA = "8e2a9bc0c7f525f3841746ab4c2d9eaa20a3639cbac8ec842c1c3aa68b01e05c";

    /** Selected file, never written by the loader. */
    private final Path path;
    /** Expected SHA-256, empty for an unpinned legacy setting. */
    private final String checksum;
    /** One immutable result per selection, including failures until an explicit retry. */
    private BookPlayer.Source cached;

    /**
     * Describes a configured version without reading the file on the UI thread.
     *
     * @param path local PGN or book file
     * @param checksum expected SHA-256 or blank to establish a new pin
     * @throws IllegalArgumentException on a malformed digest
     */
    LocalBook(Path path, String checksum) {
        this.path = path;
        this.checksum = checksum.strip().toLowerCase(Locale.ROOT);
        if (!this.checksum.isEmpty() && !this.checksum.matches("[0-9a-f]{64}")) {
            throw new IllegalArgumentException("SHA-256 muss aus 64 Hexadezimalzeichen bestehen.");
        }
    }

    /**
     * Returns the file selected by the user.
     * @return input path
     */
    Path path() {
        return path;
    }

    /**
     * Returns the expected digest, if pinned.
     * @return lowercase hexadecimal or empty
     */
    String checksum() {
        return checksum;
    }

    /**
     * Checks the saved selection before publishing new settings. A second digest during
     * decoding prevents a replacement between validation and parsing going unnoticed.
     *
     * @param previous currently active version, reusable if unchanged
     * @return a successfully loaded, pinned selection
     * @throws IOException for an unreadable or invalid package
     */
    LocalBook prepare(Optional<LocalBook> previous) throws IOException {
        if (!Files.isRegularFile(path)) {
            throw new IOException("Keine Buchdatei");
        }
        var digest = digest();
        try (var stream = new DigestInputStream(Files.newInputStream(path), digest)) {
            stream.transferTo(OutputStream.nullOutputStream());
        }
        String actual = verify(digest, checksum);
        var candidate = new LocalBook(path, actual);
        if (previous.isPresent() && candidate.equals(previous.get()) && previous.get().loaded()) {
            return previous.get();
        }
        var result = candidate.source();
        if (result.book().isEmpty()) {
            throw new IOException(result.error().orElseThrow());
        }
        return candidate;
    }

    /**
     * Checks whether a successful version can be reused.
     * @return whether the cached source is usable
     */
    private synchronized boolean loaded() {
        return cached != null && cached.book().isPresent();
    }

    /**
     * Loads a single version lazily after restart or during preparation.
     * @return the shared book or a safe diagnostic without PGN details
     */
    synchronized BookPlayer.Source source() {
        if (cached == null) {
            try {
                cached = Files.isRegularFile(path)
                        ? success(decode(Files.newInputStream(path), checksum, pgn()))
                        : failure("Die gewählte Buchdatei fehlt.");
            } catch (IOException | RuntimeException invalid) {
                cached = failure("Buch oder PGN nicht verfügbar. Datei, Format und SHA-256 prüfen.");
            }
        }
        return cached;
    }

    /**
     * Describes the actual source and selection alongside observations.
     * @param metadata statistics origin and version supplied by the decoder
     * @return source description without exposing the full local directory
     */
    String description(OpeningBook.Metadata metadata) {
        if (pgn()) {
            return "Lokale PGN · " + path.getFileName() + "\n" + metadata.version();
        }
        return "Buch · " + path.getFileName() + "\nQuelle · " + metadata.statisticsSource()
                + "\nAuswahl laut Buch · " + metadata.version();
    }

    /**
     * Selects the PGN importer by file extension.
     * @return whether the input consists of games
     */
    private boolean pgn() {
        return path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".pgn");
    }

    /** Lazily initialized, independent offline resources. */
    static final class Bundled {
        /** English names, never used as move statistics. */
        static final BookPlayer.Source NAMES = names();
        /** Synthetic counts used exclusively as a teaching example. */
        static final BookPlayer.Source EXAMPLES = examples();

        /** Utility class. */
        private Bundled() {
        }

        /**
         * Verifies the pinned dictionary.
         * @return available names or diagnostic
         */
        private static BookPlayer.Source names() {
            try {
                return success(decode(LocalBook.class.getResourceAsStream("opening-names.book"), NAMES_SHA, false));
            } catch (IOException | RuntimeException invalid) {
                return failure("Eröffnungslexikon nicht verfügbar.");
            }
        }

        /**
         * Replays the small synthetic corpus once.
         * @return available sample or diagnostic
         */
        private static BookPlayer.Source examples() {
            try {
                return success(TeachingOpenings.build());
            } catch (IOException invalid) {
                return failure("Lehrbeispiele nicht verfügbar.");
            }
        }
    }

    /**
     * Decodes the file and verifies the bytes consumed by the parser.
     *
     * @param input input owned and closed by this method
     * @param checksum optional expected digest
     * @param pgn whether to aggregate the main lines of completed standard games
     * @return full immutable snapshot
     * @throws IOException on invalid input, digest mismatch or missing observations and names
     */
    private static OpeningBook decode(InputStream input, String checksum, boolean pgn) throws IOException {
        if (input == null) {
            throw new IOException("Fehlende Buchdatei");
        }
        var digest = digest();
        try (var reader = new InputStreamReader(new DigestInputStream(input, digest), StandardCharsets.UTF_8.newDecoder())) {
            OpeningBook book;
            if (pgn) {
                var builder = new OpeningBook.Builder(new OpeningBook.Metadata(
                        "Partien mit Ergebnis ab Grundstellung · erste 12 Halbzüge", URI.create("urn:nchess:local-pgn")), 12);
                Pgn.readGames(reader, tree -> {
                    if (tree.node(VariationTree.ROOT).position().equals(Position.initial())) {
                        builder.addGame(tree);
                    }
                });
                book = builder.build();
            } else {
                book = OpeningBookFiles.read(reader);
            }
            verify(digest, checksum);
            if (book.size() == 0) {
                throw new IOException("Keine verwertbaren Buchdaten");
            }
            return book;
        }
    }

    /**
     * Constructs a fresh SHA-256 accumulator.
     * @return digest required by the Java runtime
     */
    private static MessageDigest digest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException missing) {
            throw new IllegalStateException(missing);
        }
    }

    /**
     * Checks a completed digest against an optional pin.
     * @param digest accumulator for the complete file
     * @param expected lowercase hex or empty
     * @return actual SHA-256 in hexadecimal
     * @throws IOException if the selected version has changed
     */
    private static String verify(MessageDigest digest, String expected) throws IOException {
        String actual = HexFormat.of().formatHex(digest.digest());
        if (!expected.isEmpty() && !actual.equals(expected)) {
            throw new IOException("SHA-256 stimmt nicht überein. Quelle prüfen und für eine neue Version das Feld leeren.");
        }
        return actual;
    }

    /**
     * Publishes a fully parsed snapshot.
     * @param book validated index
     * @return available source
     */
    private static BookPlayer.Source success(OpeningBook book) {
        return new BookPlayer.Source(Optional.of(book), Optional.empty());
    }

    /**
     * Preserves a load failure for display and the normal engine fallback.
     * @param reason safe diagnostic
     * @return unavailable source
     */
    private static BookPlayer.Source failure(String reason) {
        return new BookPlayer.Source(Optional.empty(), Optional.of(reason));
    }

    /** {@inheritDoc} */
    @Override
    public boolean equals(Object other) {
        return other instanceof LocalBook book && path.equals(book.path) && checksum.equals(book.checksum);
    }

    /** {@inheritDoc} */
    @Override
    public int hashCode() {
        return java.util.Objects.hash(path, checksum);
    }
}
