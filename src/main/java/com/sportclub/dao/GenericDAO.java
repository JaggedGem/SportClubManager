package com.sportclub.dao;

import java.util.List;
import java.util.Optional;

public interface GenericDAO<T> {
    List<T> findAll();

    Optional<T> findById(int id);

    void create(T entity);

    void update(T entity);

    void delete(int id);
}
