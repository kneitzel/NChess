package de.neitzel.nchess;

import java.io.IOException;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.image.ImageView;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/** Non-modal project information. Only explicit clicks leave the application. */
final class AboutWindow extends Stage {
    /** Settings read on explicit refresh only. */
    private final Supplier<AppSettings> settings;
    /** Local engine evidence excluded from clipboard text. */
    private final Supplier<AnalysisViewModel.Finding> finding;
    /** The same visible public snapshot is used for copying. */
    private final Label info = text("");
    /** Private hint has no path into the copy handler. */
    private final Label hint = text("");
    /** Live game warning, independent of the report snapshot. */
    private final Label warning = new Label("Die Schachuhr läuft während der Anzeige dieses Fensters weiter.");

    /** Ordered catalogue shared with the English notices. */
    private final Credits credits;
    /** Browser action supplied by the JavaFX application. */
    private final Consumer<String> browse;
    /** Navigation shared by the links and the tab strip. */
    private final TabPane tabs = new TabPane();
    /** Human-readable captions for each packaged text. */
    private final Map<String, String> documents;
    /** Selects a license by its local path. */
    private final ComboBox<String> selector = new ComboBox<>();
    /** Feedback for clipboard and external navigation. */
    private final Label status = new Label();

    /**
     * Creates an owned window that leaves the live game accessible.
     * @param owner main stage
     * @param settings active configuration
     * @param finding engine evidence for the current position, if any
     * @param browse explicit external navigation
     * @throws IOException if the packaged catalogue is missing
     */
    AboutWindow(Stage owner, Supplier<AppSettings> settings, Supplier<AnalysisViewModel.Finding> finding,
                Consumer<String> browse) throws IOException {
        initOwner(owner);
        setTitle("Über NChess");
        getIcons().setAll(owner.getIcons());
        this.browse = browse;
        this.settings = settings;
        this.finding = finding;
        credits = Credits.load();
        documents = credits.documents();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().addAll(new Tab("Über NChess", overview()), new Tab("Danksagungen", thanks()),
                new Tab("Lizenzen", licenses()), new Tab("Systeminformationen", system()));
        var close = new Button("Schließen");
        close.setOnAction(event -> close());
        var footer = new HBox(12, status, close);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.setPadding(new Insets(10, 18, 12, 18));
        warning.setId("clock-warning");
        warning.setVisible(false);
        warning.managedProperty().bind(warning.visibleProperty());
        warning.setPadding(new Insets(8, 18, 8, 18));
        var root = new BorderPane(tabs, warning, null, footer, null);
        root.setId("about-window");
        root.getStylesheets().add(AboutWindow.class.getResource("nchess.css").toExternalForm());
        var scene = new Scene(root, 710, 530);
        scene.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                close();
            }
        });
        setScene(scene);
        setMinWidth(520);
        setMinHeight(350);
    }

    /**
     * Summarizes the project and its publishing terms.
     * @return scrollable overview
     */
    private ScrollPane overview() {
        var logo = new ImageView(getIcons().getFirst());
        logo.setFitWidth(92);
        logo.setPreserveRatio(true);
        var name = new Label("NChess");
        name.getStyleClass().add("about-title");
        var heading = new VBox(4, name, text("von Konrad Neitzel  ·  Version " + credits.version()));
        heading.setAlignment(Pos.CENTER_LEFT);
        var banner = new HBox(20, logo, heading);
        banner.setAlignment(Pos.CENTER_LEFT);
        banner.getStyleClass().add("about-banner");
        var links = new FlowPane(16, 5, link("Webseite", "https://nchess.neitzel.de/"),
                project("Schachkurs", "course"), project("Quellcode auf GitHub", "code"));
        var content = new VBox(15, banner, text("Spiele Schach zu zweit oder gegen den Computer. "
                + "Analysiere eigene Partien, erkunde Eröffnungen und trainiere Taktik und Endspiele offline."),
                links, new Separator(), title("Eigene Inhalte"),
                licenseLink("Software und technische Dokumentation", credits.entry("code")),
                licenseLink("Lehrmaterial und Springer-Symbol", credits.entry("course")),
                text("Für Beiträge anderer Projekte gelten die jeweiligen Bedingungen unter Danksagungen. "
                        + "Externe Links öffnen sich erst nach einem Klick im Browser."));
        return scroll(content);
    }

    /**
     * Groups the people and projects by how their work is used.
     * @return scrollable German acknowledgements
     */
    private ScrollPane thanks() {
        var content = new VBox(9, text("Vielen Dank an alle, die NChess mit ihrer Arbeit unterstützen."));
        var groups = Map.of("Application", "Bibliotheken und Eröffnungsdaten", "Runtime", "Laufzeit und Grafik",
                "Development", "Entwicklung und Tests", "Optional", "Optionale Dienste");
        String current = "";
        for (var entry : credits.entries()) {
            if (entry.group().equals("Project")) {
                continue;
            }
            if (!current.equals(entry.group())) {
                current = entry.group();
                content.getChildren().add(title(groups.get(current)));
            }
            var header = new FlowPane(12, 2, project(entry.name(), entry.id()));
            if (!entry.version().equals("–")) {
                header.getChildren().add(new Label(entry.version()));
            }
            if (!entry.texts().isEmpty()) {
                header.getChildren().add(licenseLink("", entry));
            } else if (entry.license().equals("Lichess (API)")) {
                header.getChildren().add(link("Nutzungsbedingungen", "https://lichess.org/terms-of-service"));
            } else {
                header.getChildren().add(new Label(entry.license()));
            }
            content.getChildren().addAll(header, text(entry.description()), new Separator());
        }
        content.getChildren().add(link("Datenschutz bei Lichess", "https://lichess.org/privacy"));
        return scroll(content);
    }

    /**
     * Offers complete local originals including individual runtime notices.
     * @return document selector and viewer
     */
    private VBox licenses() {
        selector.setId("license-selector");
        selector.setMaxWidth(Double.MAX_VALUE);
        selector.setAccessibleText("Lizenz oder Hinweis auswählen");
        selector.getItems().setAll(documents.keySet());
        selector.setConverter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(String key) {
                return documents.getOrDefault(key, "");
            }

            @Override
            public String fromString(String value) {
                throw new UnsupportedOperationException();
            }
        });
        var body = new TextArea();
        body.setId("license-text");
        body.setEditable(false);
        body.setWrapText(true);
        VBox.setVgrow(body, Priority.ALWAYS);
        selector.valueProperty().addListener((observable, old, selected) -> {
            try {
                body.setText(Credits.document(selected));
                body.positionCaret(0);
                body.setScrollTop(0);
            } catch (IOException invalid) {
                body.setText("Der ausgewählte Text ist in dieser Installation nicht verfügbar.");
            }
        });
        selector.getSelectionModel().selectFirst();
        var box = new VBox(10, selector, body, text("Die vollständigen Desktop-Pakete enthalten die Quellarchive "
                + "unter sources/jdk/openjdk-sources.zip und sources/openjfx/openjfx-sources.zip."));
        box.setPadding(new Insets(15));
        return box;
    }

    /**
     * Shows the warning while time actually elapses.
     * @param model clock owner
     */
    void watchClock(GameViewModel model) {
        warning.visibleProperty().bind(javafx.beans.binding.Bindings.createBooleanBinding(
                () -> model.clockProperty().get().running(), model.clockProperty()));
    }

    /** Updates both labels without replacing the selected tab or reading the clipboard. */
    void refresh() {
        var current = settings.get();
        var result = finding.get();
        info.setText(credits.systemInfo(current.external().isPresent()));
        hint.setText(current.external().map(path -> "Nur hier sichtbar · "
                + (result == null ? "Gewählte Engine " + path.getFileName()
                                  : "Letzter Befund von " + result.engine())).orElse(""));
        status.setText("");
    }

    /**
     * Provides a selectable report with a separate private configuration hint.
     * @return local technical details
     */
    private ScrollPane system() {
        var copy = new Button("Systeminformationen kopieren");
        copy.setId("copy-system");
        copy.setOnAction(event -> {
            var data = new ClipboardContent();
            data.putString(info.getText());
            status.setText(Clipboard.getSystemClipboard().setContent(data)
                    ? "Systeminformationen kopiert" : "Kopieren nicht möglich");
        });
        info.setId("system-info");
        var update = new Button("Aktualisieren");
        update.setId("refresh-system");
        update.setOnAction(event -> refresh());
        hint.managedProperty().bind(hint.visibleProperty());
        hint.visibleProperty().bind(hint.textProperty().isNotEmpty());
        refresh();
        var content = new VBox(15, title("Installation"), info, new HBox(10, update, copy),
                text("Die Kopie enthält keine Partien, Dateipfade oder persönlichen Einstellungen der Engine."), hint);
        return scroll(content);
    }

    /**
     * Opens a local original in the license tab.
     * @param prefix optional description
     * @param entry owner of the document
     * @return internal navigation link
     */
    private Hyperlink licenseLink(String prefix, Credits.Entry entry) {
        var button = new Hyperlink((prefix.isEmpty() ? "" : prefix + " · ") + entry.license());
        button.setWrapText(true);
        button.setOnAction(event -> {
            tabs.getSelectionModel().select(2);
            selector.getSelectionModel().select(entry.texts().getFirst());
        });
        return button;
    }

    /**
     * Links to the reviewed source.
     * @param label visible caption
     * @param key catalogue key
     * @return external link
     */
    private Hyperlink project(String label, String key) {
        return link(label, credits.entry(key).url().toASCIIString());
    }

    /**
     * Defers opening the default browser until activation.
     * @param label link caption
     * @param url HTTPS destination
     * @return actionable link
     */
    private Hyperlink link(String label, String url) {
        var button = new Hyperlink(label);
        button.setOnAction(event -> {
            try {
                browse.accept(url);
                status.setText("");
            } catch (RuntimeException unavailable) {
                status.setText("Der Browser konnte nicht geöffnet werden.");
            }
        });
        return button;
    }

    /**
     * Adds the common document margins.
     * @param box vertical content
     * @return responsive scroll pane
     */
    private static ScrollPane scroll(VBox box) {
        box.setPadding(new Insets(20, 24, 20, 24));
        var pane = new ScrollPane(box);
        pane.setFitToWidth(true);
        return pane;
    }

    /**
     * Creates a wrapping paragraph.
     * @param value paragraph text
     * @return paragraph
     */
    private static Label text(String value) {
        var label = new Label(value);
        label.setWrapText(true);
        return label;
    }

    /**
     * Creates a section heading.
     * @param value section name
     * @return styled label
     */
    private static Label title(String value) {
        var label = text(value);
        label.getStyleClass().add("about-section");
        return label;
    }
}
