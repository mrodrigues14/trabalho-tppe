package supercompras;

import static org.junit.Assert.assertEquals;

import java.math.BigDecimal;
import java.util.List;

import org.junit.Test;

public class TotalMercadoTest {

    private ResultadoRodada rodada(List<Mercado> mercados, Object... itens) {
        SistemaCompras sistema = new SistemaCompras(mercados, new RepositorioEmMemoria());
        sistema.receberLista("ana", Listas.de(itens));
        return sistema.fecharRodada();
    }

    @Test
    public void freteEntraNoTotalQueDecideOVencedor() {
        MercadoFalso precoBaixoFreteAlto = new MercadoFalso("A").preco("LEI-0001", "1.00").frete("10.00");
        MercadoFalso precoAltoSemFrete = new MercadoFalso("B").preco("LEI-0001", "2.00").frete("0");
        ResultadoRodada r = rodada(List.of(precoBaixoFreteAlto, precoAltoSemFrete), "LEI-0001", 2);
        assertEquals("B", r.getMercadoVencedor());
        assertEquals(new BigDecimal("4.00"), r.getTotalLote());
    }

    @Test
    public void totalArredondaCadaLinhaEOFreteComHalfEven() {
        MercadoFalso m = new MercadoFalso("M").preco("LEI-0001", "0.125").preco("ARR-0002", "0.135")
                .preco("FEI-0003", "0.333").frete("0.005");
        ResultadoRodada r = rodada(List.of(m), "LEI-0001", 1, "ARR-0002", 1, "FEI-0003", 3);
        assertEquals(new BigDecimal("1.26"), r.getTotalLote());
    }

    @Test
    public void arredondamentoPorLinhaPodeMudarOVencedor() {
        MercadoFalso porLinhaMaisBarato = new MercadoFalso("Zeta").preco("LEI-0001", "0.125").preco("ARR-0002", "0.125");
        MercadoFalso brutoMaisBarato = new MercadoFalso("Alfa").preco("LEI-0001", "0.235").preco("ARR-0002", "0.01");
        ResultadoRodada r = rodada(List.of(brutoMaisBarato, porLinhaMaisBarato), "LEI-0001", 1, "ARR-0002", 1);
        assertEquals("Zeta", r.getMercadoVencedor());
        assertEquals(new BigDecimal("0.24"), r.getTotalLote());
    }

    @Test
    public void precosComMuitasCasasEQuantidadeGrande() {
        MercadoFalso m = new MercadoFalso("M").preco("LEI-0001", "0.0123456789").frete("1.999");
        ResultadoRodada r = rodada(List.of(m), "LEI-0001", 999);
        assertEquals(new BigDecimal("14.33"), r.getTotalLote());
    }

    @Test
    public void valoresAbsurdosNaoPerdemPrecisao() {
        MercadoFalso m = new MercadoFalso("M").preco("LEI-0001", "12345678901234567890.01").frete("0.01");
        ResultadoRodada r = rodada(List.of(m), "LEI-0001", 999);
        assertEquals(new BigDecimal("12333333222333333322120.00"), r.getTotalLote());
    }
}
