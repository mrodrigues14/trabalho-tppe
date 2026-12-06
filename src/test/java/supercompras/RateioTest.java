package supercompras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import java.math.BigInteger;
import java.util.Map;
import java.util.TreeMap;

import org.junit.Test;

public class RateioTest {

    private static BigInteger n(long v) {
        return BigInteger.valueOf(v);
    }

    private static Map<String, BigInteger> pesos(Object... nomeEPeso) {
        Map<String, BigInteger> p = new TreeMap<>();
        for (int i = 0; i < nomeEPeso.length; i += 2) {
            p.put((String) nomeEPeso[i], n((Integer) nomeEPeso[i + 1]));
        }
        return p;
    }

    @Test
    public void exemploDoApendice() {
        assertEquals(Map.of("ana", n(143), "bia", n(286), "caio", n(571)),
                Rateio.repartir(n(1000), pesos("ana", 1, "bia", 2, "caio", 4)));
    }

    @Test
    public void empateDeRestoAtendePrimeiroOMenorIdentificador() {
        assertEquals(Map.of("ana", n(1), "bia", n(1), "caio", n(0)),
                Rateio.repartir(n(2), pesos("caio", 1, "bia", 1, "ana", 1)));
    }

    @Test
    public void pesoZeroRecebeZeroETotalZeroDaZeroParaTodos() {
        assertEquals(Map.of("ana", n(0), "bia", n(10)), Rateio.repartir(n(10), pesos("ana", 0, "bia", 3)));
        assertEquals(Map.of("ana", n(0), "bia", n(0)), Rateio.repartir(n(0), pesos("ana", 0, "bia", 0)));
    }

    @Test
    public void valoresMuitoGrandesNaoEstouram() {
        BigInteger enorme = new BigInteger("98765432109876543210987654321");
        Map<String, BigInteger> partes = Rateio.repartir(enorme, pesos("ana", 1, "bia", 2));
        assertEquals(enorme, partes.get("ana").add(partes.get("bia")));
    }

    @Test
    public void totalNegativoOuSemPesoParaRepartirEhRecusado() {
        for (Runnable caso : new Runnable[] {
                () -> Rateio.repartir(n(-1), pesos("ana", 1)),
                () -> Rateio.repartir(n(5), pesos("ana", 0)),
                () -> Rateio.repartir(n(5), pesos())}) {
            try {
                caso.run();
                fail();
            } catch (IllegalArgumentException esperada) {
            }
        }
    }
}
