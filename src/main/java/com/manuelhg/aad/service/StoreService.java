package com.manuelhg.aad.service;

import com.manuelhg.aad.model.Store;
import com.manuelhg.aad.repository.StoreRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StoreService {

    private final StoreRepository storeRepository;

    public Store createStore(Store store) {
        if (store.code() == null || store.code().isBlank()) {
            throw new IllegalArgumentException("El código de la tienda es obligatorio");
        }
        return storeRepository.create(store);
    }

    public Store getStoreById(Integer id) {
        return storeRepository.findById(id);
    }

    public List<Store> getAllStores() {
        return storeRepository.findAll();
    }

    public boolean updateStore(Store store) {
        return storeRepository.update(store);
    }

    public boolean deleteStore(Integer id) {
        return storeRepository.delete(id);
    }
}


