package br.com.vegajus.app;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AwayTimerTest {

    private final AwayTimer timer = new AwayTimer(60_000);

    @Test
    public void pedeDeNovoSoDepoisDoLimite() {
        timer.left(1_000);
        assertFalse(timer.returnedLate(60_999));
        timer.left(1_000);
        assertTrue(timer.returnedLate(61_000));
    }

    @Test
    public void semSaidaNaoConta() {
        assertFalse(timer.returnedLate(9_999_999));
        timer.left(0);
        assertTrue(timer.returnedLate(60_000));
        assertFalse(timer.returnedLate(120_000));
    }
}
