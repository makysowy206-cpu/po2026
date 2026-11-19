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

    public void wlacz() {
        silnik.uruchom();
        stanWlaczenia = true;
    }



}
