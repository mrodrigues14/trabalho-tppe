package supercompras;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Comparator;
import java.util.Map;
import java.util.TreeMap;

final class Cotacao {

    static final Comparator<Cotacao> MAIS_BARATA_PRIMEIRO =
            Comparator.comparing(Cotacao::total).thenComparing(Cotacao::nome);

    private final Mercado mercado;
    private final String nome;
    private final Map<String, BigDecimal> precos;
    private final Map<String, BigDecimal> linhas;
    private final BigDecimal frete;
    private final BigDecimal total;

    Cotacao(Mercado mercado, String nome, Map<String, BigDecimal> precos, BigDecimal frete,
            Map<String, Integer> lote) {
        this.mercado = mercado;
        this.nome = nome;
        this.precos = precos;
        this.frete = Dinheiro.arredondar(frete);
        Map<String, BigDecimal> calculadas = new TreeMap<>();
        BigDecimal soma = this.frete;
        for (Map.Entry<String, Integer> item : lote.entrySet()) {
            BigDecimal linha = Dinheiro.arredondar(precos.get(item.getKey()).multiply(BigDecimal.valueOf(item.getValue())));
            calculadas.put(item.getKey(), linha);
            soma = soma.add(linha);
        }
        this.linhas = Collections.unmodifiableMap(calculadas);
        this.total = soma;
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

    BigDecimal linha(String sku) {
        return linhas.get(sku);
    }

    BigDecimal frete() {
        return frete;
    }

    BigDecimal total() {
        return total;
    }
}
