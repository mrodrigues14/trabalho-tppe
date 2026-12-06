package supercompras;

import static org.junit.Assert.fail;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.List;
import java.util.UUID;

import org.junit.Test;

public class ImutabilidadeTest {

    private static void assertImutavel(Runnable alteracao) {
        try {
            alteracao.run();
            fail("deveria ser imutável");
        } catch (UnsupportedOperationException esperada) {
        }
    }

    private static void assertPedidoImutavel(Pedido p) {
        assertImutavel(() -> p.getItens().put("LEI-0001", 999));
        assertImutavel(() -> p.getItens().clear());
        assertImutavel(() -> p.getValoresPorSku().put("LEI-0001", BigDecimal.ZERO));
        assertImutavel(() -> p.getValoresPorSku().entrySet().iterator().next().setValue(BigDecimal.ZERO));
    }

    private ResultadoRodada rodada(PedidoRepositorio repositorio) {
        MercadoFalso m = new MercadoFalso("M").preco("LEI-0001", "1.00");
        SistemaCompras sistema = new SistemaCompras(List.of(m), repositorio);
        sistema.receberLista("ana", Listas.de("LEI-0001", 1));
        sistema.receberLista("bia", Listas.de("LEI-0001", 2));
        return sistema.fecharRodada();
    }

    @Test
    public void resultadoEPedidosNaoPodemSerAlterados() {
        ResultadoRodada r = rodada(new RepositorioEmMemoria());
        assertImutavel(() -> r.getPedidos().clear());
        assertImutavel(() -> r.getPedidos().add(r.getPedidos().get(0)));
        assertImutavel(() -> r.getPedidos().set(0, r.getPedidos().get(1)));
        for (Pedido p : r.getPedidos()) {
            assertPedidoImutavel(p);
        }
    }

    @Test
    public void pedidosLidosDoBancoNaoPodemSerAlterados() throws Exception {
        try (Connection c = DriverManager.getConnection("jdbc:h2:mem:" + UUID.randomUUID())) {
            PedidoRepositorioJdbc repo = new PedidoRepositorioJdbc(c);
            rodada(repo);
            List<Pedido> lidos = repo.buscarPorComprador("ana");
            assertImutavel(() -> lidos.clear());
            assertPedidoImutavel(lidos.get(0));
        }
    }
}
