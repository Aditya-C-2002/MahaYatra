package com.mahayatra.repository;

import com.mahayatra.entity.PackageDestination;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PackageDestinationRepository extends JpaRepository<PackageDestination, Long> {

    // Fetches Destination in the same query so Thymeleaf works cleanly with open-in-view=false
    @Query("SELECT pd FROM PackageDestination pd JOIN FETCH pd.destination WHERE pd.tourPackage.id = :packageId ORDER BY pd.visitOrder ASC")
    List<PackageDestination> findByTourPackageIdOrderByVisitOrderAsc(@Param("packageId") Long packageId);

    // Fetches TourPackage in the same query for destination detail pages
    @Query("SELECT pd FROM PackageDestination pd JOIN FETCH pd.tourPackage WHERE pd.destination.id = :destinationId AND pd.tourPackage.active = true")
    List<PackageDestination> findByDestinationId(@Param("destinationId") Long destinationId);
}
