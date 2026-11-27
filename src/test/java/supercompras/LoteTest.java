package supercompras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import java.util.List;
import java.util.Map;

import org.junit.Test;

public class LoteTest {

    private void assertImutavel(Map<String, Integer> lote) {
        try {
            lote.put("LEI-0001", 1);
            fail("lote deveria ser imutável");
        } catch (UnsupportedOperationException esperada) {
        }
        try {
            lote.clear();
            fail("lote deveria ser imutável");
        } catch (UnsupportedOperationException esperada) {
        }
    }

    @Test
    public void loteSomaAsQuantidadesPorSku() {
        MercadoFalso m = new MercadoFalso("M").preco("LEI-0001", "1.00").preco("ARR-0002", "1.00");
        SistemaCompras sistema = new SistemaCompras(List.of(m), new RepositorioEmMemoria());
        sistema.receberLista("ana", Listas.de("LEI-0001", 2, "ARR-0002", 1));
        sistema.receberLista("bia", Listas.de("LEI-0001", 5));

        sistema.fecharRodada();

        assertEquals(Listas.de("ARR-0002", 1, "LEI-0001", 7), m.lotesCotados.get(0));
    }

    @Test
    public void loteEntregueAosMercadosEhImutavel() {
        MercadoFalso m = new MercadoFalso("M").preco("LEI-0001", "1.00");
        SistemaCompras sistema = new SistemaCompras(List.of(m), new RepositorioEmMemoria());
        sistema.receberLista("ana", Listas.de("LEI-0001", 2));

        sistema.fecharRodada();

        assertImutavel(m.lotesCotados.get(0));
        assertImutavel(m.lotesComprados.get(0));
    }

    @Test
    public void mercadoQueTentaAlterarOLoteNaoAfetaOsDemais() {
        MercadoFalso vandalo = new MercadoFalso("A-Vandalo").aoCotar(itens -> {
            itens.put("LEI-0001", 999);
            return Map.of();
        });
        MercadoFalso honesto = new MercadoFalso("B-Honesto").preco("LEI-0001", "1.00");
        SistemaCompras sistema = new SistemaCompras(List.of(vandalo, honesto), new RepositorioEmMemoria());
        sistema.receberLista("ana", Listas.de("LEI-0001", 2));

        ResultadoRodada r = sistema.fecharRodada();

        assertEquals("B-Honesto", r.getMercadoVencedor());
        assertEquals(Listas.de("LEI-0001", 2), honesto.lotesCotados.get(0));
        assertEquals(Integer.valueOf(2), r.getPedidos().get(0).getItens().get("LEI-0001"));
    }
}
