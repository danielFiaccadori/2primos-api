package com.lucas._primos.repository;

import com.lucas._primos.domain.StoreConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StoreConfigRepository extends JpaRepository<StoreConfig, Long> {

    Optional<StoreConfig> findFirstByOrderByIdAsc();
}
