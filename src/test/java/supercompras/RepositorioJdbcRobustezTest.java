package supercompras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class RepositorioJdbcRobustezTest {

    private Connection real;
    private ConexaoEspiao espiao;

    @Before
    public void abrir() throws SQLException {
        real = DriverManager.getConnection("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        espiao = new ConexaoEspiao(real);
    }

    @After
    public void fechar() throws SQLException {
        real.close();
    }

    private List<Pedido> pedidosDeUmaRodada(String protocolo) {
        MercadoFalso m = new MercadoFalso("M").preco("LEI-0001", "1.00").preco("ARR-0002", "2.00").protocolo(protocolo);
        SistemaCompras sistema = new SistemaCompras(List.of(m), new RepositorioEmMemoria());
        sistema.receberLista("ana", Listas.de("LEI-0001", 1, "ARR-0002", 2));
        sistema.receberLista("bia", Listas.de("LEI-0001", 3));
        return sistema.fecharRodada().getPedidos();
    }

    private void assertTudoFechado() {
        assertTrue("recursos JDBC abertos: " + espiao.recursosAbertos().size(), espiao.recursosAbertos().isEmpty());
        assertEquals("o repositório não é dono da conexão", 0, espiao.fechamentosDaConexao);
    }

    @Test
    public void construtorCriaEsquemaUmaVezEFechaRecursos() {
        PedidoRepositorioJdbc repo = new PedidoRepositorioJdbc(espiao.conexao);
        repo.salvar(pedidosDeUmaRodada("P1").get(0));
        new PedidoRepositorioJdbc(espiao.conexao);
        assertEquals(1, repo.buscarPorComprador("ana").size());
        assertTudoFechado();
    }

    @Test
    public void construtorComConexaoQuebradaLancaPersistenciaComCausaSql() throws SQLException {
        Connection fechada = DriverManager.getConnection("jdbc:h2:mem:" + UUID.randomUUID());
        fechada.close();
        try {
            new PedidoRepositorioJdbc(fechada);
            fail();
        } catch (PersistenciaException e) {
            assertTrue(e.getCause() instanceof SQLException);
        }
    }

    @Test
    public void salvarEBuscarFechamTodosOsRecursosENaoFechamAConexao() {
        PedidoRepositorioJdbc repo = new PedidoRepositorioJdbc(espiao.conexao);
        for (Pedido p : pedidosDeUmaRodada("P1")) {
            repo.salvar(p);
        }
        assertEquals(1, repo.buscarPorComprador("bia").size());
        assertTrue(espiao.recursosCriados() > 0);
        assertTudoFechado();
    }

    @Test
    public void preservaAutoCommitLigado() throws SQLException {
        PedidoRepositorioJdbc repo = new PedidoRepositorioJdbc(espiao.conexao);
        real.setAutoCommit(true);
        repo.salvar(pedidosDeUmaRodada("P1").get(0));
        assertTrue(real.getAutoCommit());
    }

    @Test
    public void preservaAutoCommitDesligado() throws SQLException {
        PedidoRepositorioJdbc repo = new PedidoRepositorioJdbc(espiao.conexao);
        real.setAutoCommit(false);
        repo.salvar(pedidosDeUmaRodada("P1").get(0));
        assertFalse(real.getAutoCommit());
    }

    @Test
    public void falhaSqlViraPersistenciaComCausaERestauraAutoCommit() throws SQLException {
        PedidoRepositorioJdbc repo = new PedidoRepositorioJdbc(espiao.conexao);
        Pedido p = pedidosDeUmaRodada("P1").get(0);
        try (java.sql.Statement s = real.createStatement()) {
            s.execute("DROP TABLE pedido_item");
        }
        for (boolean modo : new boolean[] {true, false}) {
            real.setAutoCommit(modo);
            try {
                repo.salvar(p);
                fail("tabela de itens ausente deveria falhar");
            } catch (PersistenciaException e) {
                assertTrue(e.getCause() instanceof SQLException);
            }
            assertEquals(modo, real.getAutoCommit());
        }
        assertTudoFechado();
    }

    @Test
    public void falhaNosItensDesfazOPedidoInteiro() throws SQLException {
        PedidoRepositorioJdbc repo = new PedidoRepositorioJdbc(espiao.conexao);
        espiao.falharAoPreparar("pedido_item");
        try {
            repo.salvar(pedidosDeUmaRodada("P1").get(0));
            fail();
        } catch (PersistenciaException e) {
            assertNotNull(e.getCause());
        }
        assertTrue(real.getAutoCommit());
        espiao.falharAoPreparar(null);
        assertTrue(repo.buscarPorComprador("ana").isEmpty());
        assertTudoFechado();
    }

    @Test
    public void falhaAoLerAutoCommitViraPersistencia() {
        PedidoRepositorioJdbc repo = new PedidoRepositorioJdbc(espiao.conexao);
        espiao.falharAoLerAutoCommit();
        try {
            repo.salvar(pedidosDeUmaRodada("P1").get(0));
            fail();
        } catch (PersistenciaException e) {
            assertTrue(e.getCause() instanceof SQLException);
        }
    }

    @Test
    public void falhaNaBuscaViraPersistenciaEFechaRecursos() {
        PedidoRepositorioJdbc repo = new PedidoRepositorioJdbc(espiao.conexao);
        repo.salvar(pedidosDeUmaRodada("P1").get(0));
        espiao.falharAoPreparar("FROM pedido_item");
        try {
            repo.buscarPorComprador("ana");
            fail();
        } catch (PersistenciaException e) {
            assertTrue(e.getCause() instanceof SQLException);
        }
        assertTudoFechado();
    }

    @Test
    public void mesmoProtocoloEmDuasRodadasGravaOsDoisPedidos() {
        PedidoRepositorioJdbc repo = new PedidoRepositorioJdbc(espiao.conexao);
        MercadoFalso m = new MercadoFalso("M").preco("LEI-0001", "1.00").protocolo("P1");
        SistemaCompras sistema = new SistemaCompras(List.of(m), repo);
        sistema.receberLista("ana", Listas.de("LEI-0001", 1));
        sistema.fecharRodada();
        sistema.receberLista("ana", Listas.de("LEI-0001", 2));
        sistema.fecharRodada();

        List<Pedido> salvos = repo.buscarPorComprador("ana");
        assertEquals(2, salvos.size());
        assertEquals("P1-ana", salvos.get(0).getId());
        assertEquals("P1-ana", salvos.get(1).getId());
        assertEquals(Integer.valueOf(1), salvos.get(0).getItens().get("LEI-0001"));
        assertEquals(Integer.valueOf(2), salvos.get(1).getItens().get("LEI-0001"));
        assertTudoFechado();
    }
}
