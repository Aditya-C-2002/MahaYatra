package com.mahayatra.service;

import com.mahayatra.entity.Destination;
import com.mahayatra.entity.HotelOption;
import com.mahayatra.entity.PackageDestination;
import com.mahayatra.enums.DestinationCategory;
import com.mahayatra.exception.ResourceNotFoundException;
import com.mahayatra.repository.DestinationRepository;
import com.mahayatra.repository.HotelOptionRepository;
import com.mahayatra.repository.PackageDestinationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Read/query operations for Maharashtra tourist destinations.
 */
@Service
@Transactional(readOnly = true)
public class DestinationService {

    private final DestinationRepository destinationRepository;
    private final HotelOptionRepository hotelOptionRepository;
    private final PackageDestinationRepository packageDestinationRepository;

    public DestinationService(DestinationRepository destinationRepository,
                              HotelOptionRepository hotelOptionRepository,
                              PackageDestinationRepository packageDestinationRepository) {
        this.destinationRepository = destinationRepository;
        this.hotelOptionRepository = hotelOptionRepository;
        this.packageDestinationRepository = packageDestinationRepository;
    }

    public Page<Destination> findActiveDestinations(DestinationCategory category, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), size, Sort.by("name").ascending());
        if (category != null) {
            return destinationRepository.findByActiveTrueAndCategory(category, pageable);
        }
        return destinationRepository.findByActiveTrue(pageable);
    }

    public List<Destination> findAllActive() {
        return destinationRepository.findByActiveTrueOrderByNameAsc();
    }

    public Destination getActiveBySlug(String slug) {
        return destinationRepository.findBySlugAndActiveTrue(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Destination not found: " + slug));
    }

    public List<HotelOption> findHotelsForDestination(Long destinationId) {
        return hotelOptionRepository.findByDestinationIdAndActiveTrueOrderByStarRatingAsc(destinationId);
    }

    public List<PackageDestination> findPackagesForDestination(Long destinationId) {
        return packageDestinationRepository.findByDestinationId(destinationId);
    }
}
