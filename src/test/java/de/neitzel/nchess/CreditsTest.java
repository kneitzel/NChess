package de.neitzel.nchess;

import java.io.IOException;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Covers the packaged catalogue without launching a browser or an engine. */
class CreditsTest {
    /**
     * All non-JDK originals are local, readable and covered by the generated documentation.
     * @throws IOException if packaged resources are unreadable
     */
    @Tag("ABOUT-03")
    @Tag("ABOUT-04")
    @Test
    void offlineDocuments() throws IOException {
        var credits = Credits.load();
        var notices = Credits.document("THIRD-PARTY-NOTICES.md");
        for (var entry : credits.entries()) {
            assertTrue(notices.contains("[" + entry.name() + "](" + entry.url() + ")"), entry.id());
            for (var file : entry.texts()) {
                if (!file.startsWith("legal/")) {
                    assertFalse(Credits.document(file).isBlank(), file);
                }
            }
        }
        assertEquals(java.nio.file.Files.readString(java.nio.file.Path.of("LICENSE.md")), Credits.document("LICENSE.md"));
        assertTrue(credits.documents().containsKey("licenses/openjfx-notices/gcc.md"));
        assertTrue(credits.documents().containsKey("legal/java.base/LICENSE"));
    }

    /**
     * The shareable report includes build facts and stays independent of private settings.
     * @throws IOException if packaged resources are unreadable
     */
    @Tag("ABOUT-05")
    @Test
    void shareableReport() throws IOException {
        var credits = Credits.load();
        var report = credits.systemInfo(true);
        assertTrue(report.contains(credits.version()));
        assertTrue(report.contains("Externe UCI-Engine"));
        assertTrue(report.contains("3.865 Stellungen"));
        assertTrue(report.contains("48a8c0e"));
        assertFalse(report.contains(System.getProperty("user.home")));
        assertFalse(report.contains(System.getProperty("java.home")));
        assertFalse(credits.systemInfo(false).contains("Externe"));
    }

    /** Embedded metadata cannot launch custom handlers or load documents from other folders. */
    @Test
    void rejectInvalidData() {
        for (String url : List.of("file:///tmp", "javascript:void(0)", "http://example.org", "https://a@b.org")) {
            assertThrows(IOException.class, () -> Credits.Entry.parse(
                    "x\tApplication\tDemo\t1\t" + url + "\tMIT\tLICENSE.md\t-\tDemo\tDemo\t-"));
        }
        assertThrows(IOException.class, () -> Credits.Entry.parse("x\ty"));
        assertThrows(IOException.class, () -> Credits.document("legal/../release"));
    }
}
