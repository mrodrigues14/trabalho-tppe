package supercompras;

final class ValidadorEntrada {

    private ValidadorEntrada() {
    }

    static String validarComprador(String compradorId) {
        if (!Formatos.compradorValido(compradorId)) {
            throw rejeitar("identificador de comprador fora do formato");
        }
        return compradorId;
    }

    static EntradaInvalidaException rejeitar(String motivo) {
        LogSeguro.aviso("Lista de compras rejeitada: " + motivo);
        return new EntradaInvalidaException("Lista de compras rejeitada: " + motivo);
    }
}
