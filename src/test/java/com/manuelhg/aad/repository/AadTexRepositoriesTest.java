package com.manuelhg.aad.repository;

import com.manuelhg.aad.AadApplication;
import com.manuelhg.aad.model.Store;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = AadApplication.class)
class AadTexRepositoriesTest {


    @Autowired
    private StoreRepository storeRepository;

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
}


