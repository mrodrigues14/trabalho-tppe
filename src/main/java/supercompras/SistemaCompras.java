package supercompras;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

public class SistemaCompras {

    private final List<Mercado> mercados;
    private final PedidoRepositorio repositorio;
    private final Map<String, Map<String, Integer>> listas = new LinkedHashMap<>();

    public SistemaCompras(List<Mercado> mercados, PedidoRepositorio repositorio) {
        this.mercados = semRepeticao(Objects.requireNonNull(mercados, "lista de mercados é obrigatória"));
        this.repositorio = Objects.requireNonNull(repositorio, "repositório é obrigatório");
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
        if (listas.isEmpty()) {
            throw new IllegalStateException("Não há listas pendentes para fechar a rodada");
        }
        Map<String, Integer> lote = agruparLote();
        List<Cotacao> cotacoes = Cotador.cotar(mercados, lote);
        if (cotacoes.isEmpty()) {
            throw new SemCotacaoValidaException("Nenhum mercado apresentou cotação válida");
        }
        CompraConfirmada compra = ExecutorCompra.comprar(cotacoes, lote);
        Map<String, Map<String, Integer>> consumidas = new TreeMap<>(listas);
        listas.clear();
        List<Pedido> pedidos = Fracionamento.gerarPedidos(compra.cotacao(), compra.protocolo(), lote, consumidas);
        salvarTodos(pedidos, compra);
        return new ResultadoRodada(compra.cotacao().nome(), compra.protocolo(), compra.cotacao().total(), pedidos);
    }

    private void salvarTodos(List<Pedido> pedidos, CompraConfirmada compra) {
        List<RuntimeException> falhas = new ArrayList<>();
        for (Pedido pedido : pedidos) {
            try {
                repositorio.salvar(pedido);
            } catch (RuntimeException e) {
                falhas.add(e);
                LogSeguro.aviso("Falha ao salvar o pedido de " + pedido.getCompradorId() + ": "
                        + e.getClass().getName());
            }
        }
        if (!falhas.isEmpty()) {
            PersistenciaException erro = new PersistenciaException("Compra confirmada com " + falhas.size()
                    + " pedido(s) não salvo(s); reconciliar protocolo " + compra.protocolo() + " do mercado "
                    + compra.cotacao().nome(), falhas.get(0));
            for (RuntimeException outra : falhas.subList(1, falhas.size())) {
                erro.addSuppressed(outra);
            }
            throw erro;
        }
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

    private static List<Mercado> semRepeticao(List<Mercado> mercados) {
        Set<Mercado> vistos = Collections.newSetFromMap(new IdentityHashMap<>());
        List<Mercado> unicos = new ArrayList<>();
        for (Mercado m : List.copyOf(mercados)) {
            if (vistos.add(m)) {
                unicos.add(m);
            }
        }
        return Collections.unmodifiableList(unicos);
    }
}
