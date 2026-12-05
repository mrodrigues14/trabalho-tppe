package supercompras;

final class CompraConfirmada {

    private final Cotacao cotacao;
    private final String protocolo;

    CompraConfirmada(Cotacao cotacao, String protocolo) {
        this.cotacao = cotacao;
        this.protocolo = protocolo;
    }

    Cotacao cotacao() {
        return cotacao;
    }

    String protocolo() {
        return protocolo;
    }
}
