package agh.po.symulator;

public class Pozycja {


    private double x;
    private double y;

    public Pozycja(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public void aktualizujPozycje(double deltaX, double deltaY) {
        x += deltaX;
        y += deltaY;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public String getPozycja() {
        return "(" + x + ", " + y + ")";
    }


    // przesuwa pozycje w strone celu o krok = predkosc * czas
    public void przemieszczenie(double dt, double V, Pozycja cel) {

        double roznicaX = cel.getX() - x;
        double roznicaY = cel.getY() - y;
        double odleglosc = Math.sqrt(Math.pow(roznicaX, 2) + Math.pow(roznicaY, 2));
        double krok = V * dt;

        if(odleglosc==0){
            return;
        }
        if(krok >= odleglosc){
            x = cel.getX();
            y = cel.getY();
            return;
        }

        double dx = roznicaX * krok / odleglosc;
        double dy = roznicaY * krok / odleglosc;

        aktualizujPozycje(dx, dy);

    }

    public boolean rowna(Pozycja inna) {
        return Math.abs(this.x - inna.x) < 1e-6 && Math.abs(this.y - inna.y) < 1e-6;
    }

}
