package de.neitzel.nchess;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import de.neitzel.chess.Position;
import de.neitzel.chess.study.GameDocument;
import de.neitzel.chess.study.GameDocuments;
import de.neitzel.chess.study.Pgn;
import de.neitzel.chess.study.VariationTree;

/**
 * An explicitly authorized, player-initiated PGN page without a persistent login.
 * @param data application directory
 * @param clock clock for shared request backoff
 * @param transport production HTTPS or synthetic test responses
 */
record LichessImport(Path data, Clock clock, Transport transport) {
    /** Reject oversized responses without archiving a truncated page. */
    private static final int LIMIT = 4 * 1024 * 1024;

    /**
     * A single UTC page. Day windows may be narrowed to one hour.
     * @param user user's own public identifier
     * @param day UTC calendar date
     * @param hour UTC hour, or -1 for a day
     */
    record Page(String user, LocalDate day, int hour) {
        /** Restricts the only variable path segment. */
        Page {
            if (!user.matches("[A-Za-z0-9_-]{2,30}") || hour < -1 || hour > 23 || day == null || day.getYear() < 2008) {
                throw new IllegalArgumentException("Nutzername und UTC-Datum prüfen.");
            }
        }

        /**
         * Constructs a fixed-origin export with no secrets or optional analysis.
         * @return request destination
         */
        URI uri() {
            long since = day.atTime(Math.max(hour, 0), 0).toInstant(ZoneOffset.UTC).toEpochMilli();
            long until = since + Duration.ofHours(hour < 0 ? 24 : 1).toMillis() - 1;
            return URI.create("https://lichess.org/api/games/user/" + user + "?since=" + since + "&until=" + until
                    + "&max=101&perfType=bullet,blitz,rapid,classical,correspondence&finished=true&ongoing=false"
                    + "&moves=true&tags=true&clocks=false&evals=false&opening=false&literate=false");
        }
    }

    /** Source of one response. */
    @FunctionalInterface
    interface Transport {
        /**
         * Requests one page and never follows a redirect.
         * @param uri validated request
         * @return response owned by the caller
         * @throws IOException on network failure
         * @throws InterruptedException on cancellation
         */
        Response get(URI uri) throws IOException, InterruptedException;
    }

    /**
     * Stream and metadata needed by the importer.
     * @param status HTTP status
     * @param retry optional retry header
     * @param body response stream
     * @param owner transport resources
     */
    record Response(int status, String retry, InputStream body, Runnable owner) implements AutoCloseable {
        @Override public void close() throws IOException {
            try {
                body.close();
            } finally {
                owner.run();
            }
        }
    }

