package com.mahayatra.repository;

import com.mahayatra.entity.HotelOption;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HotelOptionRepository extends JpaRepository<HotelOption, Long> {

    List<HotelOption> findByDestinationIdAndActiveTrueOrderByStarRatingAsc(Long destinationId);
}
