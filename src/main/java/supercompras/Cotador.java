package supercompras;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

final class Cotador {

    private static final BigDecimal PRECO_MINIMO = new BigDecimal("0.01");

    private Cotador() {
    }

    static List<Cotacao> cotar(List<Mercado> mercados, Map<String, Integer> lote) {
        List<Cotacao> validas = new ArrayList<>();
        for (Mercado mercado : mercados) {
            cotar(mercado, lote).ifPresent(validas::add);
        }
        validas.sort(Cotacao.MAIS_BARATA_PRIMEIRO);
        return validas;
    }

    private static Optional<Cotacao> cotar(Mercado mercado, Map<String, Integer> lote) {
        String nome;
        try {
            nome = mercado.nome();
        } catch (RuntimeException e) {
            return desqualificar("(nome indisponível)", "falha ao informar o nome", e);
        }
        if (nome == null || nome.isBlank()) {
            return desqualificar("(sem nome)", "nome nulo ou em branco", null);
        }
        try {
            Optional<Map<String, BigDecimal>> precos = copiarPrecos(mercado.cotarPrecosUnitarios(lote), lote);
            if (precos.isEmpty()) {
                return desqualificar(nome, "preço ausente ou abaixo do mínimo", null);
            }
            BigDecimal frete = copiar(mercado.frete(lote));
            if (frete == null || frete.signum() < 0) {
                return desqualificar(nome, "frete nulo ou negativo", null);
            }
            return Optional.of(new Cotacao(mercado, nome, precos.get(), frete, lote));
        } catch (MercadoIndisponivelException | RuntimeException e) {
            return desqualificar(nome, "falha na cotação", e);
        }
    }

    private static Optional<Map<String, BigDecimal>> copiarPrecos(Map<String, BigDecimal> devolvidos,
            Map<String, Integer> lote) {
        if (devolvidos == null) {
            return Optional.empty();
        }
        Map<String, BigDecimal> copia = new TreeMap<>();
        for (String sku : lote.keySet()) {
            BigDecimal preco = copiar(devolvidos.get(sku));
            if (preco == null || preco.compareTo(PRECO_MINIMO) < 0) {
                return Optional.empty();
            }
            copia.put(sku, preco);
        }
        return Optional.of(Collections.unmodifiableMap(copia));
    }

    private static BigDecimal copiar(BigDecimal valor) {
        return valor == null ? null : new BigDecimal(valor.unscaledValue(), valor.scale());
    }

    private static Optional<Cotacao> desqualificar(String nome, String motivo, Exception causa) {
        String detalhe = causa == null ? "" : " (" + causa.getClass().getName() + ")";
        LogSeguro.aviso("Mercado desqualificado: " + LogSeguro.limpar(nome) + ": " + motivo + detalhe);
        return Optional.empty();
    }
}
