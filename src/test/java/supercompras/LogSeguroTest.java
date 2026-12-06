package supercompras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.logging.Level;

import org.junit.Test;

public class LogSeguroTest {

    @Test
    public void removeQuebrasDeLinhaEControles() {
        assertEquals("a_b_c_d_e_f_g", LogSeguro.limpar("a\nb\rc d e\u0085f\tg"));
        assertEquals("x__y", LogSeguro.limpar("x\u001b‎y"));
    }

    @Test
    public void nuloViraMarcadorETextoLongoEhRecortado() {
        assertEquals("(nulo)", LogSeguro.limpar(null));
        assertTrue(LogSeguro.limpar("a".repeat(10_000)).length() < 300);
    }

    @Test
    public void preservaTextoComumComAcentos() {
        assertEquals("Mercado São João 'Bom'; 10%", LogSeguro.limpar("Mercado São João 'Bom'; 10%"));
    }

    @Test
    public void avisoGeraUmUnicoRegistroWarningEmUmaLinha() {
        try (CapturaLog log = new CapturaLog()) {
            LogSeguro.aviso("linha1\nSEVERE: forjada");
            assertEquals(1, log.registros().size());
            assertEquals(Level.WARNING, log.registros().get(0).getLevel());
            assertEquals("linha1_SEVERE: forjada", log.registros().get(0).getMessage());
        }
    }
}
