package supercompras;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

public class PedidoRepositorioJdbc implements PedidoRepositorio {

    private static final String CRIAR_PEDIDO = "CREATE TABLE IF NOT EXISTS pedido ("
            + "codigo BIGINT AUTO_INCREMENT PRIMARY KEY, id VARCHAR NOT NULL, comprador_id VARCHAR(30) NOT NULL, mercado VARCHAR NOT NULL, "
            + "protocolo VARCHAR NOT NULL, subtotal NUMERIC(1000, 2) NOT NULL, frete NUMERIC(1000, 2) NOT NULL, "
            + "total NUMERIC(1000, 2) NOT NULL)";
    private static final String CRIAR_ITEM = "CREATE TABLE IF NOT EXISTS pedido_item ("
            + "pedido_codigo BIGINT NOT NULL REFERENCES pedido(codigo), sku VARCHAR(8) NOT NULL, "
            + "quantidade INT NOT NULL, valor NUMERIC(1000, 2) NOT NULL, PRIMARY KEY (pedido_codigo, sku))";
    private static final String CRIAR_INDICE_COMPRADOR = "CREATE INDEX IF NOT EXISTS pedido_comprador "
            + "ON pedido(comprador_id)";
    private static final String INSERIR_PEDIDO = "INSERT INTO pedido "
            + "(id, comprador_id, mercado, protocolo, subtotal, frete, total) VALUES (?, ?, ?, ?, ?, ?, ?)";
    private static final String INSERIR_ITEM = "INSERT INTO pedido_item (pedido_codigo, sku, quantidade, valor) "
            + "VALUES (?, ?, ?, ?)";
    private static final String BUSCAR_PEDIDOS = "SELECT codigo, id, comprador_id, mercado, protocolo, subtotal, frete, total "
            + "FROM pedido WHERE comprador_id = ? ORDER BY codigo";
    private static final String BUSCAR_ITENS = "SELECT sku, quantidade, valor FROM pedido_item WHERE pedido_codigo = ? "
            + "ORDER BY sku";

    private interface OperacaoSql {
        void executar() throws SQLException;
    }

    private final Connection conexao;

    public PedidoRepositorioJdbc(Connection conexao) {
        this.conexao = Objects.requireNonNull(conexao, "conexão é obrigatória");
        try (Statement s = conexao.createStatement()) {
            s.execute(CRIAR_PEDIDO);
            s.execute(CRIAR_ITEM);
            s.execute(CRIAR_INDICE_COMPRADOR);
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao criar o esquema de pedidos", e);
        }
    }

    @Override
    public void salvar(Pedido pedido) {
        Objects.requireNonNull(pedido, "pedido é obrigatório");
        emTransacao(() -> {
            long codigo = inserirPedido(pedido);
            inserirItens(codigo, pedido);
        }, "Falha ao salvar o pedido do protocolo " + pedido.getProtocolo());
    }

    @Override
    public List<Pedido> buscarPorComprador(String compradorId) {
        if (!Formatos.compradorValido(compradorId)) {
            return List.of();
        }
        List<Pedido> encontrados = new ArrayList<>();
        try (PreparedStatement ps = conexao.prepareStatement(BUSCAR_PEDIDOS)) {
            ps.setString(1, compradorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    encontrados.add(lerPedido(rs));
                }
            }
        } catch (SQLException e) {
            throw new PersistenciaException("Falha ao buscar pedidos", e);
        }
        return Collections.unmodifiableList(encontrados);
    }

    private void emTransacao(OperacaoSql operacao, String contexto) {
        boolean autoCommitOriginal;
        try {
            autoCommitOriginal = conexao.getAutoCommit();
        } catch (SQLException e) {
            throw new PersistenciaException(contexto, e);
        }
        Throwable falha = null;
        try {
            conexao.setAutoCommit(false);
            operacao.executar();
            conexao.commit();
        } catch (SQLException | RuntimeException | Error e) {
            falha = e;
            desfazer(e);
        }
        try {
            conexao.setAutoCommit(autoCommitOriginal);
        } catch (SQLException e) {
            if (falha == null) {
                falha = e;
            } else {
                falha.addSuppressed(e);
            }
        }
        if (falha instanceof SQLException) {
            throw new PersistenciaException(contexto, falha);
        }
        if (falha instanceof RuntimeException) {
            throw (RuntimeException) falha;
        }
        if (falha instanceof Error) {
            throw (Error) falha;
        }
    }

    private void desfazer(Throwable falha) {
        try {
            conexao.rollback();
        } catch (SQLException e) {
            falha.addSuppressed(e);
        }
    }

    private long inserirPedido(Pedido pedido) throws SQLException {
        try (PreparedStatement ps = conexao.prepareStatement(INSERIR_PEDIDO, new String[] {"codigo"})) {
            ps.setString(1, pedido.getId());
            ps.setString(2, pedido.getCompradorId());
            ps.setString(3, pedido.getMercado());
            ps.setString(4, pedido.getProtocolo());
            ps.setBigDecimal(5, pedido.getSubtotal());
            ps.setBigDecimal(6, pedido.getFrete());
            ps.setBigDecimal(7, pedido.getTotal());
            ps.executeUpdate();
            try (ResultSet chave = ps.getGeneratedKeys()) {
                if (!chave.next()) {
                    throw new SQLException("Banco não devolveu o código do pedido");
                }
                return chave.getLong(1);
            }
        }
    }

    private void inserirItens(long codigo, Pedido pedido) throws SQLException {
        try (PreparedStatement ps = conexao.prepareStatement(INSERIR_ITEM)) {
            for (Map.Entry<String, Integer> item : pedido.getItens().entrySet()) {
                ps.setLong(1, codigo);
                ps.setString(2, item.getKey());
                ps.setInt(3, item.getValue());
                ps.setBigDecimal(4, pedido.getValoresPorSku().get(item.getKey()));
                ps.executeUpdate();
            }
        }
    }

    private Pedido lerPedido(ResultSet rs) throws SQLException {
        String id = rs.getString("id");
        long codigo = rs.getLong("codigo");
        Map<String, Integer> itens = new TreeMap<>();
        Map<String, BigDecimal> valores = new TreeMap<>();
        try (PreparedStatement ps = conexao.prepareStatement(BUSCAR_ITENS)) {
            ps.setLong(1, codigo);
            try (ResultSet ri = ps.executeQuery()) {
                while (ri.next()) {
                    itens.put(ri.getString("sku"), ri.getInt("quantidade"));
                    valores.put(ri.getString("sku"), Dinheiro.arredondar(ri.getBigDecimal("valor")));
                }
            }
        }
        return Pedido.restaurado(id, rs.getString("comprador_id"), rs.getString("mercado"), rs.getString("protocolo"),
                itens, valores, Dinheiro.arredondar(rs.getBigDecimal("subtotal")),
                Dinheiro.arredondar(rs.getBigDecimal("frete")), Dinheiro.arredondar(rs.getBigDecimal("total")));
    }
}
