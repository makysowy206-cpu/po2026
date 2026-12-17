package agh.po.symulatorgui;

import agh.po.symulator.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.Group;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
//=== lab 11
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import java.io.IOException;
// ===



// ==== lab 11: kontroler implementuje SamochodListener
public class SamochodController implements SamochodListener {

    private final ObservableList<Samochod> samochody = FXCollections.observableArrayList();
    private Samochod samochod;

    // kontrolki z FXML - nazwa pola = fx:id
    @FXML private ComboBox<Samochod> carComboBox;
    @FXML private TextField modelTextField;
    @FXML private TextField nrRejestracyjnyTextField;
    @FXML private TextField wagaTextField;
    @FXML private TextField stanTextField;
    @FXML private TextField obrotyTextField;
    @FXML private TextField predkoscTextField;
    @FXML private Pane parkingPane; //lab 11 funkcjonalnosc klikanai na mape zeby auto sie przemieszczalo
    @FXML private TextField sprzegloTextField;
    @FXML private TextField biegTextField;
    @FXML private Group wskazowkaObrotow;
    @FXML private Group wskazowkaPredkosci;
    @FXML private ImageView carImageView;

    // ==== lab 11: metoda wywolywana automatycznie przez Samochod.notifyListeners()
    @Override
    public void update() {
        Platform.runLater(() -> odswiez());
    }

    // ==== lab 11: wypisuje ze starego auta, zapisuje do nowego i odswieza ekran
    private void ustawAktywny(Samochod nowy) {
        if (samochod != null) samochod.removeListener(this);
        samochod = nowy;
        if (samochod != null) samochod.addListener(this);
        odswiez();
    }

    // JavaFX wywoluje to sam po zaladowaniu FXML (pola @FXML sa juz wtedy ustawione)
    @FXML
    private void initialize() {
        samochody.add(new Samochod(
                new Silnik("Benzynowy 3.0", 150, 10000, 6800, "BMW"),
                new SkrzyniaBiegow("Skrzynia", "BMW", 60, 5000, 6,
                        new Sprzeglo("Sprzeglo", "BMW", 10, 1000, false)),
                new Pozycja(132, 167),
                "KR 12345",
                "BMW M3",
                200
        ));
        samochody.add(new Samochod(
                new Silnik("Diesel 2.0 TDI", 165, 9500, 4500, "Audi"),
                new SkrzyniaBiegow("Skrzynia", "Audi", 55, 4500, 6,
                        new Sprzeglo("Sprzeglo", "Audi", 12, 900, false)),
                new Pozycja(300, 167),
                "KR 67890",
                "Audi A4",
                190
        ));

        carComboBox.setItems(samochody);
        // ==== lab 11: zamiast recznego samochod = ... i odswiez(), uzywamy ustawAktywny(...)
        carComboBox.setOnAction(event ->
                ustawAktywny(carComboBox.getSelectionModel().getSelectedItem()));
        carComboBox.getSelectionModel().selectFirst();
        ustawAktywny(carComboBox.getSelectionModel().getSelectedItem());

        parkingPane.setOnMouseClicked(event -> {
            if (samochod == null) return;
            Pozycja cel = new Pozycja(event.getX(), event.getY());
            samochod.jedzDo(cel);
        });

    }

    // ==== lab 11: ze wszystkich ponizszych przyciskow usuniete reczne odswiez()!
    @FXML
    private void onWlacz() {
        if (samochod == null) return;
        samochod.wlacz();
    }

    @FXML
    private void onWylacz() {
        if (samochod == null) return;
        samochod.wylacz();
    }

    @FXML
    private void wcisnijSprzegloButton() {
        if (samochod == null) return;
        samochod.wcisnijSprzeglo();
    }

    @FXML
    private void zwolnijSprzegloButton() {
        if (samochod == null) return;
        samochod.zwolnijSprzeglo();
    }

    @FXML
    private void zmniejszBiegButton() {
        if (samochod == null) return;
        try {
            samochod.zmniejszBieg();
        } catch (Exception e) {
            pokazBlad(e.getMessage());
        }
    }

