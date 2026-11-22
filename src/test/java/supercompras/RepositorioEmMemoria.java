package supercompras;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class RepositorioEmMemoria implements PedidoRepositorio {

    final List<Pedido> salvos = new ArrayList<>();
    final List<String> tentativas = new ArrayList<>();
    private final Map<String, RuntimeException> falhas = new HashMap<>();

    RepositorioEmMemoria falharPara(String compradorId, RuntimeException falha) {
        falhas.put(compradorId, falha);
        return this;
    }

    @Override
    public void salvar(Pedido pedido) {
        tentativas.add(pedido.getCompradorId());
        RuntimeException falha = falhas.get(pedido.getCompradorId());
        if (falha != null) {
            throw falha;
        }
        salvos.add(pedido);
    }

    @Override
    public List<Pedido> buscarPorComprador(String compradorId) {
        List<Pedido> encontrados = new ArrayList<>();
        for (Pedido p : salvos) {
            if (p.getCompradorId().equals(compradorId)) {
                encontrados.add(p);
            }
        }
        return encontrados;
    }
}
