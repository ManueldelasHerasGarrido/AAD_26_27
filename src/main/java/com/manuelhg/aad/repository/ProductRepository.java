package com.manuelhg.aad.repository;

import com.manuelhg.aad.config.PostgresqlDriver;
import com.manuelhg.aad.model.Product;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class ProductRepository implements CrudRepository<Product, Integer> {

    private final PostgresqlDriver driver;

    private Product map(ResultSet rs) throws SQLException {
        return Product.builder()
                .id(rs.getInt("id_producto"))
                .sku(rs.getString("sku"))
                .name(rs.getString("nombre"))
                .price(rs.getBigDecimal("precio"))
                .build();
    }

    @Override
    public Product create(Product product) {
        String sql = "INSERT INTO producto (sku, nombre, precio) VALUES (?, ?, ?)";
        try (Connection conn = driver.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, product.sku());
            ps.setString(2, product.name());
            ps.setBigDecimal(3, product.price());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return Product.builder()
                        .id(keys.getInt("id_producto"))
                        .sku(product.sku())
                        .name(product.name())
                        .price(product.price())
                        .build();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error insertando el producto", e);
        }
    }

    @Override
    public Product findById(Integer id) {
        String sql = "SELECT id_producto, sku, nombre, precio FROM producto WHERE id_producto = ?";
        try (Connection conn = driver.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error buscando el producto " + id, e);
        }
    }

    @Override
    public List<Product> findAll() {
        String sql = "SELECT id_producto, sku, nombre, precio FROM producto";
        List<Product> products = new ArrayList<>();
        try (Connection conn = driver.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                products.add(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error listando productos", e);
        }
        return products;
    }

    @Override
    public boolean update(Product product) {
        String sql = "UPDATE producto SET sku = ?, nombre = ?, precio = ? WHERE id_producto = ?";
        try (Connection conn = driver.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, product.sku());
            ps.setString(2, product.name());
            ps.setBigDecimal(3, product.price());
            ps.setInt(4, product.id());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Error actualizando el producto", e);
        }
    }

    @Override
    public boolean delete(Integer id) {
        String sql = "DELETE FROM producto WHERE id_producto = ?";
        try (Connection conn = driver.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Error borrando el producto " + id, e);
        }
    }
}


