import de.neitzel.chess.opening.OpeningBook;
import de.neitzel.chess.opening.OpeningBookFiles;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;

/** Rebuilds the offline name resource from five verified CC0 tables. */
final class BuildOpeningNames {
    /** Audited lichess-org/chess-openings commit. */
    private static final String REVISION = "48a8c0e733facfdc9a3723fe882e51ec28014074";
    /** SHA-256 of a.tsv through e.tsv at the audited revision. */
    private static final List<String> DIGESTS = List.of(
            "3282e4c9155289a29224f9a85fba0decb46efa35c2fa5e39662d2ac48fb0f793",
            "2744a3890879bd9dce79093147fe5b6c3a9d9d42a3388af698e67b6829be1c48",
            "447bbd4b15d68067b150faf12bf66aa14b18582cf80d736aaa7c0081131806ef",
            "1cf4057a8aece94f27bb3f278ad410ee2844831a642364eeceaafa091dbcceda",
            "48c6f6645b031a5937c8386839debab0e2e48837251687ba1afb6369677f8546");

    /** Utility class. */
    private BuildOpeningNames() {
    }

    /**
     * Replays every line and writes names without observations.
     *
     * @param args directory with the original TSV files and destination book
     * @throws Exception on changed or malformed input or a write failure
     */
    public static void main(String[] args) throws Exception {
        var source = URI.create("https://github.com/lichess-org/chess-openings/tree/" + REVISION);
        var builder = new OpeningBook.Builder(new OpeningBook.Metadata("lichess-" + REVISION,
                URI.create("urn:nchess:names-only")), 12);
        for (int i = 0; i < DIGESTS.size(); i++) {
            var path = Path.of(args[0], (char) ('a' + i) + ".tsv");
            var bytes = Files.readAllBytes(path);
            var actual = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            if (!DIGESTS.get(i).equals(actual)) {
                throw new IllegalArgumentException("Unexpected source digest for " + path.getFileName());
            }
            OpeningBookFiles.addNames(new java.io.StringReader(new String(bytes, java.nio.charset.StandardCharsets.UTF_8)),
                    source, builder);
        }
        OpeningBookFiles.write(Path.of(args[1]), builder.build());
    }
}
