package supercompras;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

public final class Pedido {
    private final String id;
    private final String compradorId;
    private final String mercado;
    private final String protocolo;
    private final Map<String, Integer> itens;
    private final Map<String, BigDecimal> valoresPorSku;
    private final BigDecimal subtotal;
    private final BigDecimal frete;
    private final BigDecimal total;

    private Pedido(String id, String compradorId, String mercado, String protocolo, Map<String, Integer> itens,
            Map<String, BigDecimal> valoresPorSku, BigDecimal subtotal, BigDecimal frete, BigDecimal total) {
        this.id = id;
        this.compradorId = compradorId;
        this.mercado = mercado;
        this.protocolo = protocolo;
        this.itens = Collections.unmodifiableMap(new TreeMap<>(itens));
        this.valoresPorSku = Collections.unmodifiableMap(new TreeMap<>(valoresPorSku));
        this.subtotal = subtotal;
        this.frete = frete;
        this.total = total;
    }

    static Pedido novo(String protocolo, String compradorId, String mercado, Map<String, Integer> itens,
            Map<String, BigDecimal> valoresPorSku, BigDecimal frete) {
        BigDecimal subtotal = Dinheiro.arredondar(BigDecimal.ZERO);
        for (BigDecimal valor : valoresPorSku.values()) {
            subtotal = subtotal.add(valor);
        }
        return new Pedido(protocolo + "-" + compradorId, compradorId, mercado, protocolo, itens, valoresPorSku,
                subtotal, frete, subtotal.add(frete));
    }

    static Pedido restaurado(String id, String compradorId, String mercado, String protocolo,
            Map<String, Integer> itens, Map<String, BigDecimal> valoresPorSku, BigDecimal subtotal, BigDecimal frete,
            BigDecimal total) {
        return new Pedido(id, compradorId, mercado, protocolo, itens, valoresPorSku, subtotal, frete, total);
    }

    public String getId() { return id; }
    public String getCompradorId() { return compradorId; }
    public String getMercado() { return mercado; }
    public String getProtocolo() { return protocolo; }
    public Map<String, Integer> getItens() { return itens; }
    public Map<String, BigDecimal> getValoresPorSku() { return valoresPorSku; }
    public BigDecimal getSubtotal() { return subtotal; }
    public BigDecimal getFrete() { return frete; }
    public BigDecimal getTotal() { return total; }
}
