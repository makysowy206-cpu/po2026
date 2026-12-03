package agh.po.symulator;

public class Sprzeglo extends Komponent {

    // true  = wcisniete, silnik odlaczony od skrzyni, mozna zmienic bieg
    // false = puszczone, silnik napedza auto
    private boolean stanSprzegla;

    public Sprzeglo(String nazwa, String producent, double waga, double cena, boolean stanSprzegla) {
        super(nazwa, waga, cena, producent);
        this.stanSprzegla = stanSprzegla;
    }

    public void wcisnij() {
        stanSprzegla = true;
    }

    public void zwolnij() {
        stanSprzegla = false;
    }

    public boolean isWcisniete() {
        return stanSprzegla;
    }
}
