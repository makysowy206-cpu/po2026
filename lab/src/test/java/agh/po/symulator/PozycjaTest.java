package agh.po.symulator;

import org.junit.Test;

import static org.junit.Assert.*;

public class PozycjaTest {
    private static final double DELTA = 1e-9;

    @Test
    public void jedenKrokWStroneCelu() {
        Pozycja p = new Pozycja(0, 0);
        Pozycja cel = new Pozycja(30, 40);

        p.Przemieszczenie(0.1, 50, cel);

        assertEquals(3.0, p.getX(), DELTA);
        assertEquals(4.0, p.getY(), DELTA);



    }


}