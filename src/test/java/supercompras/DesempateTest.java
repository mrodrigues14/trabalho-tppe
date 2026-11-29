package supercompras;

import static org.junit.Assert.assertEquals;

import java.util.List;

import org.junit.Test;

public class DesempateTest {

    private String vencedor(List<Mercado> mercados) {
        SistemaCompras sistema = new SistemaCompras(mercados, new RepositorioEmMemoria());
        sistema.receberLista("ana", Listas.de("LEI-0001", 1));
        return sistema.fecharRodada().getMercadoVencedor();
    }

    @Test
    public void empateVaiParaOMenorNomeIndependenteDaOrdem() {
        MercadoFalso beta = new MercadoFalso("Beta").preco("LEI-0001", "1.00").frete("1.00");
        MercadoFalso alfa = new MercadoFalso("Alfa").preco("LEI-0001", "1.50").frete("0.50");
        assertEquals("Alfa", vencedor(List.of(beta, alfa)));
        assertEquals("Alfa", vencedor(List.of(alfa, beta)));
    }

    @Test
    public void empateEhAvaliadoDepoisDoArredondamento() {
        MercadoFalso beta = new MercadoFalso("Beta").preco("LEI-0001", "1.000");
        MercadoFalso alfa = new MercadoFalso("Alfa").preco("LEI-0001", "1.004");
        assertEquals("Alfa", vencedor(List.of(beta, alfa)));
    }

    @Test
    public void desempateUsaStringCompareTo() {
        MercadoFalso minusculo = new MercadoFalso("alfa").preco("LEI-0001", "1.00");
        MercadoFalso maiusculo = new MercadoFalso("Zeta").preco("LEI-0001", "1.00");
        assertEquals("Zeta", vencedor(List.of(minusculo, maiusculo)));
    }
}
