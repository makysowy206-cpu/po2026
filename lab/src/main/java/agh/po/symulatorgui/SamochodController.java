package agh.po.symulatorgui;

import agh.po.symulator.*;
import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import org.w3c.dom.Text;

public class SamochodController {

    private Samochod samochod = new Samochod(
            new Silnik("Silnik", 150, 10000, 6800, "BMW"),
            new SkrzyniaBiegow("Skrzynia", "BMW", 60, 5000, 6,
                    new Sprzeglo("Sprzeglo", "BMW", 10, 1000, false)),
            new Pozycja(0, 0),
            "KR 12345",
            "BMW M3",
            200
    );

    // kontrolki z FXML - nazwa pola = fx:id
    @FXML private TextField stanTextField;
    @FXML private TextField obrotyTextField;
    @FXML private TextField sprzegloTextField;
    @FXML private TextField biegTextField;
    @FXML private TextField dodajGazuTextField;
    // JavaFX wywoluje to sam po zaladowaniu FXML (pola @FXML sa juz wtedy ustawione)
    @FXML
    private void initialize() {
        odswiez();
    }

    @FXML
    private void onWlacz() {
        samochod.wlacz();
        odswiez();
    }

    @FXML
    private void onWylacz() {
        samochod.wylacz();
        odswiez();
    }

    @FXML
    private void wcisnijSprzegloButton(){
        samochod.wcisnijSprzeglo();
        odswiez();
    }

    @FXML
    private void zwolnijSprzegloButton(){
        samochod.zwolnijSprzeglo();
        odswiez();
    }

    @FXML
    private void zmniejszBiegButton(){
        samochod.zmniejszBieg();
        odswiez();
    }

    @FXML
    private void zwiekszBiegButton(){
        samochod.zwiekszBieg();
        odswiez();
    }

    @FXML
    private void dodajGazuButton(){
        samochod.dodajGazu();
        odswiez();
    }






    // przepisuje stan obiektu samochod na ekran
    private void odswiez() {
        stanTextField.setText(samochod.isWlaczony() ? "włączony" : "wyłączony");
        obrotyTextField.setText(String.valueOf(samochod.getObroty()));
        sprzegloTextField.setText(samochod.isSprzegloWcisniete() ? "wciśnięte" : "zwolnione");

        // -1 = wsteczny (R), 0 = luz (N), reszta = numer biegu
        int bieg = samochod.getAktualnyBieg();
        biegTextField.setText(bieg == -1 ? "R" : bieg == 0 ? "N" : String.valueOf(bieg));
    }
}
