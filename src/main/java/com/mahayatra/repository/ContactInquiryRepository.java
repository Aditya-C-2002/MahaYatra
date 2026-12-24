package com.mahayatra.repository;

import com.mahayatra.entity.ContactInquiry;
import com.mahayatra.enums.InquiryStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContactInquiryRepository extends JpaRepository<ContactInquiry, Long> {

    Page<ContactInquiry> findByStatusOrderByCreatedAtDesc(InquiryStatus status, Pageable pageable);

    Page<ContactInquiry> findByOrderByCreatedAtDesc(Pageable pageable);

    long countByStatus(InquiryStatus status);
}
