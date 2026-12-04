package supercompras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.fail;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.Test;

public class CompraFailoverTest {

    private final RepositorioEmMemoria repositorio = new RepositorioEmMemoria();

    private MercadoFalso mercado(String nome, String preco) {
        return new MercadoFalso(nome).preco("LEI-0001", preco);
    }

    private SistemaCompras sistema(List<Mercado> mercados) {
        SistemaCompras s = new SistemaCompras(mercados, repositorio);
        s.receberLista("ana", Listas.de("LEI-0001", 2));
        return s;
    }

    @Test
    public void indisponivelNaCompraPassaParaOProximoMaisBarato() {
        MercadoFalso primeiro = mercado("Primeiro", "1.00").indisponivelNaCompra();
        MercadoFalso segundo = mercado("Segundo", "2.00");
        MercadoFalso terceiro = mercado("Terceiro", "3.00");

        ResultadoRodada r = sistema(List.of(terceiro, primeiro, segundo)).fecharRodada();

        assertEquals("Segundo", r.getMercadoVencedor());
        assertEquals("PROTO-Segundo", r.getProtocolo());
        assertEquals(new BigDecimal("4.00"), r.getTotalLote());
        assertEquals("Segundo", r.getPedidos().get(0).getMercado());
        assertEquals(1, primeiro.chamadasComprar);
        assertEquals(1, segundo.chamadasComprar);
        assertEquals(0, terceiro.chamadasComprar);
    }

    @Test
    public void runtimeExceptionOuProtocoloNuloOuEmBrancoContamComoFalha() {
        MercadoFalso a = mercado("A", "1.00").aoComprar(itens -> {
            throw new IllegalStateException("bug do mercado");
        });
        MercadoFalso b = mercado("B", "1.01").protocolo(null);
        MercadoFalso c = mercado("C", "1.02").protocolo("   ");
        MercadoFalso d = mercado("D", "1.03").protocolo("");
        MercadoFalso e = mercado("E", "1.04").protocolo("OK-1");

        ResultadoRodada r = sistema(List.of(a, b, c, d, e)).fecharRodada();

        assertEquals("E", r.getMercadoVencedor());
        assertEquals("OK-1", r.getProtocolo());
        for (MercadoFalso m : List.of(a, b, c, d, e)) {
            assertEquals(1, m.chamadasComprar);
        }
    }

    @Test
    public void errorNaCompraPropagaSemTentarOutroMercado() {
        MercadoFalso a = mercado("A", "1.00").aoComprar(itens -> {
            throw new OutOfMemoryError("simulado");
        });
        MercadoFalso b = mercado("B", "2.00");
        try {
            sistema(List.of(a, b)).fecharRodada();
            fail();
        } catch (OutOfMemoryError esperado) {
        }
        assertEquals(0, b.chamadasComprar);
    }

    @Test
    public void nuncaTentaOMesmoMercadoDuasVezes() {
        MercadoFalso a = mercado("A", "1.00").indisponivelNaCompra();
        try {
            sistema(List.of(a, a)).fecharRodada();
            fail();
        } catch (CompraNaoRealizadaException esperada) {
        }
        assertEquals(1, a.chamadasComprar);
    }

    @Test
    public void loteEPrecosEntreguesNaCompraSaoImutaveisESoComSkusDoLote() {
        MercadoFalso a = mercado("A", "1.00").preco("EXT-9999", "5.00");
        sistema(List.of(a)).fecharRodada();
        Map<String, BigDecimal> precos = a.precosComprados.get(0);
        assertEquals(Map.of("LEI-0001", new BigDecimal("1.00")), precos);
        try {
            precos.put("LEI-0001", BigDecimal.ZERO);
            fail();
        } catch (UnsupportedOperationException esperada) {
        }
        try {
            a.lotesComprados.get(0).put("LEI-0001", 1);
            fail();
        } catch (UnsupportedOperationException esperada) {
        }
    }

    @Test
    public void semCotacaoValidaLancaEMantemAsListasPendentes() {
        MercadoFalso instavel = mercado("Instavel", "1.00").indisponivelNaCotacao();
        SistemaCompras s = sistema(List.of(instavel));
        try {
            s.fecharRodada();
            fail();
        } catch (SemCotacaoValidaException esperada) {
        }
        assertEquals(0, instavel.chamadasComprar);
        instavel.aoCotar(itens -> Map.of("LEI-0001", new BigDecimal("1.00")));
        ResultadoRodada r = s.fecharRodada();
        assertEquals(1, r.getPedidos().size());
    }

    @Test
    public void listaDeMercadosVaziaNaoTemCotacaoValida() {
        try {
            sistema(Collections.emptyList()).fecharRodada();
            fail();
        } catch (SemCotacaoValidaException esperada) {
        }
    }

    @Test
    public void nenhumaCompraAceitaLancaEMantemAsListasPendentes() {
        MercadoFalso a = mercado("A", "1.00").indisponivelNaCompra();
        MercadoFalso b = mercado("B", "2.00").protocolo(null);
        SistemaCompras s = sistema(List.of(a, b));
        try {
            s.fecharRodada();
            fail();
        } catch (CompraNaoRealizadaException esperada) {
        }
        assertEquals(0, repositorio.tentativas.size());
        b.protocolo("P-2");
        ResultadoRodada r = s.fecharRodada();
        assertEquals("B", r.getMercadoVencedor());
        assertEquals(Map.of("LEI-0001", 2), r.getPedidos().get(0).getItens());
    }

    @Test
    public void listaDeMercadosAlteradaDepoisNaoAfetaOSistema() {
        List<Mercado> mercados = new ArrayList<>();
        mercados.add(mercado("A", "1.00"));
        SistemaCompras s = sistema(mercados);
        mercados.clear();
        assertFalse(s.fecharRodada().getPedidos().isEmpty());
    }
}
