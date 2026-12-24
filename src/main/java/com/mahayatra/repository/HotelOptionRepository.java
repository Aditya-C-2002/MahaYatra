package com.mahayatra.repository;

import com.mahayatra.entity.HotelOption;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface HotelOptionRepository extends JpaRepository<HotelOption, Long> {

    @Query("SELECT h FROM HotelOption h JOIN FETCH h.destination WHERE h.destination.id = :destinationId AND h.active = true ORDER BY h.starRating ASC")
    List<HotelOption> findByDestinationIdAndActiveTrueOrderByStarRatingAsc(@Param("destinationId") Long destinationId);
}
