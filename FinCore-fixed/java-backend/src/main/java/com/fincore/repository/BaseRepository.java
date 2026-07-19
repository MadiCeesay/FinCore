package com.fincore.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

/**
 * Generic base repository – Generics demonstration.
 * All FinCore repositories extend this interface, picking up
 * standard CRUD operations typed to their entity and ID.
 */
@NoRepositoryBean
public interface BaseRepository<T, ID> extends JpaRepository<T, ID> {
}
