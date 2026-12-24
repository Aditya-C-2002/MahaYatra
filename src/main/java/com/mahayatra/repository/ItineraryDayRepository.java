package com.mahayatra.repository;

import com.mahayatra.entity.ItineraryDay;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ItineraryDayRepository extends JpaRepository<ItineraryDay, Long> {

    List<ItineraryDay> findByTourPackageIdOrderByDayNumberAsc(Long packageId);
}
