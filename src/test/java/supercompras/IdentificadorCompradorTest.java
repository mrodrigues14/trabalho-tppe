package supercompras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.Arrays;
import java.util.List;
import java.util.logging.Level;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class IdentificadorCompradorTest {

    private CapturaLog log;
    private SistemaCompras sistema;

    @Before
    public void preparar() {
        log = new CapturaLog();
        MercadoFalso m = new MercadoFalso("M").preco("LEI-0001", "1.00");
        sistema = new SistemaCompras(List.of(m), new RepositorioEmMemoria());
    }

    @After
    public void limpar() {
        log.close();
    }

    @Test
    public void aceitaIdentificadoresNoFormato() {
        for (String id : Arrays.asList("ana", "a1_", "0ab", "ana.maria-2", "abcdefghijklmnopqrstuvwxyz0123")) {
            sistema.receberLista(id, Listas.de("LEI-0001", 1));
        }
        assertEquals(5, sistema.fecharRodada().getPedidos().size());
    }

    @Test
    public void rejeitaIdentificadoresForaDoFormato() {
        List<String> invalidos = Arrays.asList(null, "", "ab", "abcdefghijklmnopqrstuvwxyz01234", "Ana", "ana maria",
                " ana", "ana ", "joão", "ana\n", "ana\r\nx", "_ana", ".ana", "-ana", "an٣a", "ana\t", "ANA",
                "ana@x", "ana;drop", "ａna");
        for (String id : invalidos) {
            try {
                sistema.receberLista(id, Listas.de("LEI-0001", 1));
                fail("deveria rejeitar: " + id);
            } catch (EntradaInvalidaException esperada) {
            }
        }
    }

    @Test
    public void mensagemELogNaoRepetemOIdentificadorRejeitado() {
        String atacante = "X' OR 1=1;--\nINFO: admin";
        try {
            sistema.receberLista(atacante, Listas.de("LEI-0001", 1));
            fail();
        } catch (EntradaInvalidaException e) {
            assertFalse(e.getMessage().contains("OR 1=1"));
        }
        List<String> avisos = log.mensagensAPartirDe(Level.WARNING);
        assertEquals(1, avisos.size());
        assertFalse(avisos.get(0).contains("OR 1=1"));
        assertFalse(avisos.get(0).contains("\n"));
        assertFalse(avisos.get(0).contains("\r"));
    }

    @Test
    public void rejeicaoNaoDeixaRastro() {
        try {
            sistema.receberLista("Ana", Listas.de("LEI-0001", 1));
            fail();
        } catch (EntradaInvalidaException esperada) {
        }
        sistema.receberLista("ana", Listas.de("LEI-0001", 1));
        assertEquals(1, sistema.fecharRodada().getPedidos().size());
    }

    @Test
    public void naoEscreveEntradaNaSaidaPadrao() {
        java.io.PrintStream original = System.out;
        java.io.ByteArrayOutputStream saida = new java.io.ByteArrayOutputStream();
        System.setOut(new java.io.PrintStream(saida));
        try {
            sistema.receberLista("ana", Listas.de("LEI-0001", 1));
        } finally {
            System.setOut(original);
        }
        assertTrue(saida.toString().isEmpty());
    }
}
