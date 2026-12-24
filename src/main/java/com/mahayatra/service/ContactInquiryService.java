package com.mahayatra.service;

import com.mahayatra.dto.ContactInquiryForm;
import com.mahayatra.entity.ContactInquiry;
import com.mahayatra.enums.InquiryStatus;
import com.mahayatra.repository.ContactInquiryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles submission and management of public contact inquiries.
 */
@Service
public class ContactInquiryService {

    private final ContactInquiryRepository contactInquiryRepository;

    public ContactInquiryService(ContactInquiryRepository contactInquiryRepository) {
        this.contactInquiryRepository = contactInquiryRepository;
    }

    @Transactional
    public ContactInquiry submitInquiry(ContactInquiryForm form) {
        ContactInquiry inquiry = new ContactInquiry();
        inquiry.setName(form.getName().trim());
        inquiry.setEmail(form.getEmail().trim().toLowerCase());
        inquiry.setPhone(form.getPhone() == null || form.getPhone().isBlank() ? null : form.getPhone().trim());
        inquiry.setSubject(form.getSubject().trim());
        inquiry.setMessage(form.getMessage().trim());
        inquiry.setStatus(InquiryStatus.NEW);
        return contactInquiryRepository.save(inquiry);
    }
}
