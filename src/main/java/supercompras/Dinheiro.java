package supercompras;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;

final class Dinheiro {

    static final int ESCALA = 2;
    static final RoundingMode ARREDONDAMENTO = RoundingMode.HALF_EVEN;

    private Dinheiro() {
    }

    static BigDecimal arredondar(BigDecimal valor) {
        return valor.setScale(ESCALA, ARREDONDAMENTO);
    }

    static BigInteger emCentavos(BigDecimal valor) {
        return arredondar(valor).unscaledValue();
    }

    static BigDecimal deCentavos(BigInteger centavos) {
        return new BigDecimal(centavos, ESCALA);
    }
}
