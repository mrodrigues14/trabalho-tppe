package supercompras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.math.BigDecimal;
import java.util.List;

import org.junit.Test;

public class CaracterizacaoLegadoTest {

    private final RepositorioEmMemoria repositorio = new RepositorioEmMemoria();

    private static void assertValor(String esperado, BigDecimal atual) {
        assertEquals("esperado " + esperado + " mas veio " + atual, 0, new BigDecimal(esperado).compareTo(atual));
    }

    @Test
    public void mercadoMaisBaratoVenceECompraOLote() {
        MercadoFalso caro = new MercadoFalso("Caro").preco("LEI-0001", "5.00");
        MercadoFalso barato = new MercadoFalso("Barato").preco("LEI-0001", "4.00");
        SistemaCompras sistema = new SistemaCompras(List.of(caro, barato), repositorio);
        sistema.receberLista("ana", Listas.de("LEI-0001", 2));

        ResultadoRodada r = sistema.fecharRodada();

        assertEquals("Barato", r.getMercadoVencedor());
        assertEquals("PROTO-Barato", r.getProtocolo());
        assertEquals(1, barato.chamadasComprar);
        assertEquals(0, caro.chamadasComprar);
    }

    @Test
    public void pedidoTemIdFormadoPorProtocoloEComprador() {
        MercadoFalso m = new MercadoFalso("M").preco("LEI-0001", "1.00");
        SistemaCompras sistema = new SistemaCompras(List.of(m), repositorio);
        sistema.receberLista("ana", Listas.de("LEI-0001", 1));

        Pedido p = sistema.fecharRodada().getPedidos().get(0);

        assertEquals("PROTO-M-ana", p.getId());
        assertEquals("ana", p.getCompradorId());
        assertEquals("M", p.getMercado());
    }

    @Test
    public void valorPorSkuEhPrecoVezesQuantidadeDoComprador() {
        MercadoFalso m = new MercadoFalso("M").preco("LEI-0001", "2.50").preco("ARR-0001", "10.00");
        SistemaCompras sistema = new SistemaCompras(List.of(m), repositorio);
        sistema.receberLista("ana", Listas.de("LEI-0001", 2, "ARR-0001", 1));

        Pedido p = sistema.fecharRodada().getPedidos().get(0);

        assertValor("5.00", p.getValoresPorSku().get("LEI-0001"));
        assertValor("10.00", p.getValoresPorSku().get("ARR-0001"));
        assertValor("15.00", p.getSubtotal());
    }

    @Test
    public void freteEhDivididoIgualmenteEntreOsCompradores() {
        MercadoFalso m = new MercadoFalso("M").preco("LEI-0001", "1.00").frete("10.00");
        SistemaCompras sistema = new SistemaCompras(List.of(m), repositorio);
        sistema.receberLista("ana", Listas.de("LEI-0001", 1));
        sistema.receberLista("bia", Listas.de("LEI-0001", 9));

        List<Pedido> pedidos = sistema.fecharRodada().getPedidos();

        assertValor("5.00", pedidos.get(0).getFrete());
        assertValor("5.00", pedidos.get(1).getFrete());
    }

    @Test
    public void segundaListaDoMesmoCompradorSubstituiAPrimeira() {
        MercadoFalso m = new MercadoFalso("M").preco("LEI-0001", "1.00").preco("ARR-0001", "1.00");
        SistemaCompras sistema = new SistemaCompras(List.of(m), repositorio);
        sistema.receberLista("ana", Listas.de("LEI-0001", 1));
        sistema.receberLista("ana", Listas.de("ARR-0001", 3));

        Pedido p = sistema.fecharRodada().getPedidos().get(0);

        assertEquals(Listas.de("ARR-0001", 3), p.getItens());
    }

    @Test
    public void listaNulaEhIgnoradaEmSilencio() {
        MercadoFalso m = new MercadoFalso("M").preco("LEI-0001", "1.00");
        SistemaCompras sistema = new SistemaCompras(List.of(m), repositorio);
        sistema.receberLista("ana", null);
        sistema.receberLista("bia", Listas.de("LEI-0001", 1));

        assertEquals(1, sistema.fecharRodada().getPedidos().size());
    }

    @Test
    public void mercadoIndisponivelNaCotacaoEhIgnorado() {
        MercadoFalso fora = new MercadoFalso("Fora").indisponivelNaCotacao();
        MercadoFalso ok = new MercadoFalso("Ok").preco("LEI-0001", "9.00");
        SistemaCompras sistema = new SistemaCompras(List.of(fora, ok), repositorio);
        sistema.receberLista("ana", Listas.de("LEI-0001", 1));

        assertEquals("Ok", sistema.fecharRodada().getMercadoVencedor());
    }

    @Test
    public void cadaPedidoEhEntregueAoRepositorio() {
        MercadoFalso m = new MercadoFalso("M").preco("LEI-0001", "1.00");
        SistemaCompras sistema = new SistemaCompras(List.of(m), repositorio);
        sistema.receberLista("ana", Listas.de("LEI-0001", 1));
        sistema.receberLista("bia", Listas.de("LEI-0001", 2));

        sistema.fecharRodada();

        assertEquals(2, repositorio.salvos.size());
    }

    @Test
    public void rodadaSemListasDevolveResultadoSemPedidos() {
        MercadoFalso m = new MercadoFalso("M").preco("LEI-0001", "1.00");
        SistemaCompras sistema = new SistemaCompras(List.of(m), repositorio);
        sistema.receberLista("ana", Listas.de("LEI-0001", 1));
        sistema.fecharRodada();

        ResultadoRodada segunda = sistema.fecharRodada();

        assertTrue(segunda.getPedidos().isEmpty());
    }
}
