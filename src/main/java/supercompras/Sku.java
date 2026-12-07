package supercompras;

import java.util.Optional;
import java.util.regex.Pattern;

final class Sku implements Comparable<Sku> {

    private static final Pattern FORMATO = Pattern.compile("[A-Z]{3}-[0-9]{4}");

    private final String valor;

    private Sku(String valor) {
        this.valor = valor;
    }

    static Optional<Sku> de(String texto) {
        if (texto == null || !FORMATO.matcher(texto).matches()) {
            return Optional.empty();
        }
        return Optional.of(new Sku(texto));
    }

    String valor() {
        return valor;
    }

    @Override
    public int compareTo(Sku outro) {
        return valor.compareTo(outro.valor);
    }

    @Override
    public boolean equals(Object outro) {
        return outro instanceof Sku && valor.equals(((Sku) outro).valor);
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
