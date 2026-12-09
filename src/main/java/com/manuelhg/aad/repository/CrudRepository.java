package com.manuelhg.aad.repository;

import java.util.List;

//T es el tipo de entidad (Store) y ID es el tipo de su clave (Integer)
//Todos los repos cumplirán este mismo contrato.
public interface CrudRepository<T, ID> {
    T create(T entity);

    T findById(ID id);  //devuelve null si no existe

    List<T> findAll();

    boolean update(T entity);   //true si se modificó alguna fila

    boolean delete(ID id);  //true si se borró alguna fila
}
