package supercompras;

import java.util.List;
import java.util.Map;

final class ExecutorCompra {

    private ExecutorCompra() {
    }

    static CompraConfirmada comprar(List<Cotacao> cotacoesDaMaisBarata, Map<String, Integer> lote) {
        for (Cotacao cotacao : cotacoesDaMaisBarata) {
            String protocolo;
            try {
                protocolo = cotacao.mercado().comprar(lote, cotacao.precos());
            } catch (MercadoIndisponivelException | RuntimeException e) {
                registrarRecusa(cotacao, "falha na compra (" + e.getClass().getName() + ")");
                continue;
            }
            if (protocolo == null || protocolo.isBlank()) {
                registrarRecusa(cotacao, "protocolo nulo ou em branco");
                continue;
            }
            return new CompraConfirmada(cotacao, protocolo);
        }
        throw new CompraNaoRealizadaException("Nenhum mercado com cotação válida confirmou a compra");
    }

    private static void registrarRecusa(Cotacao cotacao, String motivo) {
        LogSeguro.aviso("Compra não realizada em " + LogSeguro.limpar(cotacao.nome()) + ": " + motivo);
    }
}
