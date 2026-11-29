package supercompras;

import java.math.BigDecimal;
import java.util.Map;

final class Cotacao {

    private final Mercado mercado;
    private final String nome;
    private final Map<String, BigDecimal> precos;
    private final BigDecimal frete;

    Cotacao(Mercado mercado, String nome, Map<String, BigDecimal> precos, BigDecimal frete) {
        this.mercado = mercado;
        this.nome = nome;
        this.precos = precos;
        this.frete = frete;
    }

    Mercado mercado() {
        return mercado;
    }

    String nome() {
        return nome;
    }

    Map<String, BigDecimal> precos() {
        return precos;
    }

    BigDecimal frete() {
        return frete;
    }
}
