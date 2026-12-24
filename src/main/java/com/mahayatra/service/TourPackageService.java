package com.mahayatra.service;

import com.mahayatra.entity.HotelOption;
import com.mahayatra.entity.ItineraryDay;
import com.mahayatra.entity.PackageDestination;
import com.mahayatra.entity.Review;
import com.mahayatra.entity.TourPackage;
import com.mahayatra.enums.ReviewStatus;
import com.mahayatra.exception.ResourceNotFoundException;
import com.mahayatra.repository.HotelOptionRepository;
import com.mahayatra.repository.ItineraryDayRepository;
import com.mahayatra.repository.PackageDestinationRepository;
import com.mahayatra.repository.ReviewRepository;
import com.mahayatra.repository.TourPackageRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Read/query operations for tour packages and their related itineraries, destinations, stays, and reviews.
 */
@Service
@Transactional(readOnly = true)
public class TourPackageService {

    private final TourPackageRepository tourPackageRepository;
    private final PackageDestinationRepository packageDestinationRepository;
    private final ItineraryDayRepository itineraryDayRepository;
    private final HotelOptionRepository hotelOptionRepository;
    private final ReviewRepository reviewRepository;

    public TourPackageService(TourPackageRepository tourPackageRepository,
                              PackageDestinationRepository packageDestinationRepository,
                              ItineraryDayRepository itineraryDayRepository,
                              HotelOptionRepository hotelOptionRepository,
                              ReviewRepository reviewRepository) {
        this.tourPackageRepository = tourPackageRepository;
        this.packageDestinationRepository = packageDestinationRepository;
        this.itineraryDayRepository = itineraryDayRepository;
        this.hotelOptionRepository = hotelOptionRepository;
        this.reviewRepository = reviewRepository;
    }

    public List<TourPackage> findFeaturedPackages() {
        return tourPackageRepository.findTop6ByFeaturedTrueAndActiveTrueOrderByIdAsc();
    }

    public Page<TourPackage> searchActivePackages(String keyword, String sortBy, int page, int size) {
        Sort sort = switch (sortBy == null ? "" : sortBy) {
            case "price_asc" -> Sort.by("sellingPrice").ascending();
            case "price_desc" -> Sort.by("sellingPrice").descending();
            case "duration_asc" -> Sort.by("durationDays").ascending();
            default -> Sort.by("featured").descending().and(Sort.by("id").ascending());
        };
        Pageable pageable = PageRequest.of(Math.max(page, 0), size, sort);
        if (keyword != null && !keyword.isBlank()) {
            return tourPackageRepository.findByActiveTrueAndTitleContainingIgnoreCase(keyword.trim(), pageable);
        }
        return tourPackageRepository.findByActiveTrue(pageable);
    }

    public TourPackage getActiveBySlug(String slug) {
        return tourPackageRepository.findBySlugAndActiveTrue(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Tour package not found: " + slug));
    }

    public List<PackageDestination> findDestinationsForPackage(Long packageId) {
        return packageDestinationRepository.findByTourPackageIdOrderByVisitOrderAsc(packageId);
    }

    public List<ItineraryDay> findItineraryForPackage(Long packageId) {
        return itineraryDayRepository.findByTourPackageIdOrderByDayNumberAsc(packageId);
    }

    public List<HotelOption> findHotelOptionsForDestinations(List<PackageDestination> destinations) {
        List<HotelOption> hotels = new ArrayList<>();
        for (PackageDestination pd : destinations) {
            hotels.addAll(hotelOptionRepository
                    .findByDestinationIdAndActiveTrueOrderByStarRatingAsc(pd.getDestination().getId()));
        }
        return hotels;
    }

    public List<Review> findApprovedReviews(Long packageId) {
        return reviewRepository.findByTourPackageIdAndStatusOrderByCreatedAtDesc(packageId, ReviewStatus.APPROVED);
    }
}
