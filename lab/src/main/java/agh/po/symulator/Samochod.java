package agh.po.symulator;

public class Samochod {

    private Silnik silnik;
    private SkrzyniaBiegow skrzynia;
    private Pozycja aktualnaPozycja;

    private boolean stanWlaczenia;
    private String nrRejest;
    private String model;
    private double predkoscMax;

    public Samochod(Silnik silnik, SkrzyniaBiegow skrzynia, Pozycja pozycja,
                    String nrRejest, String model, double predkoscMax) {
        this.silnik = silnik;
        this.skrzynia = skrzynia;
        this.aktualnaPozycja = pozycja;
        this.nrRejest = nrRejest;
        this.model = model;
        this.predkoscMax = predkoscMax;
    }

    // --- wlaczanie i wylaczanie ---

    public void wlacz() {
        if (!stanWlaczenia) {
            silnik.uruchom();
            stanWlaczenia = true;
        }
    }

    public void wylacz() {
        silnik.zatrzymaj();
        stanWlaczenia = false;
    }

    // polecenie dla silnika aby zwyekszyl/zmniejszyl obroty

    public void dodajGazu() {
        silnik.zwiekszObroty();
    }

    public void odejmijGazu() {
        silnik.zmniejszObroty();
    }

    // polecenie dla sprzegla i skrzyni aby zwiekszyc bieg lub zmniejszyc bieg

    public void zwiekszBieg() {
        skrzynia.getSprzeglo().wcisnij();
        skrzynia.zwiekszBieg();
        skrzynia.getSprzeglo().zwolnij();
    }

    public void zmniejszBieg() {
        skrzynia.getSprzeglo().wcisnij();
        skrzynia.zmniejszBieg();
        skrzynia.getSprzeglo().zwolnij();
    }

    public void wcisnijSprzeglo() {
        skrzynia.getSprzeglo().wcisnij();
    }

    public void zwolnijSprzeglo() {
        skrzynia.getSprzeglo().zwolnij();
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
    // abs, bo na wstecznym predkosc jest ujemna, a auto tez ma dojechac do celu (tylem)
    public void jedzDo(Pozycja cel, double dt) {
        aktualnaPozycja.przemieszczenie(dt, Math.abs(getAktPredkosc()), cel);
    }

    // --- informacje o samochodzie ---

    // suma wag czesci (bez nadwozia)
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

    // tak samochod wyglada na liscie wyboru w oknie
    @Override
    public String toString() {
        return model + " (" + nrRejest + ")";
    }
}
