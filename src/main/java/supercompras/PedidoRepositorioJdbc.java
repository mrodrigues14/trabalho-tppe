package supercompras;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class PedidoRepositorioJdbc implements PedidoRepositorio {

    private static final String CRIAR_PEDIDO = "CREATE TABLE IF NOT EXISTS pedido ("
            + "id VARCHAR NOT NULL PRIMARY KEY, comprador_id VARCHAR(30) NOT NULL, mercado VARCHAR NOT NULL, "
            + "protocolo VARCHAR NOT NULL, subtotal NUMERIC(1000, 2) NOT NULL, frete NUMERIC(1000, 2) NOT NULL, "
            + "total NUMERIC(1000, 2) NOT NULL)";
    private static final String CRIAR_ITEM = "CREATE TABLE IF NOT EXISTS pedido_item ("
            + "pedido_id VARCHAR NOT NULL REFERENCES pedido(id), sku VARCHAR(8) NOT NULL, "
            + "quantidade INT NOT NULL, valor NUMERIC(1000, 2) NOT NULL, PRIMARY KEY (pedido_id, sku))";
    private static final String INSERIR_PEDIDO = "INSERT INTO pedido "
            + "(id, comprador_id, mercado, protocolo, subtotal, frete, total) VALUES (?, ?, ?, ?, ?, ?, ?)";
    private static final String INSERIR_ITEM = "INSERT INTO pedido_item (pedido_id, sku, quantidade, valor) "
            + "VALUES (?, ?, ?, ?)";
    private static final String BUSCAR_PEDIDOS = "SELECT id, comprador_id, mercado, protocolo, subtotal, frete, total "
            + "FROM pedido WHERE comprador_id = ? ORDER BY id";
    private static final String BUSCAR_ITENS = "SELECT sku, quantidade, valor FROM pedido_item WHERE pedido_id = ? "
            + "ORDER BY sku";

    private final Connection conexao;

    public PedidoRepositorioJdbc(Connection conexao) {
        this.conexao = conexao;
        try {
            Statement s = conexao.createStatement();
            s.execute(CRIAR_PEDIDO);
            s.execute(CRIAR_ITEM);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void salvar(Pedido p) {
        try {
            try (PreparedStatement ps = conexao.prepareStatement(INSERIR_PEDIDO)) {
                ps.setString(1, p.getId());
                ps.setString(2, p.getCompradorId());
                ps.setString(3, p.getMercado());
                ps.setString(4, p.getProtocolo());
                ps.setBigDecimal(5, p.getSubtotal());
                ps.setBigDecimal(6, p.getFrete());
                ps.setBigDecimal(7, p.getTotal());
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conexao.prepareStatement(INSERIR_ITEM)) {
                for (Map.Entry<String, Integer> e : p.getItens().entrySet()) {
                    ps.setString(1, p.getId());
                    ps.setString(2, e.getKey());
                    ps.setInt(3, e.getValue());
                    ps.setBigDecimal(4, p.getValoresPorSku().get(e.getKey()));
                    ps.executeUpdate();
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public List<Pedido> buscarPorComprador(String compradorId) {
        List<Pedido> r = new ArrayList<>();
        if (!Formatos.compradorValido(compradorId)) {
            return r;
        }
        try (PreparedStatement ps = conexao.prepareStatement(BUSCAR_PEDIDOS)) {
            ps.setString(1, compradorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Pedido p = new Pedido();
                    p.setId(rs.getString("id"));
                    p.setCompradorId(rs.getString("comprador_id"));
                    p.setMercado(rs.getString("mercado"));
                    p.setProtocolo(rs.getString("protocolo"));
                    p.setSubtotal(rs.getBigDecimal("subtotal"));
                    p.setFrete(rs.getBigDecimal("frete"));
                    p.setTotal(rs.getBigDecimal("total"));
                    try (PreparedStatement pi = conexao.prepareStatement(BUSCAR_ITENS)) {
                        pi.setString(1, p.getId());
                        try (ResultSet ri = pi.executeQuery()) {
                            while (ri.next()) {
                                p.getItens().put(ri.getString("sku"), ri.getInt("quantidade"));
                                p.getValoresPorSku().put(ri.getString("sku"), ri.getBigDecimal("valor"));
                            }
                        }
                    }
                    r.add(p);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return r;
    }
}
