package agh.po.symulator;

public class SkrzyniaBiegow extends Komponent {

    private int aktualnyBieg;
    private int iloscBiegow = 8;


    public SkrzyniaBiegow(String nazwa,String producent, double waga, double cena, int iloscBiegow, Sprzeglo sprzeglo) {
        super(nazwa, waga, cena, producent);
        this.iloscBiegow = iloscBiegow;
        this.aktualnyBieg = 0;
    }

    void zwiekszBieg(){
        if(aktualnyBieg<6){
            aktualnyBieg++;
        }
    }

    void zmniejszBieg(){
        if(aktualnyBieg>-1){
            aktualnyBieg--;
        }
    }
}
