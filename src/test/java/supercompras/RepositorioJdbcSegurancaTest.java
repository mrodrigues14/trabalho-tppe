package supercompras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.UUID;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class RepositorioJdbcSegurancaTest {

    private Connection conexao;
    private PedidoRepositorioJdbc repositorio;

    @Before
    public void abrir() throws SQLException {
        conexao = DriverManager.getConnection("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        repositorio = new PedidoRepositorioJdbc(conexao);
    }

    @After
    public void fechar() throws SQLException {
        conexao.close();
    }

    private ResultadoRodada rodada(String nomeMercado, String protocolo, String preco) {
        MercadoFalso m = new MercadoFalso(nomeMercado).preco("LEI-0001", preco).preco("ARR-0002", preco)
                .frete("1.00").protocolo(protocolo);
        SistemaCompras sistema = new SistemaCompras(List.of(m), repositorio);
        sistema.receberLista("ana", Listas.de("LEI-0001", 2, "ARR-0002", 1));
        sistema.receberLista("bia", Listas.de("LEI-0001", 1));
        return sistema.fecharRodada();
    }

    private int contarPedidos() throws SQLException {
        try (Statement s = conexao.createStatement(); ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM pedido")) {
            rs.next();
            return rs.getInt(1);
        }
    }

    @Test
    public void gravaELeDadosHostisLiteralmente() {
        String nome = "Mercado d'Ávila\"; DELETE FROM pedido; -- \\ %_   🛒";
        String protocolo = "P'1); DROP TABLE pedido_item; --";
        Pedido gravado = rodada(nome, protocolo, "1.10").getPedidos().get(0);

        List<Pedido> lidos = repositorio.buscarPorComprador("ana");

        assertEquals(1, lidos.size());
        Pedido lido = lidos.get(0);
        assertEquals(protocolo + "-ana", lido.getId());
        assertEquals("ana", lido.getCompradorId());
        assertEquals(nome, lido.getMercado());
        assertEquals(protocolo, lido.getProtocolo());
        assertEquals(gravado.getItens(), lido.getItens());
        assertEquals(gravado.getValoresPorSku(), lido.getValoresPorSku());
        assertEquals(gravado.getSubtotal(), lido.getSubtotal());
        assertEquals(gravado.getFrete(), lido.getFrete());
        assertEquals(gravado.getTotal(), lido.getTotal());
    }

    @Test
    public void nomesEValoresGrandesCabemNoBanco() {
        String nomeLongo = "M".repeat(5000);
        Pedido gravado = rodada(nomeLongo, "P".repeat(3000), "98765432109876543210.99").getPedidos().get(0);
        Pedido lido = repositorio.buscarPorComprador("ana").get(0);
        assertEquals(nomeLongo, lido.getMercado());
        assertEquals(new BigDecimal("197530864219753086421.98"), lido.getValoresPorSku().get("LEI-0001"));
        assertEquals(gravado.getTotal(), lido.getTotal());
    }

    @Test
    public void buscaComInjecaoNaoDevolvePedidosDeOutrosNemAlteraOBanco() throws SQLException {
        rodada("M", "P1", "1.00");
        int antes = contarPedidos();
        for (String ataque : new String[] {"x' OR '1'='1", "' OR 1=1 --", "ana' --", "ana'; DELETE FROM pedido; --",
                "%", "_na", "an%", "ANA", null, "", "ana\n"}) {
            List<Pedido> encontrados;
            try {
                encontrados = repositorio.buscarPorComprador(ataque);
            } catch (EntradaInvalidaException rejeitada) {
                continue;
            }
            assertTrue("vazou pedidos para " + ataque, encontrados.isEmpty());
        }
        assertEquals(antes, contarPedidos());
        assertEquals(1, repositorio.buscarPorComprador("bia").size());
    }

    @Test
    public void buscaDeCompradorSemPedidosDevolveListaVazia() {
        rodada("M", "P1", "1.00");
        assertTrue(repositorio.buscarPorComprador("caio").isEmpty());
        assertFalse(repositorio.buscarPorComprador("ana").isEmpty());
    }
}
