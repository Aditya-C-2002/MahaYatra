package com.mahayatra.repository;

import com.mahayatra.entity.Review;
import com.mahayatra.enums.ReviewStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    @Query("SELECT r FROM Review r JOIN FETCH r.user WHERE r.tourPackage.id = :packageId AND r.status = :status ORDER BY r.createdAt DESC")
    List<Review> findByTourPackageIdAndStatusOrderByCreatedAtDesc(@Param("packageId") Long packageId, @Param("status") ReviewStatus status);

    Page<Review> findByStatusOrderByCreatedAtDesc(ReviewStatus status, Pageable pageable);

    List<Review> findByUserIdOrderByCreatedAtDesc(Long userId);
}
