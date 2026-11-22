package supercompras;

import java.util.LinkedHashMap;
import java.util.Map;

final class Listas {

    private Listas() {
    }

    static Map<String, Integer> de(Object... skuEQuantidade) {
        Map<String, Integer> itens = new LinkedHashMap<>();
        for (int i = 0; i < skuEQuantidade.length; i += 2) {
            itens.put((String) skuEQuantidade[i], (Integer) skuEQuantidade[i + 1]);
        }
        return itens;
    }
}
