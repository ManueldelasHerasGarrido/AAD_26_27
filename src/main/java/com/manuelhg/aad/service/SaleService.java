package com.manuelhg.aad.service;

import com.manuelhg.aad.config.PostgresqlDriver;
import com.manuelhg.aad.model.Sale;
import com.manuelhg.aad.model.SaleDetail;
import com.manuelhg.aad.repository.SaleRepository;
import com.manuelhg.aad.repository.StoreRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SaleService {

    private final PostgresqlDriver driver;
    private final StoreRepository storeRepository;
    private final SaleRepository saleRepository;

    public Sale processSale(Integer storeId, List<SaleDetail> details) {
        // 1. Validaciones (antes de abrir la transacción: no hace falta una conexión para esto)
        if (storeRepository.findById(storeId) == null) {
            throw new IllegalArgumentException("La tienda no existe: " + storeId);
        }
        if (details == null || details.isEmpty()) {
            throw new IllegalArgumentException("La venta debe tener al menos una línea");
        }

        // 2. Total = suma(cantidad * precio unitario)
        BigDecimal total = details.stream()
                .map(d -> d.unitPrice().multiply(BigDecimal.valueOf(d.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 3. Transacción manual: UNA conexión para toda la venta
        Connection conn = null;
        try {
            conn = driver.getConnection();
            conn.setAutoCommit(false);                                   // BEGIN

            Sale header = saleRepository.createHeader(conn,
                    Sale.builder().storeId(storeId).total(total).build());
            saleRepository.createDetails(conn, header.id(), details);

            conn.commit();                                               // COMMIT
            return header;

        } catch (SQLException | RuntimeException e) {
            rollbackQuietly(conn);                                       // ROLLBACK
            throw new RuntimeException("Venta fallida, rollback ejecutado", e);

        } finally {
            closeQuietly(conn);
        }
    }

    public BigDecimal getTotalSalesByStore(Integer storeId) {
        return saleRepository.calculateTotalSalesByStore(storeId);
    }

    private void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException ex) {
                System.err.println("Error en rollback: " + ex.getMessage());
            }
        }
    }

    private void closeQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.setAutoCommit(true);   // devolver la conexión en su estado normal
                conn.close();
            } catch (SQLException ex) {
                System.err.println("Error cerrando la conexión: " + ex.getMessage());
            }
        }
    }
}


