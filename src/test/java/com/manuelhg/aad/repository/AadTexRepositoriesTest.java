package com.manuelhg.aad.repository;

import com.manuelhg.aad.AadApplication;
import com.manuelhg.aad.model.Product;
import com.manuelhg.aad.model.Sale;
import com.manuelhg.aad.model.Store;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = AadApplication.class)
class AadTexRepositoriesTest {

    @Autowired
    private StoreRepository storeRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private SaleRepository saleRepository;

    @Test
    @DisplayName("Store: CREATE y FIND_BY_ID")
    void testStoreCreateAndFindById() {
        String code = "STORE_REPO_" + System.currentTimeMillis();
        Store created = storeRepository.create(Store.builder()
                .code(code).name("Tienda Repo Test").country("España").region("EMEA").build());

        assertNotNull(created.id());
        Store fetched = storeRepository.findById(created.id());
        assertNotNull(fetched);
        assertEquals("Tienda Repo Test", fetched.name());
    }

    @Test
    @DisplayName("Store: protección contra inyección SQL")
    void testSqlInjectionProtection() {
        String malicious = "' OR '1'='1";
        Store created = storeRepository.create(Store.builder()
                .code("SQLI_" + System.currentTimeMillis())
                .name(malicious).country("España").region("EMEA").build());

        assertEquals(malicious, storeRepository.findById(created.id()).name());
    }

    @Test
    @DisplayName("Store: UPDATE y DELETE")
    void testUpdateAndDelete() {
        Store created = storeRepository.create(Store.builder()
                .code("UPD_" + System.currentTimeMillis())
                .name("Antes").country("España").region("EMEA").build());

        assertTrue(storeRepository.update(Store.builder()
                .id(created.id()).code(created.code())
                .name("Despues").country("Francia").region("EMEA").build()));
        assertEquals("Despues", storeRepository.findById(created.id()).name());

        assertTrue(storeRepository.delete(created.id()));
        assertNull(storeRepository.findById(created.id()));
    }

    @Test
    @DisplayName("Product: CRUD completo")
    void testProductFullCrud() {
        String sku = "SKU-REPO-" + System.currentTimeMillis();

        Product created = productRepository.create(Product.builder()
                .sku(sku).name("Camisa Repo Test").price(new BigDecimal("49.95")).build());
        assertNotNull(created.id());

        Product fetched = productRepository.findById(created.id());
        assertEquals("Camisa Repo Test", fetched.name());
        assertEquals(0, new BigDecimal("49.95").compareTo(fetched.price()));

        assertTrue(productRepository.findAll().stream()
                .anyMatch(p -> p.id().equals(created.id())));

        assertTrue(productRepository.update(Product.builder()
                .id(created.id()).sku(sku).name("Camisa Modificada").price(new BigDecimal("59.95")).build()));
        assertEquals(0, new BigDecimal("59.95")
                .compareTo(productRepository.findById(created.id()).price()));

        assertTrue(productRepository.delete(created.id()));
        assertNull(productRepository.findById(created.id()));
    }

    @Test
    @DisplayName("Sale: CRUD de la cabecera")
    void testSaleCrud() {
        Store store = storeRepository.create(Store.builder()
                .code("SALE_" + System.currentTimeMillis())
                .name("Tienda Ventas").country("España").region("EMEA").build());

        Sale created = saleRepository.create(Sale.builder()
                .storeId(store.id()).total(new BigDecimal("99.90")).build());
        assertNotNull(created.id());

        assertNotNull(saleRepository.findById(created.id()));
        assertTrue(saleRepository.findAll().stream().anyMatch(s -> s.id().equals(created.id())));

        assertTrue(saleRepository.update(Sale.builder()
                .id(created.id()).storeId(store.id()).total(new BigDecimal("120.00")).build()));
        assertEquals(0, new BigDecimal("120.00")
                .compareTo(saleRepository.findById(created.id()).total()));

        assertTrue(saleRepository.delete(created.id()));
        assertNull(saleRepository.findById(created.id()));
        assertFalse(saleRepository.delete(created.id()));   // ya no existe: 0 filas

        storeRepository.delete(store.id());                 // limpieza
    }

    @Test
    @DisplayName("Función PL/pgSQL: total de ventas por tienda")
    void testCalculateTotalSalesByStore() {
        Store store = storeRepository.create(Store.builder()
                .code("FUNC_" + System.currentTimeMillis())
                .name("Tienda Función").country("España").region("EMEA").build());

        // Tienda sin ventas: COALESCE devuelve 0
        assertEquals(0, BigDecimal.ZERO.compareTo(saleRepository.calculateTotalSalesByStore(store.id())));

        saleRepository.create(Sale.builder().storeId(store.id()).total(new BigDecimal("100.00")).build());
        saleRepository.create(Sale.builder().storeId(store.id()).total(new BigDecimal("50.50")).build());

        assertEquals(0, new BigDecimal("150.50")
                .compareTo(saleRepository.calculateTotalSalesByStore(store.id())));

        storeRepository.delete(store.id());                 // borra también sus ventas (CASCADE)
    }
}


