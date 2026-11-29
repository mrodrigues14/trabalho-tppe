package supercompras;

import java.math.BigDecimal;
import java.util.*;

public class SistemaCompras {
    private static final int CENTAVOS_POR_REAL = 100;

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
        Cotacao vencedora = null;
        double melhorTotal = Double.MAX_VALUE;
        for (Cotacao cotacao : Cotador.cotar(mercados, lote)) {
            double total = 0;
            for (String sku : lote.keySet()) {
                total += cotacao.precos().get(sku).doubleValue() * lote.get(sku);
            }
            if (total < melhorTotal) {
                melhorTotal = total;
                vencedora = cotacao;
            }
        }
        Map<String, BigDecimal> melhorPrecos = vencedora.precos();
        String protocolo = null;
        try {
            protocolo = vencedora.mercado().comprar(lote, melhorPrecos);
        } catch (Exception e) {
            e.printStackTrace();
        }
        List<Pedido> pedidos = new ArrayList<>();
        BigDecimal freteLote = vencedora.frete();
        double totalLote = 0;
        for (String c : listas.keySet()) {
            Map<String, Integer> l = listas.get(c);
            Pedido p = new Pedido();
            p.setId(protocolo + "-" + c);
            p.setCompradorId(c);
            p.setMercado(vencedora.nome());
            p.setProtocolo(protocolo);
            p.setItens(l);
            double sub = 0;
            Map<String, BigDecimal> valores = new HashMap<>();
            for (String sku : l.keySet()) {
                double v = melhorPrecos.get(sku).doubleValue() * l.get(sku);
                v = arredondarCentavos(v);
                valores.put(sku, BigDecimal.valueOf(v));
                sub += v;
            }
            p.setValoresPorSku(valores);
            p.setSubtotal(BigDecimal.valueOf(sub));
            double f = freteLote.doubleValue() / listas.size();
            p.setFrete(BigDecimal.valueOf(arredondarCentavos(f)));
            p.setTotal(BigDecimal.valueOf(arredondarCentavos(sub + f)));
            totalLote += sub + f;
            pedidos.add(p);
            repo.salvar(p);
        }
        listas.clear();
        return new ResultadoRodada(vencedora.nome(), protocolo,
                BigDecimal.valueOf(arredondarCentavos(totalLote)), pedidos);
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

    private static double arredondarCentavos(double valor) {
        return (double) Math.round(valor * CENTAVOS_POR_REAL) / CENTAVOS_POR_REAL;
    }
}
