package agh.po.symulator;
import java.util.ArrayList;
import java.util.List;


public class Samochod extends Thread{

    private Silnik silnik;
    private SkrzyniaBiegow skrzynia;
    private Pozycja aktualnaPozycja;

    private boolean stanWlaczenia;
    private String nrRejest;
    private String model;
    private double predkoscMax;
    // ==== lab 11
    private final List<SamochodListener> listeners = new ArrayList<>();
    private volatile Pozycja cel; // do watku
    // ====



    public Samochod(Silnik silnik, SkrzyniaBiegow skrzynia, Pozycja pozycja,
                    String nrRejest, String model, double predkoscMax) {
        this.silnik = silnik;
        this.skrzynia = skrzynia;
        this.aktualnaPozycja = pozycja;
        this.nrRejest = nrRejest;
        this.model = model;
        this.predkoscMax = predkoscMax;
//=== lab 11 watek aby dzialalo w tle
        setDaemon(true); // watek tla: nie blokuje zamkniecia aplikacji
        start();         // startuje nowy watek
//===
    }

    //======= lab 11


    public void addListener(SamochodListener l) {
        listeners.add(l);
    }

    public void removeListener(SamochodListener l) {
        listeners.remove(l);
    }

    private void notifyListeners() {
        for (SamochodListener l : listeners) {
            l.update();
        }
    }

    // ============

    // --- wlaczanie i wylaczanie ---

    public void wlacz() {
        if (!stanWlaczenia) {
            silnik.uruchom();
            stanWlaczenia = true;
        }
        notifyListeners();
    }

    public void wylacz() {
        silnik.zatrzymaj();
        stanWlaczenia = false;
        notifyListeners();
    }

    // polecenie dla silnika aby zwyekszyl/zmniejszyl obroty

    public void dodajGazu() {
        silnik.zwiekszObroty();
        notifyListeners();
    }

    public void odejmijGazu() {

        silnik.zmniejszObroty();
        notifyListeners();
    }

    // polecenie dla skrzyni aby zwiekszyc lub zmniejszyc bieg (wymaga wcisnietego sprzegla)

    public void zwiekszBieg() throws Exception {
        skrzynia.zwiekszBieg();
        notifyListeners();
    }

    public void zmniejszBieg() throws Exception {
        skrzynia.zmniejszBieg();
        notifyListeners();
    }

    public void wcisnijSprzeglo() {

        skrzynia.getSprzeglo().wcisnij();
        notifyListeners();
    }

    public void zwolnijSprzeglo() {

        skrzynia.getSprzeglo().zwolnij();
        notifyListeners();
    }

    public boolean isSprzegloWcisniete() {

        return skrzynia.getSprzeglo().isWcisniete();

    }

    // --- jazda ---

    public double getAktPredkosc() {
        if (!stanWlaczenia || skrzynia.getSprzeglo().isWcisniete()) {
            return 0;
        }
        double czescObrotow = (double) silnik.getObroty() / silnik.getMaxObroty();
        double czescBiegow = (double) skrzynia.getAktualnyBieg() / skrzynia.getIloscBiegow();
        return predkoscMax * czescObrotow * czescBiegow;
    }

    // jeden krok jazdy w strone celu, dt = ile czasu trwa krok

    public void jedzDo(Pozycja cel, double dt) {
        aktualnaPozycja.przemieszczenie(dt, Math.abs(getAktPredkosc()), cel);
    }

    //==== lab 11
    public void jedzDo(Pozycja nowyCel) {
        this.cel = nowyCel;
    }
    @Override
    public void run() {
        double dt = 0.015;
        while (true) {
            Pozycja docelowa = cel;
            if (docelowa != null && !aktualnaPozycja.rowna(docelowa)) {
                aktualnaPozycja.przemieszczenie(dt, Math.abs(getAktPredkosc()), docelowa);
                notifyListeners();
            }
            try {
                Thread.sleep(15);
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    //===

    // --- informacje o samochodzie ---

    // suma wag czesci
    public double getWaga() {
        return silnik.getWaga() + skrzynia.getWaga() + skrzynia.getSprzeglo().getWaga();
    }

    public int getAktualnyBieg() {
        return skrzynia.getAktualnyBieg();
    }

    public int getObroty() {
        return silnik.getObroty();
    }

    public Pozycja getAktualnaPozycja() {
        return aktualnaPozycja;
    }

    public boolean isWlaczony() {
        return stanWlaczenia;
    }

    public String getNrRejest() {
        return nrRejest;
    }

    public String getModel() {
        return model;
    }

    public double getPredkoscMax() {
        return predkoscMax;
    }

    // lista wyboru samochodu
    @Override
    public String toString() {
        return model + " (" + nrRejest + ")";
    }
}
