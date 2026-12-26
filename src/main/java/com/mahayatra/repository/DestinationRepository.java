package com.mahayatra.repository;

import com.mahayatra.entity.Destination;
import com.mahayatra.enums.DestinationCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DestinationRepository extends JpaRepository<Destination, Long> {

    Optional<Destination> findBySlugAndActiveTrue(String slug);

    boolean existsBySlugIgnoreCase(String slug);

    List<Destination> findByActiveTrueOrderByNameAsc();

    Page<Destination> findByActiveTrue(Pageable pageable);

    Page<Destination> findByActiveTrueAndCategory(DestinationCategory category, Pageable pageable);
}
