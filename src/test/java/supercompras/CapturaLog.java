package supercompras;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

final class CapturaLog extends Handler implements AutoCloseable {

    private final List<LogRecord> registros = new ArrayList<>();

    CapturaLog() {
        setLevel(Level.ALL);
        Logger.getLogger("").addHandler(this);
    }

    @Override
    public synchronized void publish(LogRecord registro) {
        registros.add(registro);
    }

    synchronized List<LogRecord> registros() {
        return new ArrayList<>(registros);
    }

    synchronized List<String> mensagensAPartirDe(Level nivel) {
        List<String> mensagens = new ArrayList<>();
        for (LogRecord r : registros) {
            if (r.getLevel().intValue() >= nivel.intValue()) {
                mensagens.add(textoCompleto(r));
            }
        }
        return mensagens;
    }

    synchronized String tudo() {
        StringBuilder sb = new StringBuilder();
        for (LogRecord r : registros) {
            sb.append(textoCompleto(r)).append('\u0000');
        }
        return sb.toString();
    }

    private static String textoCompleto(LogRecord r) {
        String texto = new java.util.logging.SimpleFormatter().formatMessage(r);
        if (r.getThrown() != null) {
            texto += " " + r.getThrown();
        }
        return texto;
    }

    @Override
    public void flush() {
    }

    @Override
    public void close() {
        Logger.getLogger("").removeHandler(this);
    }
}
