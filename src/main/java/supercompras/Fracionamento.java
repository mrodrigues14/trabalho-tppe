package supercompras;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

final class Fracionamento {

    private Fracionamento() {
    }

    static List<Pedido> gerarPedidos(CompraConfirmada compra, Map<CompradorId, Map<Sku, Integer>> listas) {
        Cotacao vencedora = compra.cotacao();
        Map<CompradorId, Map<Sku, BigInteger>> valores = ratearLinhas(vencedora, listas);
        Map<CompradorId, BigInteger> subtotais = somarPorComprador(valores);
        Map<CompradorId, BigInteger> fretes = Rateio.repartir(Dinheiro.emCentavos(vencedora.frete()), subtotais);

        List<Pedido> pedidos = new ArrayList<>();
        BigDecimal somaTotais = Dinheiro.deCentavos(BigInteger.ZERO);
        for (Map.Entry<CompradorId, Map<Sku, Integer>> lista : listas.entrySet()) {
            CompradorId comprador = lista.getKey();
            Pedido pedido = Pedido.novo(compra.protocolo(), comprador.valor(), vencedora.nome(),
                    quantidadesPorTexto(lista.getValue()), emReais(valores.get(comprador)),
                    Dinheiro.deCentavos(fretes.get(comprador)));
            somaTotais = somaTotais.add(pedido.getTotal());
            pedidos.add(pedido);
        }
        assert somaTotais.equals(vencedora.total()) : "pedidos não somam o total do lote";
        return pedidos;
    }

    private static Map<CompradorId, Map<Sku, BigInteger>> ratearLinhas(Cotacao vencedora,
            Map<CompradorId, Map<Sku, Integer>> listas) {
        Map<CompradorId, Map<Sku, BigInteger>> valores = new TreeMap<>();
        Set<Sku> skus = new TreeSet<>();
        for (Map.Entry<CompradorId, Map<Sku, Integer>> lista : listas.entrySet()) {
            valores.put(lista.getKey(), new TreeMap<>());
            skus.addAll(lista.getValue().keySet());
        }
        for (Sku sku : skus) {
            Rateio.repartir(Dinheiro.emCentavos(vencedora.linha(sku.valor())), quantidadesDo(sku, listas))
                    .forEach((comprador, centavos) -> valores.get(comprador).put(sku, centavos));
        }
        return valores;
    }

    private static Map<CompradorId, BigInteger> quantidadesDo(Sku sku, Map<CompradorId, Map<Sku, Integer>> listas) {
        Map<CompradorId, BigInteger> pesos = new TreeMap<>();
        for (Map.Entry<CompradorId, Map<Sku, Integer>> lista : listas.entrySet()) {
            Integer quantidade = lista.getValue().get(sku);
            if (quantidade != null) {
                pesos.put(lista.getKey(), BigInteger.valueOf(quantidade));
            }
        }
        return pesos;
    }

    private static Map<CompradorId, BigInteger> somarPorComprador(Map<CompradorId, Map<Sku, BigInteger>> valores) {
        Map<CompradorId, BigInteger> subtotais = new TreeMap<>();
        for (Map.Entry<CompradorId, Map<Sku, BigInteger>> v : valores.entrySet()) {
            subtotais.put(v.getKey(), v.getValue().values().stream().reduce(BigInteger.ZERO, BigInteger::add));
        }
        return subtotais;
    }

    private static Map<String, Integer> quantidadesPorTexto(Map<Sku, Integer> itens) {
        Map<String, Integer> porTexto = new TreeMap<>();
        itens.forEach((sku, quantidade) -> porTexto.put(sku.valor(), quantidade));
        return porTexto;
    }

    private static Map<String, BigDecimal> emReais(Map<Sku, BigInteger> centavosPorSku) {
        Map<String, BigDecimal> reais = new TreeMap<>();
        centavosPorSku.forEach((sku, centavos) -> reais.put(sku.valor(), Dinheiro.deCentavos(centavos)));
        return reais;
    }
}
