package com.mahayatra.repository;

import com.mahayatra.entity.ItineraryDay;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ItineraryDayRepository extends JpaRepository<ItineraryDay, Long> {

    List<ItineraryDay> findByTourPackageIdOrderByDayNumberAsc(Long packageId);

    boolean existsByTourPackageIdAndDayNumber(Long packageId, int dayNumber);

    Optional<ItineraryDay> findByIdAndTourPackageId(Long id, Long packageId);
}
