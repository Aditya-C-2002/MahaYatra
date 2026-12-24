package com.mahayatra.repository;

import com.mahayatra.entity.PackageDestination;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PackageDestinationRepository extends JpaRepository<PackageDestination, Long> {

    List<PackageDestination> findByTourPackageIdOrderByVisitOrderAsc(Long packageId);

    List<PackageDestination> findByDestinationId(Long destinationId);
}
