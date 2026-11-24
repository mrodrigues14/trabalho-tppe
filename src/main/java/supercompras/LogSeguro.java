package supercompras;

import java.util.logging.Level;
import java.util.logging.Logger;

final class LogSeguro {

    private static final Logger LOGGER = Logger.getLogger("supercompras");
    private static final int TAMANHO_MAXIMO = 200;
    private static final char SUBSTITUTO = '_';

    private LogSeguro() {
    }

    static String limpar(String texto) {
        if (texto == null) {
            return "(nulo)";
        }
        String recortado = texto.length() > TAMANHO_MAXIMO ? texto.substring(0, TAMANHO_MAXIMO) + "..." : texto;
        StringBuilder limpo = new StringBuilder(recortado.length());
        for (int i = 0; i < recortado.length(); i++) {
            char c = recortado.charAt(i);
            limpo.append(ehSeguro(c) ? c : SUBSTITUTO);
        }
        return limpo.toString();
    }

    static void aviso(String mensagem) {
        LOGGER.log(Level.WARNING, limpar(mensagem));
    }

    private static boolean ehSeguro(char c) {
        int tipo = Character.getType(c);
        return !Character.isISOControl(c)
                && tipo != Character.LINE_SEPARATOR
                && tipo != Character.PARAGRAPH_SEPARATOR
                && tipo != Character.FORMAT
                && tipo != Character.SURROGATE
                && tipo != Character.UNASSIGNED;
    }
}
