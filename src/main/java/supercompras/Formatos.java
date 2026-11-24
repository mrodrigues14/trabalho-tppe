package supercompras;

import java.util.regex.Pattern;

final class Formatos {

    private static final Pattern COMPRADOR = Pattern.compile("[a-z0-9][a-z0-9_.-]{2,29}");
    private static final Pattern SKU = Pattern.compile("[A-Z]{3}-[0-9]{4}");

    private Formatos() {
    }

    static boolean compradorValido(String compradorId) {
        return compradorId != null && COMPRADOR.matcher(compradorId).matches();
    }

    static boolean skuValido(String sku) {
        return sku != null && SKU.matcher(sku).matches();
    }
}
