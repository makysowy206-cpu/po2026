package agh.po.symulator;

public enum RodzajSilnika {
    BENZYNOWY("Benzynowy 1.6", 120, 6000, 6500, "VW"),
    DIESEL("Diesel 2.0 TDI", 165, 9500, 4500, "Audi");

    private final String nazwa;
    private final double waga;
    private final double cena;
    private final int maxObroty;
    private final String producent;

    RodzajSilnika(String nazwa, double waga, double cena, int maxObroty, String producent) {
        this.nazwa = nazwa;
        this.waga = waga;
        this.cena = cena;
        this.maxObroty = maxObroty;
        this.producent = producent;
    }

    public Silnik utworz() {
        return new Silnik(nazwa, waga, cena, maxObroty, producent);
    }

    @Override
    public String toString() {
        return nazwa;
    }
}