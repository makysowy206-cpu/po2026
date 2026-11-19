package agh.po.symulator;

public class Silnik extends Komponent {

    private int maxObroty = 9000;
    private int obroty;

    public Silnik(String nazwa, double waga, double cena, int maxObroty, String prodeucnt) {
        super(nazwa, waga, cena, prodeucnt);
        this.maxObroty = maxObroty;
    }

    public void uruchom() {
        obroty = 800;
    }

    public void zatrzymaj() {
        obroty = 0;
    }

    public void zwiekszObroty() {
        if (obroty > 0 && obroty + 500 <= maxObroty) {
            obroty += 500;
        }
    }

    public void zmniejszObroty() {
        if (obroty - 500 >= 800) {
            obroty -= 500;
        }
    }

    public int getObroty() {
        return obroty;
    }
}
