package de.neitzel.nchess;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import javafx.application.Platform;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.stage.Stage;
import javafx.stage.Window;

/** Test-only agent for the runtime inside a packaged desktop image. */
public final class NoticeProbe {
    /** Entry point only. */
    private NoticeProbe() { }

    /**
     * Waits for the normal launcher to show its stage before checking the actual runtime.
     * @param argument destination for the selected key
     */
    public static void premain(String argument) {
        Thread.ofPlatform().daemon().start(() -> {
            try {
                for (int i = 0; i < 150; i++) {
                    Thread.sleep(100);
                    var task = new FutureTask<>(() -> inspect(Path.of(argument)));
                    try {
                        Platform.runLater(task);
                    } catch (IllegalStateException starting) {
                        continue;
                    }
                    if (task.get(10, TimeUnit.SECONDS)) {
                        return;
                    }
                }
                throw new AssertionError("Desktop did not start");
            } catch (Throwable failure) {
                failure.printStackTrace();
                System.exit(1);
            }
        });
    }

    /**
     * Compares a discovered original to the full read-only text.
     * @param result new output file for the key
     * @return whether the main window was ready
     * @throws Exception if the runtime lacks a usable notice
     */
    // verifies: ABOUT-04/J
    private static boolean inspect(Path result) throws Exception {
        var owner = Window.getWindows().stream().filter(w -> w.getScene().getRoot() instanceof MainView)
                .findFirst().orElse(null);
        if (owner == null) {
            return false;
        }
        var home = Path.of(System.getProperty("java.home"));
        var listed = Credits.load().entries().stream().flatMap(e -> e.texts().stream()).collect(Collectors.toSet());
        try (var files = Files.walk(home.resolve("legal"))) {
            var path = files.filter(Files::isRegularFile).filter(Files::isReadable)
                    .filter(p -> p.toString().endsWith(".md")).sorted()
                    .min(java.util.Comparator.comparing(p -> listed.contains(home.relativize(p).toString()))).orElseThrow();
            var key = home.relativize(path).toString().replace('\\', '/');
            var window = new AboutWindow((Stage) owner, () -> AppSettings.DEFAULT, () -> null, url -> {
                throw new AssertionError("Unexpected browser request");
            });
            window.show();
            var tabs = (TabPane) window.getScene().lookup(".tab-pane");
            tabs.getSelectionModel().select(2);
            var selector = (ComboBox<?>) window.getScene().lookup("#license-selector");
            var viewer = (TextArea) window.getScene().lookup("#license-text");
            String expected = Files.readString(path).replace("\r\n", "\n");
            if (expected.isBlank() || key.equals(selector.getValue()) || expected.equals(viewer.getText())) {
                throw new AssertionError("Need distinct original");
            }
            selector.getSelectionModel().select(selector.getItems().indexOf(key));
            if (!key.equals(selector.getValue()) || viewer.isEditable() || !expected.equals(viewer.getText())) {
                throw new AssertionError("Mismatch " + key);
            }
            Files.writeString(result, key + "\n");
            window.close();
            ((Stage) owner).close();
            return true;
        }
    }
}
