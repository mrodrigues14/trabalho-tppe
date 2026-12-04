package supercompras;

import java.math.BigDecimal;
import java.util.*;

public class SistemaCompras {
    private final List<Mercado> mercados;
    private final PedidoRepositorio repo;
    private final Map<String, Map<String, Integer>> listas = new LinkedHashMap<>();

    public SistemaCompras(List<Mercado> mercados, PedidoRepositorio repo) {
        this.mercados = mercados;
        this.repo = repo;
    }

    public synchronized void receberLista(String compradorId, Map<String, Integer> itens) {
        String comprador = ValidadorEntrada.validarComprador(compradorId);
        Map<String, Integer> copia = ValidadorEntrada.validarItens(itens);
        if (listas.containsKey(comprador)) {
            throw ValidadorEntrada.rejeitar("comprador já enviou uma lista nesta rodada");
        }
        listas.put(comprador, copia);
    }

    public synchronized ResultadoRodada fecharRodada() {
        Map<String, Integer> lote = agruparLote();
        Cotacao vencedora = Cotador.cotar(mercados, lote).get(0);
        Map<String, BigDecimal> melhorPrecos = vencedora.precos();
        String protocolo = null;
        try {
            protocolo = vencedora.mercado().comprar(lote, melhorPrecos);
        } catch (Exception e) {
            e.printStackTrace();
        }
        List<Pedido> pedidos = Fracionamento.gerarPedidos(vencedora, protocolo, lote, new TreeMap<>(listas));
        for (Pedido p : pedidos) {
            repo.salvar(p);
        }
        listas.clear();
        return new ResultadoRodada(vencedora.nome(), protocolo, vencedora.total(), pedidos);
    }

    private Map<String, Integer> agruparLote() {
        Map<String, Integer> lote = new TreeMap<>();
        for (Map<String, Integer> lista : listas.values()) {
            for (Map.Entry<String, Integer> item : lista.entrySet()) {
                lote.merge(item.getKey(), item.getValue(), Math::addExact);
            }
        }
        return Collections.unmodifiableMap(lote);
    }
}
