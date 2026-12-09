package com.manuelhg.aad.repository;

import com.manuelhg.aad.config.PostgresqlDriver;
import com.manuelhg.aad.model.Sale;
import com.manuelhg.aad.model.SaleDetail;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class SaleRepository implements CrudRepository<Sale, Integer> {

    private final PostgresqlDriver driver;

    private Sale map(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("fecha_venta");
        return Sale.builder()
                .id(rs.getInt("id_venta"))
                .storeId(rs.getInt("id_tienda"))
                .saleDate(ts == null ? null : ts.toLocalDateTime())
                .total(rs.getBigDecimal("total"))
                .build();
    }

    // ---------- Operaciones que participan en una transacción (reciben la Connection) ----------

    public Sale createHeader(Connection conn, Sale sale) throws SQLException {
        String sql = "INSERT INTO venta (id_tienda, fecha_venta, total) VALUES (?, ?, ?)";
        LocalDateTime date = sale.saleDate() != null ? sale.saleDate() : LocalDateTime.now();
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, sale.storeId());
            ps.setTimestamp(2, Timestamp.valueOf(date));
            ps.setBigDecimal(3, sale.total());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return Sale.builder()
                        .id(keys.getInt("id_venta"))
                        .storeId(sale.storeId())
                        .saleDate(date)
                        .total(sale.total())
                        .build();
            }
        }
    }

    public void createDetails(Connection conn, Integer saleId, List<SaleDetail> details) throws SQLException {
        String sql = "INSERT INTO detalle_venta (id_venta, id_producto, cantidad, precio_unitario) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (SaleDetail d : details) {
                ps.setInt(1, saleId);
                ps.setInt(2, d.productId());
                ps.setInt(3, d.quantity());
                ps.setBigDecimal(4, d.unitPrice());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    // ---------- CRUD (cada método abre y cierra su propia conexión) ----------

    @Override
    public Sale create(Sale sale) {
        try (Connection conn = driver.getConnection()) {
            return createHeader(conn, sale);
        } catch (SQLException e) {
            throw new RuntimeException("Error insertando la venta", e);
        }
    }

    @Override
    public Sale findById(Integer id) {
        String sql = "SELECT id_venta, id_tienda, fecha_venta, total FROM venta WHERE id_venta = ?";
        try (Connection conn = driver.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error buscando la venta " + id, e);
        }
    }

    @Override
    public List<Sale> findAll() {
        String sql = "SELECT id_venta, id_tienda, fecha_venta, total FROM venta ORDER BY id_venta";
        List<Sale> sales = new ArrayList<>();
        try (Connection conn = driver.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                sales.add(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error listando ventas", e);
        }
        return sales;
    }

    @Override
    public boolean update(Sale sale) {
        String sql = "UPDATE venta SET id_tienda = ?, total = ? WHERE id_venta = ?";
        try (Connection conn = driver.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, sale.storeId());
            ps.setBigDecimal(2, sale.total());
            ps.setInt(3, sale.id());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Error actualizando la venta", e);
        }
    }

    @Override
    public boolean delete(Integer id) {
        String sql = "DELETE FROM venta WHERE id_venta = ?";
        try (Connection conn = driver.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Error borrando la venta " + id, e);
        }
    }

    // ---------- Función almacenada PL/pgSQL ----------

    public BigDecimal calculateTotalSalesByStore(Integer storeId) {
        String sql = "{ ? = call calcular_total_ventas_tienda(?) }";
        try (Connection conn = driver.getConnection();
             CallableStatement cs = conn.prepareCall(sql)) {
            cs.registerOutParameter(1, Types.NUMERIC);   // 1er ?: valor que devuelve la función
            cs.setInt(2, storeId);                       // 2º ?: parámetro de entrada
            cs.execute();
            return cs.getBigDecimal(1);
        } catch (SQLException e) {
            throw new RuntimeException("Error invocando calcular_total_ventas_tienda", e);
        }
    }
}


