package com.manuelhg.aad.service;

import com.manuelhg.aad.AadApplication;
import com.manuelhg.aad.config.PostgresqlDriver;
import com.manuelhg.aad.model.Product;
import com.manuelhg.aad.model.Sale;
import com.manuelhg.aad.model.SaleDetail;
import com.manuelhg.aad.model.Store;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = AadApplication.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AadTexServicesTest {

    private static Store activeStore;
    private static Product activeProduct1;
    private static Product activeProduct2;

    @Autowired
    private PostgresqlDriver postgresqlDriver;
    @Autowired
    private StoreService storeService;
    @Autowired
    private ProductService productService;
    @Autowired
    private SaleService saleService;

    @Test
    @Order(1)
    @DisplayName("01. StoreService: gestión de tiendas")
    void testStoreService() {
        String code = "SVC_" + System.currentTimeMillis();
        Store created = storeService.createStore(Store.builder()
                .code(code).name("Zara Sol Service").country("España").region("EMEA").build());
        assertNotNull(created.id());

        assertEquals("Zara Sol Service", storeService.getStoreById(created.id()).name());
        assertTrue(storeService.getAllStores().stream().anyMatch(s -> s.id().equals(created.id())));

        assertTrue(storeService.updateStore(Store.builder()
                .id(created.id()).code(code).name("Zara Sol Renovada")
                .country("España").region("EMEA").build()));

        activeStore = storeService.getStoreById(created.id());
        assertEquals("Zara Sol Renovada", activeStore.name());
    }

    @Test
    @Order(2)
    @DisplayName("02. ProductService: catálogo")
    void testProductService() {
        long now = System.currentTimeMillis();
        activeProduct1 = productService.createProduct(Product.builder()
                .sku("SKU-SVC-1-" + now).name("Abrigo Lana").price(new BigDecimal("120.00")).build());
        activeProduct2 = productService.createProduct(Product.builder()
                .sku("SKU-SVC-2-" + now).name("Bufanda Sostenible").price(new BigDecimal("25.00")).build());

        assertNotNull(activeProduct1.id());
        assertNotNull(activeProduct2.id());
        assertTrue(productService.getAllProducts().size() >= 2);
    }

    @Test
    @Order(3)
    @DisplayName("03. SaleService: venta correcta (COMMIT)")
    void testProcessSaleCommit() throws Exception {
        // (1 x 120.00) + (2 x 25.00) = 170.00
        List<SaleDetail> details = List.of(
                SaleDetail.builder().productId(activeProduct1.id()).quantity(1)
                        .unitPrice(activeProduct1.price()).build(),
                SaleDetail.builder().productId(activeProduct2.id()).quantity(2)
                        .unitPrice(activeProduct2.price()).build());

        Sale sale = saleService.processSale(activeStore.id(), details);

        assertNotNull(sale.id());
        assertEquals(0, new BigDecimal("170.00").compareTo(sale.total()));

        try (Connection conn = postgresqlDriver.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT COUNT(*) FROM detalle_venta WHERE id_venta = ?")) {
            ps.setInt(1, sale.id());
            try (ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                assertEquals(2, rs.getInt(1));
            }
        }
    }

    @Test
    @Order(4)
    @DisplayName("04. SaleService: ROLLBACK si falla una línea")
    void testProcessSaleRollback() throws Exception {
        int before = countSales();

        Integer invalidProductId = 999999;   // no existe: viola la FK de detalle_venta
        List<SaleDetail> details = List.of(
                SaleDetail.builder().productId(activeProduct1.id()).quantity(1)
                        .unitPrice(activeProduct1.price()).build(),
                SaleDetail.builder().productId(invalidProductId).quantity(1)
                        .unitPrice(new BigDecimal("50.00")).build());

        assertThrows(RuntimeException.class,
                () -> saleService.processSale(activeStore.id(), details));

        assertEquals(before, countSales(),
                "El rollback debe deshacer también la cabecera de la venta");
    }

    @Test
    @Order(5)
    @DisplayName("05. SaleService: función PL/pgSQL de totales")
    void testGetTotalSalesByStore() {
        BigDecimal total = saleService.getTotalSalesByStore(activeStore.id());
        assertEquals(0, new BigDecimal("170.00").compareTo(total));
    }

    @Test
    @Order(6)
    @DisplayName("06. SaleService: tienda inexistente no crea nada")
    void testProcessSaleStoreNotFound() throws Exception {
        int before = countSales();
        List<SaleDetail> details = List.of(
                SaleDetail.builder().productId(activeProduct1.id()).quantity(1)
                        .unitPrice(activeProduct1.price()).build());

        assertThrows(IllegalArgumentException.class,
                () -> saleService.processSale(999999, details));
        assertEquals(before, countSales());
    }

    private int countSales() throws Exception {
        try (Connection conn = postgresqlDriver.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM venta")) {
            rs.next();
            return rs.getInt(1);
        }
    }
}


