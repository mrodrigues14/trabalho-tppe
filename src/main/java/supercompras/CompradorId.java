package supercompras;

import java.util.Optional;
import java.util.regex.Pattern;

final class CompradorId implements Comparable<CompradorId> {

    private static final Pattern FORMATO = Pattern.compile("[a-z0-9][a-z0-9_.-]{2,29}");

    private final String valor;

    private CompradorId(String valor) {
        this.valor = valor;
    }

    static Optional<CompradorId> de(String texto) {
        if (texto == null || !FORMATO.matcher(texto).matches()) {
            return Optional.empty();
        }
        return Optional.of(new CompradorId(texto));
    }

    String valor() {
        return valor;
    }

    @Override
    public int compareTo(CompradorId outro) {
        return valor.compareTo(outro.valor);
    }

    @Override
    public boolean equals(Object outro) {
        return outro instanceof CompradorId && valor.equals(((CompradorId) outro).valor);
    }

    @Override
    public int hashCode() {
        return valor.hashCode();
    }

    @Override
    public String toString() {
        return valor;
    }
}
