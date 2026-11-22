package supercompras;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class MercadoFalso implements Mercado {

    interface Resposta<T> {
        T executar(Map<String, Integer> itens) throws MercadoIndisponivelException;
    }

    private final String nome;
    private final Map<String, BigDecimal> precos = new HashMap<>();
    private Resposta<Map<String, BigDecimal>> cotacao;
    private Resposta<BigDecimal> frete;
    private Resposta<String> compra;

    final List<Map<String, Integer>> lotesCotados = new ArrayList<>();
    final List<Map<String, Integer>> lotesComprados = new ArrayList<>();
    final List<Map<String, BigDecimal>> precosComprados = new ArrayList<>();
    int chamadasCotar;
    int chamadasFrete;
    int chamadasComprar;

    MercadoFalso(String nome) {
        this.nome = nome;
        this.cotacao = itens -> new HashMap<>(precos);
        this.frete = itens -> new BigDecimal("0.00");
        this.compra = itens -> "PROTO-" + nome;
    }

    MercadoFalso preco(String sku, String valor) {
        precos.put(sku, new BigDecimal(valor));
        return this;
    }

    MercadoFalso frete(String valor) {
        BigDecimal f = valor == null ? null : new BigDecimal(valor);
        this.frete = itens -> f;
        return this;
    }

    MercadoFalso protocolo(String valor) {
        this.compra = itens -> valor;
        return this;
    }

    MercadoFalso aoCotar(Resposta<Map<String, BigDecimal>> resposta) {
        this.cotacao = resposta;
        return this;
    }

    MercadoFalso aoCalcularFrete(Resposta<BigDecimal> resposta) {
        this.frete = resposta;
        return this;
    }

    MercadoFalso aoComprar(Resposta<String> resposta) {
        this.compra = resposta;
        return this;
    }

    MercadoFalso indisponivelNaCotacao() {
        return aoCotar(itens -> {
            throw new MercadoIndisponivelException("fora do ar");
        });
    }

    MercadoFalso indisponivelNaCompra() {
        return aoComprar(itens -> {
            throw new MercadoIndisponivelException("fora do ar");
        });
    }

    Map<String, BigDecimal> precosConfigurados() {
        return precos;
    }

    @Override
    public String nome() {
        return nome;
    }

    @Override
    public Map<String, BigDecimal> cotarPrecosUnitarios(Map<String, Integer> itens)
            throws MercadoIndisponivelException {
        chamadasCotar++;
        lotesCotados.add(itens);
        return cotacao.executar(itens);
    }

    @Override
    public BigDecimal frete(Map<String, Integer> itens) throws MercadoIndisponivelException {
        chamadasFrete++;
        return frete.executar(itens);
    }

    @Override
    public String comprar(Map<String, Integer> itens, Map<String, BigDecimal> precosUnitarios)
            throws MercadoIndisponivelException {
        chamadasComprar++;
        lotesComprados.add(itens);
        precosComprados.add(precosUnitarios);
        return compra.executar(itens);
    }
}
