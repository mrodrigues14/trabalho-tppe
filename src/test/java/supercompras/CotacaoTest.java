package supercompras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class CotacaoTest {

    private CapturaLog log;
    private MercadoFalso referencia;

    @Before
    public void preparar() {
        log = new CapturaLog();
        referencia = new MercadoFalso("Referencia").preco("LEI-0001", "9.00").preco("ARR-0002", "9.00");
    }

    @After
    public void limpar() {
        log.close();
    }

    private ResultadoRodada rodadaCom(Mercado suspeito) {
        SistemaCompras sistema = new SistemaCompras(List.of(suspeito, referencia), new RepositorioEmMemoria());
        sistema.receberLista("ana", Listas.de("LEI-0001", 2, "ARR-0002", 1));
        return sistema.fecharRodada();
    }

    private void assertDesqualificado(Mercado suspeito) {
        assertEquals("Referencia", rodadaCom(suspeito).getMercadoVencedor());
    }

    private MercadoFalso barato(String nome) {
        return new MercadoFalso(nome).preco("LEI-0001", "1.00").preco("ARR-0002", "1.00");
    }

    @Test
    public void mercadoBaratoEValidoVence() {
        assertEquals("Barato", rodadaCom(barato("Barato")).getMercadoVencedor());
    }

    @Test
    public void nomeNuloOuEmBrancoDesqualifica() {
        assertDesqualificado(barato(null));
        assertDesqualificado(barato(""));
        assertDesqualificado(barato("   "));
        assertDesqualificado(barato("\t\n"));
    }

    @Test
    public void nomeQueLancaRuntimeExceptionDesqualifica() {
        assertDesqualificado(new MercadoFalso("x") {
            @Override
            public String nome() {
                throw new IllegalStateException("sem nome");
            }
        });
    }

    @Test
    public void falhaPrevistaOuInesperadaNaCotacaoDesqualifica() {
        assertDesqualificado(barato("A").indisponivelNaCotacao());
        assertDesqualificado(barato("B").aoCotar(itens -> {
            throw new NullPointerException();
        }));
        assertDesqualificado(barato("C").aoCalcularFrete(itens -> {
            throw new MercadoIndisponivelException("frete fora do ar");
        }));
        assertDesqualificado(barato("D").aoCalcularFrete(itens -> {
            throw new ArithmeticException();
        }));
    }

    @Test
    public void errorDaJvmNuncaEhCapturado() {
        Error erro = new StackOverflowError("jvm");
        try {
            rodadaCom(barato("A").aoCotar(itens -> {
                throw erro;
            }));
            fail("Error deveria propagar");
        } catch (StackOverflowError e) {
            assertSame(erro, e);
        }
        try {
            rodadaCom(barato("B").aoCalcularFrete(itens -> {
                throw new AssertionError("frete");
            }));
            fail("Error deveria propagar");
        } catch (AssertionError esperado) {
            assertEquals("frete", esperado.getMessage());
        }
    }

    @Test
    public void mapaDePrecosNuloDesqualifica() {
        assertDesqualificado(barato("A").aoCotar(itens -> null));
    }

    @Test
    public void skuAusenteSignificaQueNaoTemOItemEDesqualifica() {
        assertDesqualificado(new MercadoFalso("Incompleto").preco("LEI-0001", "0.01"));
    }

    @Test
    public void precoNuloOuAbaixoDeUmCentavoDesqualifica() {
        assertDesqualificado(barato("A").aoCotar(itens -> {
            Map<String, BigDecimal> p = new HashMap<>();
            p.put("LEI-0001", null);
            p.put("ARR-0002", BigDecimal.ONE);
            return p;
        }));
        assertDesqualificado(barato("B").preco("LEI-0001", "0.00999"));
        assertDesqualificado(barato("C").preco("LEI-0001", "0"));
        assertDesqualificado(barato("D").preco("LEI-0001", "-1.00"));
    }

    @Test
    public void precoDeUmCentavoComQualquerEscalaEChavesExtrasSaoValidos() {
        MercadoFalso m = new MercadoFalso("Valido").preco("LEI-0001", "0.01").preco("ARR-0002", "0.0100000001")
                .preco("XYZ-9999", "-5");
        assertEquals("Valido", rodadaCom(m).getMercadoVencedor());
    }

    @Test
    public void freteNuloOuNegativoDesqualificaEZeroEhPermitido() {
        assertDesqualificado(barato("A").frete((String) null));
        assertDesqualificado(barato("B").frete("-0.01"));
        assertEquals("C", rodadaCom(barato("C").frete("0")).getMercadoVencedor());
    }

    @Test
    public void cotaPrecosAntesDoFrete() {
        List<String> ordem = new ArrayList<>();
        MercadoFalso m = barato("M");
        m.aoCotar(itens -> {
            ordem.add("cotar");
            return new HashMap<>(m.precosConfigurados());
        }).aoCalcularFrete(itens -> {
            ordem.add("frete");
            return BigDecimal.ONE;
        });
        rodadaCom(m);
        assertEquals(List.of("cotar", "frete"), ordem.subList(0, 2));
    }

    @Test
    public void precosValemNoInstanteEmQueOMercadoDevolve() {
        Map<String, BigDecimal> devolvido = new HashMap<>();
        MercadoFalso m = new MercadoFalso("Mutante").aoCotar(itens -> {
            devolvido.put("LEI-0001", new BigDecimal("1.00"));
            devolvido.put("ARR-0002", new BigDecimal("1.00"));
            return devolvido;
        }).aoCalcularFrete(itens -> {
            devolvido.put("LEI-0001", new BigDecimal("1000.00"));
            devolvido.remove("ARR-0002");
            return BigDecimal.ZERO;
        });
        ResultadoRodada r = rodadaCom(m);
        assertEquals("Mutante", r.getMercadoVencedor());
        assertEquals(0, new BigDecimal("1.00").compareTo(m.precosComprados.get(0).get("LEI-0001")));
        assertEquals(0, new BigDecimal("2.00").compareTo(r.getPedidos().get(0).getValoresPorSku().get("LEI-0001")));
    }

    @Test
    public void desqualificacaoEhRegistradaEmUmaLinhaSemQuebrarOLog() {
        rodadaCom(barato("Mau\nSEVERE: invasao\r ").aoCotar(itens -> null));
        List<String> avisos = log.mensagensAPartirDe(Level.INFO);
        assertFalse(avisos.isEmpty());
        for (String aviso : avisos) {
            assertFalse(aviso.contains("\n"));
            assertFalse(aviso.contains("\r"));
            assertFalse(aviso.contains(" "));
        }
        assertTrue(log.tudo().contains("Mau"));
    }

    @Test
    public void nomeConsultadoUmaVezPorMercado() {
        int[] chamadas = {0};
        MercadoFalso volatil = new MercadoFalso("x") {
            @Override
            public String nome() {
                chamadas[0]++;
                return chamadas[0] == 1 ? "Volatil" : null;
            }
        };
        volatil.preco("LEI-0001", "1.00").preco("ARR-0002", "1.00");
        ResultadoRodada r = rodadaCom(volatil);
        assertEquals("Volatil", r.getMercadoVencedor());
        assertEquals("Volatil", r.getPedidos().get(0).getMercado());
    }
}
