package supercompras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.fail;

import java.util.AbstractMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class ListaComprasTest {

    private CapturaLog log;
    private MercadoFalso mercado;
    private SistemaCompras sistema;

    @Before
    public void preparar() {
        log = new CapturaLog();
        mercado = new MercadoFalso("M").preco("LEI-0001", "1.00").preco("ARR-0002", "1.00");
        sistema = new SistemaCompras(List.of(mercado), new RepositorioEmMemoria());
    }

    @After
    public void limpar() {
        log.close();
    }

    private void assertRejeita(String compradorId, Map<String, Integer> itens) {
        try {
            sistema.receberLista(compradorId, itens);
            fail("deveria rejeitar " + itens);
        } catch (EntradaInvalidaException esperada) {
        }
    }

    private Pedido unicoPedido() {
        List<Pedido> pedidos = sistema.fecharRodada().getPedidos();
        assertEquals(1, pedidos.size());
        return pedidos.get(0);
    }

    @Test
    public void rejeitaSkuForaDoFormato() {
        for (String sku : new String[] {"lei-0001", "LEI0001", "LEI-001", "LEI-00011", "LEI-0001\n", "LÉI-0001",
                "LEI-٠٠٠١", " LEI-0001", "LEI_0001", "LE1-0001", ""}) {
            assertRejeita("ana", Listas.de(sku, 1));
        }
    }

    @Test
    public void quantidadeEntreUmENovecentosENoventaENove() {
        assertRejeita("ana", Listas.de("LEI-0001", 0));
        assertRejeita("ana", Listas.de("LEI-0001", -1));
        assertRejeita("ana", Listas.de("LEI-0001", 1000));
        assertRejeita("ana", Listas.de("LEI-0001", Integer.MIN_VALUE));
        sistema.receberLista("ana", Listas.de("LEI-0001", 1));
        sistema.receberLista("bia", Listas.de("LEI-0001", 999));
        assertEquals(2, sistema.fecharRodada().getPedidos().size());
    }

    @Test
    public void listaTemDeUmAVinteItens() {
        assertRejeita("ana", new HashMap<>());
        Map<String, Integer> vinteEUm = new LinkedHashMap<>();
        for (int i = 1; i <= 21; i++) {
            String sku = String.format("LEI-%04d", i);
            vinteEUm.put(sku, 1);
            mercado.preco(sku, "1.00");
        }
        assertRejeita("ana", vinteEUm);
        vinteEUm.remove("LEI-0021");
        sistema.receberLista("ana", vinteEUm);
        assertEquals(20, unicoPedido().getItens().size());
    }

    @Test
    public void mapaChaveOuValorNulosSaoInvalidos() {
        assertRejeita("ana", null);
        Map<String, Integer> chaveNula = new HashMap<>();
        chaveNula.put(null, 1);
        assertRejeita("ana", chaveNula);
        Map<String, Integer> valorNulo = new HashMap<>();
        valorNulo.put("LEI-0001", null);
        assertRejeita("ana", valorNulo);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Test
    public void tiposErradosPorPoluicaoDeHeapSaoInvalidos() {
        Map bruto = new HashMap();
        bruto.put("LEI-0001", "um");
        assertRejeita("ana", bruto);
        Map chaveErrada = new HashMap();
        chaveErrada.put(42, 1);
        assertRejeita("ana", chaveErrada);
    }

    @Test
    public void segundaListaDoMesmoCompradorNaRodadaEhInvalidaEMantemAPrimeira() {
        sistema.receberLista("ana", Listas.de("LEI-0001", 1));
        assertRejeita("ana", Listas.de("ARR-0002", 3));
        assertEquals(Listas.de("LEI-0001", 1), unicoPedido().getItens());
    }

    @Test
    public void listaInvalidaNaoOcupaOComprador() {
        assertRejeita("ana", Listas.de("LEI-0001", 0));
        sistema.receberLista("ana", Listas.de("LEI-0001", 2));
        assertEquals(Listas.de("LEI-0001", 2), unicoPedido().getItens());
    }

    @Test
    public void listaComUmItemInvalidoNaoGuardaNenhumItem() {
        assertRejeita("ana", Listas.de("LEI-0001", 1, "xxx", 1));
        sistema.receberLista("bia", Listas.de("ARR-0002", 1));
        Pedido unico = unicoPedido();
        assertEquals("bia", unico.getCompradorId());
    }

    @Test
    public void mensagemELogNaoRepetemOSkuRejeitado() {
        try {
            sistema.receberLista("ana", Listas.de("SEGREDO-42\r\nFAKE", 1));
            fail();
        } catch (EntradaInvalidaException e) {
            assertFalse(e.getMessage().contains("SEGREDO"));
        }
        List<String> avisos = log.mensagensAPartirDe(Level.WARNING);
        assertEquals(1, avisos.size());
        assertFalse(avisos.get(0).contains("SEGREDO"));
        assertFalse(avisos.get(0).contains("\n"));
    }

    @Test
    public void alterarOMapaDepoisDeEnviadoNaoAfetaAListaGuardada() {
        Map<String, Integer> itens = Listas.de("LEI-0001", 1);
        sistema.receberLista("ana", itens);
        itens.put("LEI-0001", 500);
        itens.put("ARR-0002", 7);
        assertEquals(Listas.de("LEI-0001", 1), unicoPedido().getItens());
    }

    @Test
    public void mapaQueMudaACadaLeituraGuardaExatamenteOQueFoiValidado() {
        Map<String, Integer> traicoeiro = new AbstractMap<String, Integer>() {
            private int leituras;

            @Override
            public Set<Entry<String, Integer>> entrySet() {
                leituras++;
                return leituras == 1 ? Listas.de("LEI-0001", 3).entrySet() : Listas.de("ARR-0002", 5000).entrySet();
            }

            @Override
            public Integer get(Object chave) {
                return 5000;
            }

            @Override
            public int size() {
                return 1;
            }
        };
        sistema.receberLista("ana", traicoeiro);
        assertEquals(Listas.de("LEI-0001", 3), unicoPedido().getItens());
    }

    @Test
    public void mapaQueExplodeNaLeituraEhEntradaInvalida() {
        Map<String, Integer> explosivo = new AbstractMap<String, Integer>() {
            @Override
            public Set<Entry<String, Integer>> entrySet() {
                throw new IllegalStateException("boom");
            }
        };
        assertRejeita("ana", explosivo);
    }

    @Test
    public void mapaInfinitoEhRejeitadoSemTravar() {
        Map<String, Integer> infinito = new AbstractMap<String, Integer>() {
            @Override
            public Set<Entry<String, Integer>> entrySet() {
                return new java.util.AbstractSet<Entry<String, Integer>>() {
                    @Override
                    public java.util.Iterator<Entry<String, Integer>> iterator() {
                        return new java.util.Iterator<Entry<String, Integer>>() {
                            private int n;

                            @Override
                            public boolean hasNext() {
                                return true;
                            }

                            @Override
                            public Entry<String, Integer> next() {
                                n++;
                                return new SimpleEntry<>(String.format("LEI-%04d", n % 10000), 1);
                            }
                        };
                    }

                    @Override
                    public int size() {
                        return 1;
                    }
                };
            }
        };
        assertRejeita("ana", infinito);
    }
}
