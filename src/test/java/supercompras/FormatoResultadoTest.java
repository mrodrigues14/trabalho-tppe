package supercompras;

import static org.junit.Assert.assertEquals;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

public class FormatoResultadoTest {

    private static void assertEscala2(BigDecimal valor) {
        assertEquals("escala de " + valor, 2, valor.scale());
    }

    private ResultadoRodada rodada(String preco, String frete) {
        MercadoFalso m = new MercadoFalso("M").preco("LEI-0001", preco).preco("ARR-0002", preco).frete(frete)
                .protocolo("P-77");
        SistemaCompras sistema = new SistemaCompras(List.of(m), new RepositorioEmMemoria());
        sistema.receberLista("zeca", Listas.de("LEI-0001", 1));
        sistema.receberLista("ana", Listas.de("ARR-0002", 3, "LEI-0001", 2));
        sistema.receberLista("bia.2", Listas.de("ARR-0002", 1));
        sistema.receberLista("bia", Listas.de("LEI-0001", 1));
        return sistema.fecharRodada();
    }

    @Test
    public void todoValorMonetarioTemEscalaDois() {
        for (String[] caso : new String[][] {{"1", "0"}, {"2.5", "3"}, {"0.0100", "0.000"}, {"1E+1", "1E+1"}}) {
            ResultadoRodada r = rodada(caso[0], caso[1]);
            assertEscala2(r.getTotalLote());
            for (Pedido p : r.getPedidos()) {
                assertEscala2(p.getSubtotal());
                assertEscala2(p.getFrete());
                assertEscala2(p.getTotal());
                p.getValoresPorSku().values().forEach(FormatoResultadoTest::assertEscala2);
            }
        }
    }

    @Test
    public void pedidosOrdenadosPorIdentificadorDoComprador() {
        List<String> ordem = new ArrayList<>();
        for (Pedido p : rodada("1.00", "1.00").getPedidos()) {
            ordem.add(p.getCompradorId());
        }
        assertEquals(List.of("ana", "bia", "bia.2", "zeca"), ordem);
    }

    @Test
    public void idDoPedidoEhProtocoloHifenComprador() {
        for (Pedido p : rodada("1.00", "1.00").getPedidos()) {
            assertEquals("P-77-" + p.getCompradorId(), p.getId());
            assertEquals("P-77", p.getProtocolo());
            assertEquals("M", p.getMercado());
        }
    }

    @Test
    public void totalDoLoteEhOTotalDoMercadoVencedor() {
        ResultadoRodada r = rodada("1.005", "0.015");
        assertEquals(new BigDecimal("8.06"), r.getTotalLote());
    }
}
