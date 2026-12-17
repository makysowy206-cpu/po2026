package agh.po.symulator;

public class Main {

    public static void main(String[] args) throws Exception {

        // 1. skladamy auto z czesci
        Sprzeglo sprzeglo = new Sprzeglo("Sprzeglo", "Sachs", 10, 800, false);
        SkrzyniaBiegow skrzynia = new SkrzyniaBiegow("Skrzynia", "ZF", 60, 5000, 6, sprzeglo);
        Silnik silnik = new Silnik("Silnik", 150, 12000, 6800, "BMW");
        Samochod auto = new Samochod(silnik, skrzynia, new Pozycja(0, 0), "KR 12345", "BMW M3", 200);

        // 2. ustalamy, dokad jedziemy
        Pozycja cel = new Pozycja(30, 40);
        double dt = 0.1;

        // 3. odpalamy i wrzucamy jedynke
        auto.wlacz();
        auto.wcisnijSprzeglo();
        auto.zwiekszBieg();
        auto.zwolnijSprzeglo();
        System.out.println(auto.getModel() + " start " + auto.getAktualnaPozycja().getPozycja());

        // 4. jedziemy: co krok dodajemy gazu, co czwarty krok wyzszy bieg
        for (int i = 1; i <= 12; i++) {
            auto.dodajGazu();
            if (i % 4 == 0) {
                auto.wcisnijSprzeglo();
                auto.zwiekszBieg();
                auto.zwolnijSprzeglo();
            }
            auto.jedzDo(cel, dt);
            System.out.println("KROK " + i + " Bieg " + auto.getAktualnyBieg() + " Obroty " + auto.getObroty()
                    + " Predkosc " + auto.getAktPredkosc() + " Pozycja " + auto.getAktualnaPozycja().getPozycja());
        }

        auto.wylacz();
    }
}
