package agh.po.symulator;

public class Main {

    public static void main(String[] args) {


        Pozycja auto = new Pozycja(0, 0);
        Pozycja cel = new Pozycja(30, 40);

        double dt = 0.1;
        double v = 50;
        System.out.println(auto.getPozycja());

        for(int i=1;i<=12; i++){
            auto.Przemieszczenie(dt,v,cel);
            System.out.println("KROK " + i + " Pozycja " + auto.getPozycja());
        }


    }
}
