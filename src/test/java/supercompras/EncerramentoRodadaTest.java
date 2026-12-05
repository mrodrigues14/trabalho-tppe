package supercompras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.List;

import org.junit.Test;

public class EncerramentoRodadaTest {

    private static final String NOME_HOSTIL = "Mercado 'Bom'; DROP TABLE pedido;--";

    private final MercadoFalso mercado = new MercadoFalso(NOME_HOSTIL).preco("LEI-0001", "1.00").protocolo("PRT-123");

    @Test
    public void fecharSemListasPendentesLancaIllegalStateSemConsultarMercados() {
        SistemaCompras sistema = new SistemaCompras(List.of(mercado), new RepositorioEmMemoria());
        try {
            sistema.fecharRodada();
            fail();
        } catch (IllegalStateException esperada) {
        }
        assertEquals(0, mercado.chamadasCotar);
    }

    @Test
    public void rodadaBemSucedidaConsomeAsListas() {
        SistemaCompras sistema = new SistemaCompras(List.of(mercado), new RepositorioEmMemoria());
        sistema.receberLista("ana", Listas.de("LEI-0001", 1));
        sistema.fecharRodada();
        try {
            sistema.fecharRodada();
            fail();
        } catch (IllegalStateException esperada) {
        }
        sistema.receberLista("ana", Listas.de("LEI-0001", 3));
        assertEquals(Integer.valueOf(3), sistema.fecharRodada().getPedidos().get(0).getItens().get("LEI-0001"));
    }

    @Test
    public void falhaDeUmPedidoNaoImpedeOsDemaisEReportaParaReconciliar() {
        RuntimeException primeira = new IllegalStateException("disco cheio");
        RuntimeException segunda = new PersistenciaException("timeout", new RuntimeException());
        RepositorioEmMemoria repositorio = new RepositorioEmMemoria().falharPara("bia", primeira)
                .falharPara("duda", segunda);
        SistemaCompras sistema = new SistemaCompras(List.of(mercado), repositorio);
        for (String c : new String[] {"duda", "caio", "bia", "ana"}) {
            sistema.receberLista(c, Listas.de("LEI-0001", 1));
        }

        try {
            sistema.fecharRodada();
            fail();
        } catch (PersistenciaException e) {
            assertTrue(e.getMessage().contains("PRT-123"));
            assertTrue(e.getMessage().contains(NOME_HOSTIL));
            assertSame(primeira, e.getCause());
            assertEquals(1, e.getSuppressed().length);
            assertSame(segunda, e.getSuppressed()[0]);
        }
        assertEquals(List.of("ana", "bia", "caio", "duda"), repositorio.tentativas);
        assertEquals(2, repositorio.salvos.size());
        try {
            sistema.fecharRodada();
            fail("as listas já foram consumidas pela compra confirmada");
        } catch (IllegalStateException esperada) {
        }
    }

    @Test
    public void errorNoRepositorioPropaga() {
        SistemaCompras sistema = new SistemaCompras(List.of(mercado), new PedidoRepositorio() {
            @Override
            public void salvar(Pedido pedido) {
                throw new LinkageError("jvm");
            }

            @Override
            public List<Pedido> buscarPorComprador(String compradorId) {
                return List.of();
            }
        });
        sistema.receberLista("ana", Listas.de("LEI-0001", 1));
        try {
            sistema.fecharRodada();
            fail();
        } catch (LinkageError esperado) {
        }
    }
}
