package supercompras;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

final class Fracionamento {

    private Fracionamento() {
    }

    static List<Pedido> gerarPedidos(CompraConfirmada compra, Map<String, Integer> lote,
            Map<String, Map<String, Integer>> listas) {
        Cotacao vencedora = compra.cotacao();
        Map<String, Map<String, BigInteger>> valores = ratearLinhas(vencedora, lote, listas);
        Map<String, BigInteger> subtotais = somarPorComprador(valores);
        Map<String, BigInteger> fretes = Rateio.repartir(Dinheiro.emCentavos(vencedora.frete()), subtotais);

        List<Pedido> pedidos = new ArrayList<>();
        BigDecimal somaTotais = Dinheiro.deCentavos(BigInteger.ZERO);
        for (Map.Entry<String, Map<String, Integer>> lista : listas.entrySet()) {
            String comprador = lista.getKey();
            Pedido pedido = Pedido.novo(compra.protocolo(), comprador, vencedora.nome(), lista.getValue(),
                    emReais(valores.get(comprador)), Dinheiro.deCentavos(fretes.get(comprador)));
            somaTotais = somaTotais.add(pedido.getTotal());
            pedidos.add(pedido);
        }
        assert somaTotais.equals(vencedora.total()) : "pedidos não somam o total do lote";
        return pedidos;
    }

    private static Map<String, Map<String, BigInteger>> ratearLinhas(Cotacao vencedora, Map<String, Integer> lote,
            Map<String, Map<String, Integer>> listas) {
        Map<String, Map<String, BigInteger>> valores = new TreeMap<>();
        for (String comprador : listas.keySet()) {
            valores.put(comprador, new TreeMap<>());
        }
        for (String sku : lote.keySet()) {
            Rateio.repartir(Dinheiro.emCentavos(vencedora.linha(sku)), quantidadesDo(sku, listas))
                    .forEach((comprador, centavos) -> valores.get(comprador).put(sku, centavos));
        }
        return valores;
    }

    private static Map<String, BigInteger> quantidadesDo(String sku, Map<String, Map<String, Integer>> listas) {
        Map<String, BigInteger> pesos = new TreeMap<>();
        for (Map.Entry<String, Map<String, Integer>> lista : listas.entrySet()) {
            Integer quantidade = lista.getValue().get(sku);
            if (quantidade != null) {
                pesos.put(lista.getKey(), BigInteger.valueOf(quantidade));
            }
        }
        return pesos;
    }

    private static Map<String, BigInteger> somarPorComprador(Map<String, Map<String, BigInteger>> valores) {
        Map<String, BigInteger> subtotais = new TreeMap<>();
        for (Map.Entry<String, Map<String, BigInteger>> v : valores.entrySet()) {
            subtotais.put(v.getKey(), v.getValue().values().stream().reduce(BigInteger.ZERO, BigInteger::add));
        }
        return subtotais;
    }

    private static Map<String, BigDecimal> emReais(Map<String, BigInteger> centavosPorSku) {
        Map<String, BigDecimal> reais = new TreeMap<>();
        centavosPorSku.forEach((sku, centavos) -> reais.put(sku, Dinheiro.deCentavos(centavos)));
        return reais;
    }
}