    @FXML
    private void zwiekszBiegButton() {
        if (samochod == null) return;
        try {
            samochod.zwiekszBieg();
        } catch (Exception e) {
            pokazBlad(e.getMessage());
        }
    }

    @FXML
    private void dodajGazuButton() {
        if (samochod == null) return;
        samochod.dodajGazu();
    }

    @FXML
    private void ujmijGazuButton() {
        if (samochod == null) return;
        samochod.odejmijGazu();
    }

    @FXML
    private void onUsun() {
        if (samochod == null) return;
        samochody.remove(samochod);
        carComboBox.getSelectionModel().selectFirst();
        // ==== lab 11: po usunieciu tez przepinamy sluchacza przez ustawAktywny
        ustawAktywny(carComboBox.getSelectionModel().getSelectedItem());
    }

    // ==== lab 11: otwieranie okna dodawania samochodu
    @FXML
    private void onAddCarButton() throws IOException {
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("dodaj-samochod-view.fxml"));
        Stage stage = new Stage();
        stage.setScene(new Scene(loader.load()));
        stage.setTitle("Dodaj nowy samochód");
        DodajSamochodController ctrl = loader.getController();
        ctrl.setMainController(this);
        stage.show();
    }

    public void dodajSamochod(Samochod nowy) {
        samochody.add(nowy);
        carComboBox.getSelectionModel().select(nowy);
        ustawAktywny(nowy);
    }

    public boolean czyIstniejeNrRejestracyjny(String nrRejest) {
        for (Samochod s : samochody) {
            if (s.getNrRejest().equalsIgnoreCase(nrRejest)) {
                return true;
            }
        }
        return false;
    }

    private void pokazBlad(String wiadomosc) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Błąd");
        alert.setHeaderText(null);
        alert.setContentText(wiadomosc);
        alert.showAndWait();
    }

    // przepisuje stan obiektu samochod na ekran
    private void odswiez() {
        if (samochod == null) {
            modelTextField.setText("");
            nrRejestracyjnyTextField.setText("");
            wagaTextField.setText("");
            stanTextField.setText("");
            obrotyTextField.setText("0");
            predkoscTextField.setText("0");
            sprzegloTextField.setText("");
            biegTextField.setText("-");
            wskazowkaObrotow.setRotate(-135);
            wskazowkaPredkosci.setRotate(-135);
            carImageView.setVisible(false);
            return;
        }

        carImageView.setVisible(true);
        modelTextField.setText(samochod.getModel());
        nrRejestracyjnyTextField.setText(samochod.getNrRejest());
        wagaTextField.setText(String.format("%.0f kg", samochod.getWaga()));
        stanTextField.setText(samochod.isWlaczony() ? "włączony" : "wyłączony");
        obrotyTextField.setText(String.valueOf(samochod.getObroty()));

        double predkosc = Math.abs(samochod.getAktPredkosc());
        predkoscTextField.setText(String.format("%.0f", predkosc));
        sprzegloTextField.setText(samochod.isSprzegloWcisniete() ? "wciśnięte" : "zwolnione");

        // -1 = wsteczny (R), 0 = luz (N), reszta = numer biegu
        int bieg = samochod.getAktualnyBieg();
        biegTextField.setText(bieg == -1 ? "R" : bieg == 0 ? "N" : String.valueOf(bieg));

        // wskazowki zegarow (zakres od -135 do +135 stopni)
        double katObrotow = -135 + Math.min(samochod.getObroty() / 8000.0, 1.0) * 270.0;
        double katPredkosci = -135 + Math.min(predkosc / 200.0, 1.0) * 270.0;
        wskazowkaObrotow.setRotate(katObrotow);
        wskazowkaPredkosci.setRotate(katPredkosci);

        // pozycja ikony samochodu na parkingu
        carImageView.setTranslateX(samochod.getAktualnaPozycja().getX());
        carImageView.setTranslateY(samochod.getAktualnaPozycja().getY());
    }
}