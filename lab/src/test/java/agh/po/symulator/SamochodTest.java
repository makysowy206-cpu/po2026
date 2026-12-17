package agh.po.symulator;

import org.junit.Test;

import static org.junit.Assert.*;

public class SamochodTest {

    @Test
    public void bezSprzeglaBiegSieNieZmienia() throws Exception {
        Sprzeglo sprzeglo = new Sprzeglo("Sprzeglo", "Sachs", 10, 800, false);
        SkrzyniaBiegow skrzynia = new SkrzyniaBiegow("Skrzynia", "ZF", 60, 5000, 5, sprzeglo);

        assertThrows(Exception.class, skrzynia::zwiekszBieg);
        assertEquals(0, skrzynia.getAktualnyBieg());

        sprzeglo.wcisnij();
        skrzynia.zwiekszBieg();
        assertEquals(1, skrzynia.getAktualnyBieg());
    }

    @Test
    public void biegiMieszczaSieWZakresie() throws Exception {
        Sprzeglo sprzeglo = new Sprzeglo("Sprzeglo", "Sachs", 10, 800, false);
        SkrzyniaBiegow skrzynia = new SkrzyniaBiegow("Skrzynia", "ZF", 60, 5000, 5, sprzeglo);
        Silnik silnik = new Silnik("Silnik", 150, 12000, 1800, "BMW");
        Samochod auto = new Samochod(silnik, skrzynia, new Pozycja(0, 0), "KR 12345", "M3", 100);

        auto.wcisnijSprzeglo();
        for (int i = 0; i < 20; i++) auto.zwiekszBieg();
        assertEquals(5, auto.getAktualnyBieg());

        for (int i = 0; i < 20; i++) auto.zmniejszBieg();
        assertEquals(-1, auto.getAktualnyBieg());
    }

    @Test
    public void autoNaLuzieStoi() {
        Sprzeglo sprzeglo = new Sprzeglo("Sprzeglo", "Sachs", 10, 800, false);
        SkrzyniaBiegow skrzynia = new SkrzyniaBiegow("Skrzynia", "ZF", 60, 5000, 5, sprzeglo);
        Silnik silnik = new Silnik("Silnik", 150, 12000, 1800, "BMW");
        Samochod auto = new Samochod(silnik, skrzynia, new Pozycja(0, 0), "KR 12345", "M3", 100);

        auto.wlacz();
        assertEquals(0, auto.getAktPredkosc(), 1e-9);
    }
}
