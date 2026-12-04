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

    static List<Pedido> gerarPedidos(Cotacao vencedora, String protocolo, Map<String, Integer> lote,
            Map<String, Map<String, Integer>> listas) {
        Map<String, Map<String, BigInteger>> valores = new TreeMap<>();
        for (String comprador : listas.keySet()) {
            valores.put(comprador, new TreeMap<>());
        }
        for (String sku : lote.keySet()) {
            Map<String, BigInteger> pesos = new TreeMap<>();
            for (Map.Entry<String, Map<String, Integer>> lista : listas.entrySet()) {
                Integer quantidade = lista.getValue().get(sku);
                if (quantidade != null) {
                    pesos.put(lista.getKey(), BigInteger.valueOf(quantidade));
                }
            }
            Rateio.repartir(Dinheiro.emCentavos(vencedora.linha(sku)), pesos)
                    .forEach((comprador, centavos) -> valores.get(comprador).put(sku, centavos));
        }
        Map<String, BigInteger> subtotais = new TreeMap<>();
        for (Map.Entry<String, Map<String, BigInteger>> v : valores.entrySet()) {
            subtotais.put(v.getKey(), v.getValue().values().stream().reduce(BigInteger.ZERO, BigInteger::add));
        }
        Map<String, BigInteger> fretes = Rateio.repartir(Dinheiro.emCentavos(vencedora.frete()), subtotais);

        List<Pedido> pedidos = new ArrayList<>();
        BigDecimal somaTotais = Dinheiro.deCentavos(BigInteger.ZERO);
        for (Map.Entry<String, Map<String, Integer>> lista : listas.entrySet()) {
            String comprador = lista.getKey();
            Map<String, BigDecimal> valoresPorSku = new TreeMap<>();
            valores.get(comprador).forEach((sku, centavos) -> valoresPorSku.put(sku, Dinheiro.deCentavos(centavos)));
            BigDecimal subtotal = Dinheiro.deCentavos(subtotais.get(comprador));
            BigDecimal frete = Dinheiro.deCentavos(fretes.get(comprador));
            Pedido p = new Pedido();
            p.setId(protocolo + "-" + comprador);
            p.setCompradorId(comprador);
            p.setMercado(vencedora.nome());
            p.setProtocolo(protocolo);
            p.setItens(lista.getValue());
            p.setValoresPorSku(valoresPorSku);
            p.setSubtotal(subtotal);
            p.setFrete(frete);
            p.setTotal(subtotal.add(frete));
            somaTotais = somaTotais.add(p.getTotal());
            pedidos.add(p);
        }
        assert somaTotais.equals(vencedora.total()) : "pedidos não somam o total do lote";
        return pedidos;
    }
}
