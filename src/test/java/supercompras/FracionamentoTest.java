package supercompras;

import static org.junit.Assert.assertEquals;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.Test;

public class FracionamentoTest {

    private static BigDecimal r(String valor) {
        return new BigDecimal(valor);
    }

    private static Pedido de(List<Pedido> pedidos, String comprador) {
        for (Pedido p : pedidos) {
            if (p.getCompradorId().equals(comprador)) {
                return p;
            }
        }
        throw new AssertionError("sem pedido para " + comprador);
    }

    @Test
    public void exemploDoApendiceComMaiorResto() {
        MercadoFalso m = new MercadoFalso("M").preco("LEI-0001", "1.4285714285714286");
        SistemaCompras sistema = new SistemaCompras(List.of(m), new RepositorioEmMemoria());
        sistema.receberLista("caio", Listas.de("LEI-0001", 4));
        sistema.receberLista("ana", Listas.de("LEI-0001", 1));
        sistema.receberLista("bia", Listas.de("LEI-0001", 2));

        List<Pedido> pedidos = sistema.fecharRodada().getPedidos();

        assertEquals(r("1.43"), de(pedidos, "ana").getValoresPorSku().get("LEI-0001"));
        assertEquals(r("2.86"), de(pedidos, "bia").getValoresPorSku().get("LEI-0001"));
        assertEquals(r("5.71"), de(pedidos, "caio").getValoresPorSku().get("LEI-0001"));
    }

    @Test
    public void empateDeRestoFavoreceOMenorIdentificador() {
        MercadoFalso m = new MercadoFalso("M").preco("LEI-0001", "0.015");
        SistemaCompras sistema = new SistemaCompras(List.of(m), new RepositorioEmMemoria());
        sistema.receberLista("bia", Listas.de("LEI-0001", 1));
        sistema.receberLista("ana", Listas.de("LEI-0001", 1));

        List<Pedido> pedidos = sistema.fecharRodada().getPedidos();

        assertEquals(r("0.02"), de(pedidos, "ana").getSubtotal());
        assertEquals(r("0.01"), de(pedidos, "bia").getSubtotal());
    }

    @Test
    public void freteEhRepartidoProporcionalmenteAoSubtotal() {
        MercadoFalso m = new MercadoFalso("M").preco("LEI-0001", "1.00").frete("10.00");
        SistemaCompras sistema = new SistemaCompras(List.of(m), new RepositorioEmMemoria());
        sistema.receberLista("ana", Listas.de("LEI-0001", 1));
        sistema.receberLista("bia", Listas.de("LEI-0001", 3));

        List<Pedido> pedidos = sistema.fecharRodada().getPedidos();

        assertEquals(r("2.50"), de(pedidos, "ana").getFrete());
        assertEquals(r("7.50"), de(pedidos, "bia").getFrete());
        assertEquals(r("3.50"), de(pedidos, "ana").getTotal());
        assertEquals(r("10.50"), de(pedidos, "bia").getTotal());
    }

    @Test
    public void naoCriaNemPerdeCentavos() {
        MercadoFalso m = new MercadoFalso("M").preco("LEI-0001", "0.333").preco("ARR-0002", "1.117")
                .preco("FEI-0003", "0.07").frete("0.07");
        SistemaCompras sistema = new SistemaCompras(List.of(m), new RepositorioEmMemoria());
        sistema.receberLista("ana", Listas.de("LEI-0001", 1, "ARR-0002", 7));
        sistema.receberLista("bia", Listas.de("LEI-0001", 2, "FEI-0003", 1));
        sistema.receberLista("caio", Listas.de("LEI-0001", 4, "ARR-0002", 3, "FEI-0003", 5));
        sistema.receberLista("duda", Listas.de("FEI-0003", 999));

        ResultadoRodada resultado = sistema.fecharRodada();

        BigDecimal somaTotais = BigDecimal.ZERO;
        BigDecimal somaLei = BigDecimal.ZERO;
        for (Pedido p : resultado.getPedidos()) {
            somaTotais = somaTotais.add(p.getTotal());
            somaLei = somaLei.add(p.getValoresPorSku().getOrDefault("LEI-0001", BigDecimal.ZERO));
            BigDecimal somaValores = BigDecimal.ZERO;
            for (BigDecimal v : p.getValoresPorSku().values()) {
                somaValores = somaValores.add(v);
            }
            assertEquals(somaValores, p.getSubtotal());
            assertEquals(p.getSubtotal().add(p.getFrete()), p.getTotal());
        }
        assertEquals(resultado.getTotalLote(), somaTotais);
        assertEquals(r("2.33"), somaLei);
    }

    @Test
    public void cadaCompradorRecebeExatamenteOQuePediu() {
        MercadoFalso m = new MercadoFalso("M").preco("LEI-0001", "1.00").preco("ARR-0002", "2.00");
        SistemaCompras sistema = new SistemaCompras(List.of(m), new RepositorioEmMemoria());
        sistema.receberLista("ana", Listas.de("LEI-0001", 1));
        sistema.receberLista("bia", Listas.de("ARR-0002", 2, "LEI-0001", 3));

        List<Pedido> pedidos = sistema.fecharRodada().getPedidos();

        assertEquals(Map.of("LEI-0001", 1), de(pedidos, "ana").getItens());
        assertEquals(Map.of("LEI-0001", 3, "ARR-0002", 2), de(pedidos, "bia").getItens());
        assertEquals(Map.of("LEI-0001", r("1.00")), de(pedidos, "ana").getValoresPorSku());
    }
}
