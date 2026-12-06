package supercompras;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

final class ConexaoEspiao {

    private final Connection real;
    private final Set<Object> abertos = Collections.newSetFromMap(new IdentityHashMap<>());
    private final List<String> criados = new ArrayList<>();
    private String falharAoPrepararSqlCom;
    private boolean falharAoLerAutoCommit;
    int fechamentosDaConexao;
    final Connection conexao;

    ConexaoEspiao(Connection real) {
        this.real = real;
        this.conexao = (Connection) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {Connection.class}, this::naConexao);
    }

    ConexaoEspiao falharAoPreparar(String trechoDoSql) {
        this.falharAoPrepararSqlCom = trechoDoSql;
        return this;
    }

    ConexaoEspiao falharAoLerAutoCommit() {
        this.falharAoLerAutoCommit = true;
        return this;
    }

    synchronized Set<Object> recursosAbertos() {
        return Collections.unmodifiableSet(abertos);
    }

    synchronized int recursosCriados() {
        return criados.size();
    }

    private Object naConexao(Object proxy, Method metodo, Object[] args) throws Throwable {
        String nome = metodo.getName();
        if (nome.equals("close")) {
            fechamentosDaConexao++;
            return null;
        }
        if (nome.equals("getAutoCommit") && falharAoLerAutoCommit) {
            throw new SQLException("autocommit indisponível");
        }
        if (nome.equals("prepareStatement") && falharAoPrepararSqlCom != null
                && String.valueOf(args[0]).contains(falharAoPrepararSqlCom)) {
            throw new SQLException("falha simulada ao preparar");
        }
        return rastrear(chamar(real, metodo, args));
    }

    private Object rastrear(Object resultado) {
        if (resultado instanceof PreparedStatement) {
            return envolver(resultado, PreparedStatement.class);
        }
        if (resultado instanceof Statement) {
            return envolver(resultado, Statement.class);
        }
        if (resultado instanceof ResultSet) {
            return envolver(resultado, ResultSet.class);
        }
        return resultado;
    }

    private synchronized Object envolver(Object alvo, Class<?> tipo) {
        Object[] proxy = new Object[1];
        proxy[0] = Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {tipo},
                (InvocationHandler) (p, metodo, args) -> {
                    if (metodo.getName().equals("close")) {
                        synchronized (this) {
                            abertos.remove(proxy[0]);
                        }
                    }
                    return rastrear(chamar(alvo, metodo, args));
                });
        abertos.add(proxy[0]);
        criados.add(tipo.getSimpleName());
        return proxy[0];
    }

    private static Object chamar(Object alvo, Method metodo, Object[] args) throws Throwable {
        try {
            return metodo.invoke(alvo, args);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }
}
