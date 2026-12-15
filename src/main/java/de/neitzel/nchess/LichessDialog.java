package de.neitzel.nchess;

import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import javafx.concurrent.Task;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/** Requires separate consent for every single export page. */
final class LichessDialog {
    /** Utility class. */
    private LichessDialog() {}

    /**
     * Never requests a password, token or shared API key.
     * @param owner main window
     * @param data local application directory
     */
    static void open(Window owner, Path data) {
        var dialog = new Dialog<ButtonType>();
        dialog.setTitle("Eigene Lichess-Partien");
        dialog.initOwner(owner);
        var name = new TextField();
        name.setPromptText("Eigener öffentlicher Lichess-Name");
        var day = new DatePicker(LocalDate.now(ZoneOffset.UTC));
        day.setEditable(false);
        var hour = new ChoiceBox<String>();
        hour.getItems().add("Ganzer Tag");
        for (int i = 0; i < 24; i++) {
            hour.getItems().add(i + " Uhr");
        }
        hour.getSelectionModel().selectFirst();
        var earlier = new Button("Tag zurück");
        earlier.setOnAction(e -> day.setValue(day.getValue().minusDays(1)));
        var notice = new Label("Einmaliger Direktabruf bei https://lichess.org/api/games/user/ mit deinem Namen,"
                + " UTC-Zeitraum, Standardpartie-Filtern, IP-Adresse und NChess-Kennung. Ohne Anmeldung oder Kauf."
                + " Für Konto, Rechte, Tarif und mögliche Verbindungskosten bist du verantwortlich.\n\n"
                + "Züge, Ergebnis, eigene Farbe und aus der Partieadresse abgeleitete Kennung bleiben lokal im Archiv"
                + " bis zur Löschung. Keine Spielernamen oder fremden Kommentare gespeichert. Nur private Nachbereitung."
                + " Schließen bricht ab. Bereits gespeicherte Partien bleiben erhalten. Keine automatische Wiederholung.");
        notice.setWrapText(true);
        var consent = new CheckBox("Mein Konto, nur eigene abgeschlossene Partien. Diese Seite jetzt abrufen.");
        var inputs = new VBox(9, name, new HBox(7, new Label("UTC"), day, hour, earlier), consent);
        var fetch = new Button("Einmalig abrufen");
        var status = new Label("Offline bleibt „PGN öffnen“ verfügbar.");
        status.setWrapText(true);
        name.textProperty().addListener((o, a, b) -> consent.setSelected(false));
        day.valueProperty().addListener((o, a, b) -> consent.setSelected(false));
        hour.valueProperty().addListener((o, a, b) -> consent.setSelected(false));
        fetch.disableProperty().bind(consent.selectedProperty().not().or(inputs.disableProperty()));
        fetch.setOnAction(e -> {
            LichessImport.Page page;
            try {
                page = new LichessImport.Page(name.getText().strip(), day.getValue(),
                        hour.getSelectionModel().getSelectedIndex() - 1);
            } catch (IllegalArgumentException invalid) {
                status.setText(invalid.getMessage());
                return;
            }
            boolean accepted = consent.isSelected();
            consent.setSelected(false);
            inputs.setDisable(true);
            var task = new Task<String>() {
                @Override protected String call() throws Exception {
                    return new LichessImport(data, Clock.systemUTC(), LichessImport::request)
                            .fetch(page, accepted, this::isCancelled);
                }
            };
            dialog.setOnHidden(event -> task.cancel());
            status.setText("Abruf läuft. Schließen zum Abbrechen.");
            task.setOnSucceeded(event -> {
                status.setText(task.getValue());
                inputs.setDisable(false);
            });
            task.setOnFailed(event -> {
                status.setText("Abruf oder Speicherung fehlgeschlagen. Später denselben Zeitraum wählen oder PGN öffnen.");
                inputs.setDisable(false);
            });
            Thread.startVirtualThread(task);
        });
        var content = new VBox(12, notice, inputs, fetch, status);
        content.setPrefWidth(590);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.setResizable(true);
        dialog.showAndWait();
    }
}
