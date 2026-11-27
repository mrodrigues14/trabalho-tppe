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

    static String validarComprador(String compradorId) {
        if (!Formatos.compradorValido(compradorId)) {
            throw rejeitar("identificador de comprador fora do formato");
        }
        return compradorId;
    }

    static Map<String, Integer> validarItens(Map<String, Integer> itens) {
        if (itens == null) {
            throw rejeitar("lista de compras ausente");
        }
        Map<String, Integer> copia;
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

    private static Map<String, Integer> copiarValidando(Map<String, Integer> itens) {
        Map<String, Integer> copia = new TreeMap<>();
        for (Map.Entry<String, Integer> item : itens.entrySet()) {
            Object sku = item.getKey();
            Object quantidade = item.getValue();
            if (!(sku instanceof String) || !Formatos.skuValido((String) sku)) {
                throw rejeitar("SKU fora do formato");
            }
            if (!(quantidade instanceof Integer) || !quantidadeValida((Integer) quantidade)) {
                throw rejeitar("quantidade fora do intervalo permitido");
            }
            if (copia.put((String) sku, (Integer) quantidade) != null) {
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
