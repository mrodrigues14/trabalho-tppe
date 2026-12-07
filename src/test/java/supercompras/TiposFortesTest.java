package supercompras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.TreeSet;

import org.junit.Test;

public class TiposFortesTest {

    @Test
    public void compradorIdSoExisteNoFormatoDaRn01() {
        assertTrue(CompradorId.de("ana.souza_1").isPresent());
        for (String invalido : new String[] {null, "", "an", "Ana", "ana\n", " ana", "joão", "٣٣٣", "_ana"}) {
            assertFalse(String.valueOf(invalido), CompradorId.de(invalido).isPresent());
        }
    }

    @Test
    public void skuSoExisteNoFormatoDaRn02() {
        assertTrue(Sku.de("LEI-0001").isPresent());
        for (String invalido : new String[] {null, "", "lei-0001", "LEI-001", "LEI-0001\n", "LEI0001", "LEI-٠٠٠١"}) {
            assertFalse(String.valueOf(invalido), Sku.de(invalido).isPresent());
        }
    }

    @Test
    public void valorIgualEhObjetoIgual() {
        assertEquals(CompradorId.de("ana").get(), CompradorId.de("ana").get());
        assertEquals(CompradorId.de("ana").get().hashCode(), CompradorId.de("ana").get().hashCode());
        assertNotEquals(CompradorId.de("ana").get(), CompradorId.de("bia").get());
        assertEquals(Sku.de("LEI-0001").get(), Sku.de("LEI-0001").get());
        assertNotEquals(Sku.de("LEI-0001").get(), Sku.de("ARR-0002").get());
    }

    @Test
    public void ordemIgualADoTextoParaDesempateEOrdenacao() {
        TreeSet<CompradorId> ids = new TreeSet<>();
        for (String s : List.of("caio", "ana", "bia", "ana2", "a-b", "a.b", "a_b")) {
            ids.add(CompradorId.de(s).get());
        }
        TreeSet<String> textos = new TreeSet<>(List.of("caio", "ana", "bia", "ana2", "a-b", "a.b", "a_b"));
        assertEquals(List.copyOf(textos), ids.stream().map(CompradorId::valor).toList());
    }

    @Test
    public void valorDevolveOTextoOriginal() {
        Optional<Sku> sku = Sku.de("ARR-0002");
        assertEquals("ARR-0002", sku.get().valor());
        assertEquals("ana", CompradorId.de("ana").get().valor());
    }
}
