package com.mahayatra.repository;

import com.mahayatra.entity.Review;
import com.mahayatra.enums.ReviewStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    List<Review> findByTourPackageIdAndStatusOrderByCreatedAtDesc(Long packageId, ReviewStatus status);

    Page<Review> findByStatusOrderByCreatedAtDesc(ReviewStatus status, Pageable pageable);

    List<Review> findByUserIdOrderByCreatedAtDesc(Long userId);
}
