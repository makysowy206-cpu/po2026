package agh.po.symulator;

public class SkrzyniaBiegow extends Komponent {

    // -1 = wsteczny, 0 = luz, 1 i wiecej = biegi do przodu
    private int aktualnyBieg;
    private int iloscBiegow;
    private Sprzeglo sprzeglo; // skrzynia sprawdza, czy jest wcisniete

    public SkrzyniaBiegow(String nazwa, String producent, double waga, double cena, int iloscBiegow, Sprzeglo sprzeglo) {
        super(nazwa, waga, cena, producent);
        this.iloscBiegow = iloscBiegow;
        this.sprzeglo = sprzeglo;
        this.aktualnyBieg = 0;
    }

    // biegi mozna zmieniac tylko przy wcisnietym sprzegle
    public void zwiekszBieg() throws Exception {
        if (!sprzeglo.isWcisniete()) {
            throw new Exception("Nie można zmienić biegu bez wciśniętego sprzęgła!");
        }
        if (aktualnyBieg < iloscBiegow) {
            aktualnyBieg++;
        }
    }

    public void zmniejszBieg() throws Exception {
        if (!sprzeglo.isWcisniete()) {
            throw new Exception("Nie można zmienić biegu bez wciśniętego sprzęgła!");
        }
        if (aktualnyBieg > -1) {
            aktualnyBieg--;
        }
    }

    public int getAktualnyBieg() {
        return aktualnyBieg;
    }

    public int getIloscBiegow() {
        return iloscBiegow;
    }

    public Sprzeglo getSprzeglo() {
        return sprzeglo;
    }
}
