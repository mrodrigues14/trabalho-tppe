package supercompras;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

final class ValidadorEntrada {

    static final int MIN_ITENS = 1;
    static final int MAX_ITENS = 20;
    static final int MIN_QUANTIDADE = 1;
    static final int MAX_QUANTIDADE = 999;

    private ValidadorEntrada() {
    }

    static CompradorId validarComprador(String compradorId) {
        return CompradorId.de(compradorId)
                .orElseThrow(() -> rejeitar("identificador de comprador fora do formato"));
    }

    static Map<Sku, Integer> validarItens(Map<String, Integer> itens) {
        if (itens == null) {
            throw rejeitar("lista de compras ausente");
        }
        Map<Sku, Integer> copia;
        try {
            copia = copiarValidando(itens);
        } catch (EntradaInvalidaException e) {
            throw e;
        } catch (RuntimeException e) {
            throw rejeitar("lista de compras ilegível");
        }
        if (copia.size() < MIN_ITENS) {
            throw rejeitar("lista de compras vazia");
        }
        return Collections.unmodifiableMap(copia);
    }

    private static Map<Sku, Integer> copiarValidando(Map<String, Integer> itens) {
        Map<Sku, Integer> copia = new TreeMap<>();
        for (Map.Entry<String, Integer> item : itens.entrySet()) {
            Object chave = item.getKey();
            Object quantidade = item.getValue();
            Sku sku = (chave instanceof String ? Sku.de((String) chave) : java.util.Optional.<Sku>empty())
                    .orElseThrow(() -> rejeitar("SKU fora do formato"));
            if (!(quantidade instanceof Integer) || !quantidadeValida((Integer) quantidade)) {
                throw rejeitar("quantidade fora do intervalo permitido");
            }
            if (copia.put(sku, (Integer) quantidade) != null) {
                throw rejeitar("SKU repetido na lista");
            }
            if (copia.size() > MAX_ITENS) {
                throw rejeitar("lista com mais itens que o permitido");
            }
        }
        return copia;
    }

    private static boolean quantidadeValida(int quantidade) {
        return quantidade >= MIN_QUANTIDADE && quantidade <= MAX_QUANTIDADE;
    }

    static EntradaInvalidaException rejeitar(String motivo) {
        LogSeguro.aviso("Lista de compras rejeitada: " + motivo);
        return new EntradaInvalidaException("Lista de compras rejeitada: " + motivo);
    }
}