    /**
     * Bounds connection and response times, including a stalled body.
     * @param uri validated page destination
     * @return stream with a hard close deadline
     * @throws IOException on network failure
     * @throws InterruptedException on interruption
     */
    static Response request(URI uri) throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(30))
                .header("User-Agent", "NChess (https://nchess.neitzel.de/)")
                .header("Accept", "application/x-chess-pgn").GET().build();
        var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NEVER).build();
        try {
            var response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
            var timer = Thread.startVirtualThread(() -> {
                try {
                    Thread.sleep(Duration.ofSeconds(30));
                    response.body().close();
                } catch (InterruptedException stopped) {
                    Thread.currentThread().interrupt();
                } catch (IOException ignored) {
                    // The reader will reject the failed page.
                }
            });
            return new Response(response.statusCode(), response.headers().firstValue("Retry-After").orElse(""),
                    response.body(), () -> {
                        timer.interrupt();
                        client.shutdownNow();
                    });
        } catch (IOException | InterruptedException failure) {
            client.shutdownNow();
            throw failure;
        }
    }

    /**
     * Respects both forms of Retry-After with a minimum one-minute pause.
     * @param value server header
     * @return earliest next request
     */
    private Instant resume(String value) {
        var now = clock.instant();
        var minimum = now.plusSeconds(60);
        try {
            var requested = value.matches("[0-9]+") ? now.plusSeconds(Long.parseLong(value))
                    : ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant();
            return requested.isAfter(minimum) ? requested : minimum;
        } catch (RuntimeException invalid) {
            return minimum;
        }
    }

    /**
     * Serializes requests across all windows, even after cancellation.
     * @param page selected interval
     * @param allowed explicit consent for this page only
     * @param stop cancellation request
     * @return sanitized status without identifiers
     * @throws IOException on response or local file failure
     * @throws InterruptedException on cancellation
     */
    String fetch(Page page, boolean allowed, BooleanSupplier stop) throws IOException, InterruptedException {
        if (!allowed) {
            return "Kein Abruf.";
        }
        synchronized (LichessImport.class) {
            check(stop);
            Files.createDirectories(data);
            var delay = data.resolve("lichess.retry");
            if (Files.exists(delay) && clock.instant().isBefore(Instant.parse(Files.readString(delay)))) {
                return "Wartefrist bis " + Files.readString(delay) + " (UTC).";
            }
            byte[] bytes;
            try (var response = transport.get(page.uri())) {
                if (response.status() == 429 || response.status() == 503) {
                    var next = resume(response.retry());
                    Files.writeString(delay, next.toString());
                    return "Bitte frühestens " + next + " (UTC) erneut anfordern.";
                }
                if (response.status() != 200) {
                    throw new IOException("Abruf abgelehnt.");
                }
                bytes = response.body().readNBytes(LIMIT + 1);
            }
            check(stop);
            if (bytes.length > LIMIT) {
                throw new IOException("Zu große Antwort.");
            }
            var input = new String(bytes, StandardCharsets.UTF_8).strip();
            if (!input.isEmpty() && !input.matches("(?s).*\\s(1-0|0-1|1/2-1/2|\\*)$")) {
                throw new IOException("Unvollständige Seite.");
            }
            var games = Pgn.parse(input);
            if (games.size() > 100) {
                return "Mehr als 100 Partien. Bitte eine einzelne UTC-Stunde oder eine lokale PGN wählen.";
            }
            var accepted = new ArrayList<GameDocument>();
            for (var game : games) {
                check(stop);
                sanitize(game, page.user()).ifPresent(accepted::add);
            }
            int added = 0;
            for (var game : accepted) {
                check(stop);
                if (insert(game)) {
                    added++;
                }
            }
            return added + " neu im Archiv, " + (accepted.size() - added) + " bereits vorhanden, "
                    + (games.size() - accepted.size()) + " ausgeschlossen.";
        }
    }

    /**
     * Discards remote names, text, variations and annotations. Rejects nonstandard or unfinished games.
     * @param source validated PGN
     * @param user requested player
     * @return private main line with a stable source-scoped identity
     */
    private static Optional<GameDocument> sanitize(VariationTree source, String user) {
        var tags = source.tags();
        var site = tags.getOrDefault("Site", "");
        var score = tags.getOrDefault("Result", "*");
        var node = source.node(VariationTree.ROOT);
        if (!site.matches("https://lichess[.]org/[a-zA-Z0-9]{8}") || node.children().isEmpty()
                || !node.position().equals(Position.initial()) || !tags.getOrDefault("Variant", "Standard").equals("Standard")
                || !Set.of("1-0", "0-1", "1/2-1/2").contains(score)
                || !(user.equalsIgnoreCase(tags.get("White")) || user.equalsIgnoreCase(tags.get("Black")))) {
            return Optional.empty();
        }
        var tree = new VariationTree(Position.initial());
        long parent = VariationTree.ROOT;
        while (!node.children().isEmpty()) {
            node = source.node(node.children().getFirst());
            parent = tree.append(parent, node.move().orElseThrow()).id();
        }
        tree.setTags(Map.of("Event", "Lichess", "Result", score,
                "White", user.equalsIgnoreCase(tags.get("White")) ? "Eigene Seite" : "Gegenseite",
                "Black", user.equalsIgnoreCase(tags.get("Black")) ? "Eigene Seite" : "Gegenseite"));
        var id = UUID.nameUUIDFromBytes(site.getBytes(StandardCharsets.US_ASCII));
        return Optional.of(new GameDocument(id, tree, 0, Optional.empty(), Map.of()));
    }

    /**
     * Inserts only new files. Repeated pages retain all local edits.
     * @param game sanitized record
     * @return whether the document was added
     * @throws IOException on an unsuccessful write
     */
    private boolean insert(GameDocument game) throws IOException {
        var folder = Files.createDirectories(data.resolve("archive"));
        var target = folder.resolve(game.id() + GameDocuments.EXTENSION);
        var pending = Files.createTempFile(folder, "page-", ".pending");
        try {
            GameDocuments.write(pending, game);
            Files.move(pending, target);
            return true;
        } catch (FileAlreadyExistsException duplicate) {
            return false;
        } finally {
            Files.deleteIfExists(pending);
        }
    }

    /**
     * Cancels at page and complete-document boundaries.
     * @param stop cancellation request
     * @throws InterruptedException if stopped
     */
    private static void check(BooleanSupplier stop) throws InterruptedException {
        if (stop.getAsBoolean() || Thread.currentThread().isInterrupted()) {
            throw new InterruptedException();
        }
    }
}
