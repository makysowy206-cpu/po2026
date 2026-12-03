package agh.po.symulator;

public class Silnik extends Komponent {

    private int maxObroty;
    private int obroty;

    public Silnik(String nazwa, double waga, double cena, int maxObroty, String producent) {
        super(nazwa, waga, cena, producent);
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

    public int getMaxObroty() {
        return maxObroty;
    }
}
