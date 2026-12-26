package com.mahayatra.repository;

import com.mahayatra.entity.TourPackage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TourPackageRepository extends JpaRepository<TourPackage, Long> {

    Optional<TourPackage> findBySlugAndActiveTrue(String slug);

    boolean existsBySlugIgnoreCase(String slug);

    boolean existsBySlugIgnoreCaseAndIdNot(String slug, Long id);

    List<TourPackage> findTop6ByFeaturedTrueAndActiveTrueOrderByIdAsc();

    Page<TourPackage> findByActiveTrue(Pageable pageable);

    Page<TourPackage> findByActiveTrueAndTitleContainingIgnoreCase(String keyword, Pageable pageable);
}
