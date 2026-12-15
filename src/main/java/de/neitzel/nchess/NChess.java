package de.neitzel.nchess;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import javafx.util.Duration;

/** JavaFX application entry points for the Desktop launcher and runtime. */
public final class NChess {

    /** Maximum thinking time per computer turn inside the browser guest. */
    private static final java.time.Duration BROWSER_COMPUTER_TIME = java.time.Duration.ofSeconds(4);

    /** Entry-point class only. */
    private NChess() {
    }

    /**
     * Starts the desktop application on the JavaFX runtime.
     *
     * @param arguments application arguments
     */
    public static void main(String[] arguments) {
        Application.launch(Desktop.class, arguments);
    }

    /** Owns the main stage for the NChess session. */
    public static final class Desktop extends Application {

        /** Workspace retained for orderly shutdown of background work. */
        private GameViewModel model;
        /** Workspace with archive and recovery lifecycle. */
        private MainView view;
        /** Samples the monotonic model regularly for both display and flag adjudication. */
        private Timeline clockUpdates;

        /** Required public JavaFX entry constructor. */
        public Desktop() {
        }

        /**
         * Opens the main window and optionally validates the packaged application.
         *
         * @param stage main JavaFX stage
         * @throws IOException if an explicitly requested package check cannot use its test files
         */
        @Override
        public void start(Stage stage) throws IOException {
            model = getParameters().getNamed().containsKey("browser-viewport")
                    ? new GameViewModel(BROWSER_COMPUTER_TIME) : new GameViewModel();
            boolean smoke = getParameters().getRaw().contains("--smoke-test");
            Path data = Path.of(System.getProperty("nchess.dataDir",
                    Path.of(System.getProperty("user.home"), ".nchess").toString()));
            String preferencesError = "";
            if (!smoke) {
                try {
                    model.configure(AppSettings.load(data.resolve("settings.properties")));
                } catch (IOException invalid) {
                    preferencesError = invalid.getMessage();
                }
            }
            view = new MainView(model, data, !smoke, getHostServices()::showDocument);
            Image icon = new Image(NChess.class.getResource("NChess.png").toExternalForm());
            if (icon.isError() || icon.getWidth() != 256 || icon.getHeight() != 256) {
                throw new IOException("Invalid window icon", icon.getException());
            }
            stage.getIcons().setAll(icon);
            stage.setTitle("NChess von Konrad Neitzel");
            stage.setMinWidth(895);
            stage.setMinHeight(500);
            stage.setScene(new Scene(view, 1050, 710));
            stage.show();
            if (!preferencesError.isEmpty()) {
                var notice = new Alert(Alert.AlertType.WARNING, preferencesError);
                notice.initOwner(stage);
                notice.setHeaderText("NChess verwendet die Standardeinstellungen");
                notice.show();
            }
            clockUpdates = new Timeline(new KeyFrame(Duration.millis(150), event -> model.sampleClocks()));
            clockUpdates.setCycleCount(Timeline.INDEFINITE);
            clockUpdates.play();
            if (smoke) {
                if (!stage.isShowing() || !stage.getIcons().contains(icon)
                        || icon.getPixelReader().getArgb(64, 202) != 0xffffbb55) {
                    throw new IOException("Window icon check failed");
                }
                String result = DesktopChecks.run(view, model);
                String output = getParameters().getNamed().get("smoke-result");
                if (output != null) {
                    Files.writeString(Path.of(output), result + System.lineSeparator(), StandardOpenOption.CREATE_NEW,
                            StandardOpenOption.WRITE);
                }
                System.out.println(result);
                Platform.exit();
            }
        }

        /** Cancels any search left running when the workspace closes. */
        @Override
        public void stop() {
            if (clockUpdates != null) {
                clockUpdates.stop();
            }
            if (model != null) {
                model.stopWorker();
            }
            if (view != null) {
                view.close();
            }
        }
    }
}
