package supercompras;

import static org.junit.Assert.assertEquals;

import java.math.BigDecimal;
import java.math.BigInteger;

import org.junit.Test;

public class DinheiroTest {

    @Test
    public void arredondaComHalfEvenEmDuasCasas() {
        assertEquals(new BigDecimal("0.12"), Dinheiro.arredondar(new BigDecimal("0.125")));
        assertEquals(new BigDecimal("0.14"), Dinheiro.arredondar(new BigDecimal("0.135")));
        assertEquals(new BigDecimal("0.13"), Dinheiro.arredondar(new BigDecimal("0.1251")));
        assertEquals(new BigDecimal("10.00"), Dinheiro.arredondar(BigDecimal.TEN));
    }

    @Test
    public void converteEntreReaisECentavos() {
        assertEquals(BigInteger.valueOf(1000), Dinheiro.emCentavos(new BigDecimal("10.005")));
        assertEquals(new BigDecimal("0.07"), Dinheiro.deCentavos(BigInteger.valueOf(7)));
    }
}
