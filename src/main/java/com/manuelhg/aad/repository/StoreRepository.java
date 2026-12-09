package com.manuelhg.aad.repository;

import com.manuelhg.aad.config.PostgresqlDriver;
import com.manuelhg.aad.model.Store;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class StoreRepository implements CrudRepository<Store, Integer> {

    private final PostgresqlDriver driver;

    private Store map(ResultSet rs) throws SQLException {
        return Store.builder()
                .id(rs.getInt("id_tienda"))
                .code(rs.getString("codigo"))
                .name(rs.getString("nombre"))
                .country(rs.getString("pais"))
                .region(rs.getString("region"))
                .build();
    }

    @Override
    public Store create(Store store) {
        String sql = "INSERT INTO tienda (codigo, nombre, pais, region) VALUES (?, ?, ?, ?)";
        try (Connection conn = driver.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, store.code());
            ps.setString(2, store.name());
            ps.setString(3, store.country());
            ps.setString(4, store.region());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return Store.builder()
                        .id(keys.getInt("id_tienda"))
                        .code(store.code())
                        .name(store.name())
                        .country(store.country())
                        .region(store.region())
                        .build();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error insertando la tienda", e);
        }
    }

    @Override
    public Store findById(Integer id) {
        String sql = "SELECT id_tienda, codigo, nombre, pais, region FROM tienda WHERE id_tienda = ?";
        try (Connection conn = driver.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error buscando la tienda " + id, e);
        }
    }

    @Override
    public List<Store> findAll() {
        String sql = "SELECT id_tienda, codigo, nombre, pais, region FROM tienda";
        List<Store> stores = new ArrayList<>();
        try (Connection conn = driver.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                stores.add(map(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error listando tiendas", e);
        }
        return stores;
    }

    @Override
    public boolean update(Store store) {
        String sql = "UPDATE tienda SET codigo = ?, nombre = ?, pais = ?, region = ? WHERE id_tienda = ?";
        try (Connection conn = driver.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, store.code());
            ps.setString(2, store.name());
            ps.setString(3, store.country());
            ps.setString(4, store.region());
            ps.setInt(5, store.id());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Error actualizando la tienda", e);
        }
    }

    @Override
    public boolean delete(Integer id) {
        String sql = "DELETE FROM tienda WHERE id_tienda = ?";
        try (Connection conn = driver.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Error borrando la tienda " + id, e);
        }
    }
}


