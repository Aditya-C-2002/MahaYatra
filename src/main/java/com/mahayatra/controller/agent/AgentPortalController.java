package com.mahayatra.controller.agent;

import com.mahayatra.dto.DestinationForm;
import com.mahayatra.dto.ItineraryDayForm;
import com.mahayatra.dto.TourPackageForm;
import com.mahayatra.entity.Booking;
import com.mahayatra.entity.ContactInquiry;
import com.mahayatra.entity.Destination;
import com.mahayatra.entity.ItineraryDay;
import com.mahayatra.entity.TourPackage;
import com.mahayatra.enums.BookingStatus;
import com.mahayatra.enums.DestinationCategory;
import com.mahayatra.enums.InquiryStatus;
import com.mahayatra.exception.ResourceNotFoundException;
import com.mahayatra.repository.BookingGuestRepository;
import com.mahayatra.repository.BookingRepository;
import com.mahayatra.repository.ContactInquiryRepository;
import com.mahayatra.repository.DestinationRepository;
import com.mahayatra.repository.ItineraryDayRepository;
import com.mahayatra.repository.TourPackageRepository;
import com.mahayatra.repository.UserRepository;
import com.mahayatra.security.CustomUserDetails;
import com.mahayatra.service.ImageStorageService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Travel Agent portal for managing packages, destinations, itineraries, bookings, and inquiries.
 * Accessible to ROLE_TRAVEL_AGENT and ROLE_ADMIN via SecurityConfig.
 */
@Controller
@RequestMapping("/agent")
public class AgentPortalController {

    private final TourPackageRepository tourPackageRepository;
    private final DestinationRepository destinationRepository;
    private final ItineraryDayRepository itineraryDayRepository;
    private final BookingRepository bookingRepository;
    private final BookingGuestRepository bookingGuestRepository;
    private final ContactInquiryRepository inquiryRepository;
    private final UserRepository userRepository;
    private final ImageStorageService imageStorageService;

    public AgentPortalController(TourPackageRepository tourPackageRepository,
                                 DestinationRepository destinationRepository,
                                 ItineraryDayRepository itineraryDayRepository,
                                 BookingRepository bookingRepository,
                                 BookingGuestRepository bookingGuestRepository,
                                 ContactInquiryRepository inquiryRepository,
                                 UserRepository userRepository,
                                 ImageStorageService imageStorageService) {
        this.tourPackageRepository = tourPackageRepository;
        this.destinationRepository = destinationRepository;
        this.itineraryDayRepository = itineraryDayRepository;
        this.bookingRepository = bookingRepository;
        this.bookingGuestRepository = bookingGuestRepository;
        this.inquiryRepository = inquiryRepository;
        this.userRepository = userRepository;
        this.imageStorageService = imageStorageService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("pageTitle", "Agent Dashboard — MahaYatra");
        model.addAttribute("activeSide", "dashboard");
        model.addAttribute("packageCount", tourPackageRepository.count());
        model.addAttribute("destinationCount", destinationRepository.count());
        model.addAttribute("bookingCount", bookingRepository.count());
        model.addAttribute("openInquiryCount", inquiryRepository.countByStatus(InquiryStatus.NEW));
        model.addAttribute("recentBookings", bookingRepository.findAllWithPackageAndUser(PageRequest.of(0, 5)).getContent());
        return "agent/dashboard";
    }

    // --- Packages ---
    @GetMapping("/packages")
    public String packages(Model model) {
        model.addAttribute("pageTitle", "Manage Packages — MahaYatra");
        model.addAttribute("activeSide", "packages");
        model.addAttribute("packages", tourPackageRepository.findAll());
        return "agent/packages";
    }

    @GetMapping("/packages/new")
    public String newPackageForm(Model model) {
        model.addAttribute("pageTitle", "Create Package — MahaYatra");
        model.addAttribute("activeSide", "packages");
        model.addAttribute("tourPackageForm", new TourPackageForm());
        model.addAttribute("editingId", null);
        return "agent/package-form";
    }

    @GetMapping("/packages/{id}/edit")
    public String editPackageForm(@PathVariable Long id, Model model) {
        TourPackage pkg = tourPackageRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Package not found"));
        TourPackageForm form = new TourPackageForm();
        form.setTitle(pkg.getTitle());
        form.setSlug(pkg.getSlug());
        form.setDepartureCity(pkg.getDepartureCity());
        form.setDurationDays(pkg.getDurationDays());
        form.setDurationNights(pkg.getDurationNights());
        form.setOriginalPrice(pkg.getOriginalPrice());
        form.setSellingPrice(pkg.getSellingPrice());
        form.setChildPrice(pkg.getChildPrice());
        form.setSummary(pkg.getSummary());
        form.setDescription(pkg.getDescription());
        form.setInclusions(pkg.getInclusions());
        form.setExclusions(pkg.getExclusions());
        form.setCoverImageUrl(pkg.getCoverImageUrl());
        form.setFeatured(pkg.isFeatured());
        form.setDataVerified(pkg.isDataVerified());
        form.setActive(pkg.isActive());

        model.addAttribute("pageTitle", "Edit Package — MahaYatra");
        model.addAttribute("activeSide", "packages");
        model.addAttribute("tourPackageForm", form);
        model.addAttribute("editingId", id);
        return "agent/package-form";
    }

    @PostMapping("/packages")
    @Transactional
    public String createPackage(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @ModelAttribute TourPackageForm form,
            BindingResult bindingResult,
            @RequestParam(value = "coverImageFile", required = false) MultipartFile coverImageFile,
            RedirectAttributes redirectAttributes,
            Model model) {
        String normalizedSlug = form.getSlug() == null ? "" : form.getSlug().trim().toLowerCase();
        if (!bindingResult.hasFieldErrors("slug") && tourPackageRepository.existsBySlugIgnoreCase(normalizedSlug)) {
            bindingResult.rejectValue("slug", "slug.duplicate", "A package with this URL slug already exists.");
        }
        validatePackageDurationAndPrice(form, bindingResult);
        String uploadedUrl = storeOptionalImage(coverImageFile, model);
        if (uploadedUrl == null && model.containsAttribute("errorMessage")) {
            model.addAttribute("pageTitle", "Create Package — MahaYatra");
            model.addAttribute("activeSide", "packages");
            model.addAttribute("editingId", null);
            return "agent/package-form";
        }
        if (bindingResult.hasErrors()) {
            model.addAttribute("pageTitle", "Create Package — MahaYatra");
            model.addAttribute("activeSide", "packages");
            model.addAttribute("editingId", null);
            return "agent/package-form";
        }
        if (uploadedUrl != null) {
            form.setCoverImageUrl(uploadedUrl);
        }
        TourPackage pkg = new TourPackage();
        applyPackageForm(pkg, form);
        pkg.setCreatedBy(userRepository.getReferenceById(principal.getId()));
        tourPackageRepository.save(pkg);
        redirectAttributes.addFlashAttribute("successMessage", "Package created: " + pkg.getTitle());
        return "redirect:/agent/packages";
    }

    @PostMapping("/packages/{id}")
    @Transactional
    public String updatePackage(
            @PathVariable Long id,
            @Valid @ModelAttribute TourPackageForm form,
            BindingResult bindingResult,
            @RequestParam(value = "coverImageFile", required = false) MultipartFile coverImageFile,
            RedirectAttributes redirectAttributes,
            Model model) {
        String normalizedSlug = form.getSlug() == null ? "" : form.getSlug().trim().toLowerCase();
        if (!bindingResult.hasFieldErrors("slug") && tourPackageRepository.existsBySlugIgnoreCaseAndIdNot(normalizedSlug, id)) {
            bindingResult.rejectValue("slug", "slug.duplicate", "Another package already uses this URL slug.");
        }
        validatePackageDurationAndPrice(form, bindingResult);
        String uploadedUrl = storeOptionalImage(coverImageFile, model);
        if (uploadedUrl == null && model.containsAttribute("errorMessage")) {
            model.addAttribute("pageTitle", "Edit Package — MahaYatra");
            model.addAttribute("activeSide", "packages");
            model.addAttribute("editingId", id);
            return "agent/package-form";
        }
        if (bindingResult.hasErrors()) {
            model.addAttribute("pageTitle", "Edit Package — MahaYatra");
            model.addAttribute("activeSide", "packages");
            model.addAttribute("editingId", id);
            return "agent/package-form";
        }
        if (uploadedUrl != null) {
            form.setCoverImageUrl(uploadedUrl);
        }
        TourPackage pkg = tourPackageRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Package not found"));
        applyPackageForm(pkg, form);
        tourPackageRepository.save(pkg);
        redirectAttributes.addFlashAttribute("successMessage", "Package updated: " + pkg.getTitle());
        return "redirect:/agent/packages";
    }

    // --- Itinerary ---
    @GetMapping("/packages/{id}/itinerary")
    public String manageItinerary(@PathVariable Long id, Model model) {
        TourPackage pkg = tourPackageRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Package not found"));
        model.addAttribute("pageTitle", "Itinerary — " + pkg.getTitle());
        model.addAttribute("activeSide", "packages");
        model.addAttribute("pkg", pkg);
        model.addAttribute("days", itineraryDayRepository.findByTourPackageIdOrderByDayNumberAsc(id));
        model.addAttribute("dayForm", new ItineraryDayForm());
        return "agent/itinerary";
    }

    @PostMapping("/packages/{id}/itinerary")
    @Transactional
    public String addItineraryDay(
            @PathVariable Long id,
            @Valid @ModelAttribute("dayForm") ItineraryDayForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model) {
        TourPackage pkg = tourPackageRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Package not found"));
        if (bindingResult.hasErrors()) {
            model.addAttribute("pageTitle", "Itinerary — " + pkg.getTitle());
            model.addAttribute("activeSide", "packages");
            model.addAttribute("pkg", pkg);
            model.addAttribute("days", itineraryDayRepository.findByTourPackageIdOrderByDayNumberAsc(id));
            return "agent/itinerary";
        }
        if (itineraryDayRepository.existsByTourPackageIdAndDayNumber(id, form.getDayNumber())) {
            redirectAttributes.addFlashAttribute("errorMessage", "Day " + form.getDayNumber() + " already exists for this package.");
            return "redirect:/agent/packages/" + id + "/itinerary";
        }
        ItineraryDay day = new ItineraryDay();
        day.setTourPackage(pkg);
        day.setDayNumber(form.getDayNumber());
        day.setTitle(form.getTitle().trim());
        day.setDescription(form.getDescription().trim());
        day.setMealsIncluded(form.getMealsIncluded());
        day.setOvernightCity(form.getOvernightCity());
        itineraryDayRepository.save(day);
        redirectAttributes.addFlashAttribute("successMessage", "Day " + form.getDayNumber() + " added.");
        return "redirect:/agent/packages/" + id + "/itinerary";
    }

    @PostMapping("/packages/{pkgId}/itinerary/{dayId}/delete")
    @Transactional
    public String deleteItineraryDay(@PathVariable Long pkgId, @PathVariable Long dayId, RedirectAttributes redirectAttributes) {
        ItineraryDay day = itineraryDayRepository.findByIdAndTourPackageId(dayId, pkgId)
                .orElseThrow(() -> new ResourceNotFoundException("Itinerary day not found for this package."));
        itineraryDayRepository.delete(day);
        redirectAttributes.addFlashAttribute("successMessage", "Itinerary day removed.");
        return "redirect:/agent/packages/" + pkgId + "/itinerary";
    }

    // --- Destinations ---
    @GetMapping("/destinations")
    public String destinations(Model model) {
        model.addAttribute("pageTitle", "Manage Destinations — MahaYatra");
        model.addAttribute("activeSide", "destinations");
        model.addAttribute("destinations", destinationRepository.findAll());
        model.addAttribute("destForm", new DestinationForm());
        model.addAttribute("categories", DestinationCategory.values());
        return "agent/destinations";
    }

    @PostMapping("/destinations")
    @Transactional
    public String createDestination(
            @Valid @ModelAttribute("destForm") DestinationForm form,
            BindingResult bindingResult,
            @RequestParam(value = "coverImageFile", required = false) MultipartFile coverImageFile,
            RedirectAttributes redirectAttributes,
            Model model) {
        String normalizedSlug = form.getSlug() == null ? "" : form.getSlug().trim().toLowerCase();
        if (!bindingResult.hasFieldErrors("slug") && destinationRepository.existsBySlugIgnoreCase(normalizedSlug)) {
            bindingResult.rejectValue("slug", "slug.duplicate", "A destination with this URL slug already exists.");
            redirectAttributes.addFlashAttribute("errorMessage", "A destination with slug '" + normalizedSlug + "' already exists.");
            return "redirect:/agent/destinations";
        }
        if (bindingResult.hasErrors()) {
            model.addAttribute("pageTitle", "Manage Destinations — MahaYatra");
            model.addAttribute("activeSide", "destinations");
            model.addAttribute("destinations", destinationRepository.findAll());
            model.addAttribute("categories", DestinationCategory.values());
            return "agent/destinations";
        }
        String uploadedUrl = storeOptionalImage(coverImageFile, model);
        if (uploadedUrl == null && model.containsAttribute("errorMessage")) {
            redirectAttributes.addFlashAttribute("errorMessage", model.getAttribute("errorMessage"));
            return "redirect:/agent/destinations";
        }
        Destination dest = new Destination();
        dest.setName(form.getName().trim());
        dest.setSlug(form.getSlug().trim().toLowerCase());
        dest.setDistrict(form.getDistrict().trim());
        dest.setRegion(form.getRegion());
        dest.setCategory(form.getCategory());
        dest.setShortDescription(form.getShortDescription().trim());
        dest.setDescription(form.getDescription());
        dest.setBestSeason(form.getBestSeason());
        dest.setImageUrl(uploadedUrl != null ? uploadedUrl
                : (form.getImageUrl() == null || form.getImageUrl().isBlank() ? "/images/img-2.jpg" : form.getImageUrl().trim()));
        dest.setActive(true);
        destinationRepository.save(dest);
        redirectAttributes.addFlashAttribute("successMessage", "Destination added: " + dest.getName());
        return "redirect:/agent/destinations";
    }

    // --- Bookings ---
    @GetMapping("/bookings")
    public String bookings(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("pageTitle", "Manage Bookings — MahaYatra");
        model.addAttribute("activeSide", "bookings");
        model.addAttribute("bookingPage", bookingRepository.findAllWithPackageAndUser(PageRequest.of(Math.max(page, 0), 12)));
        return "agent/bookings";
    }

    @GetMapping("/bookings/{ref}")
    @Transactional(readOnly = true)
    public String bookingDetail(@PathVariable String ref, Model model) {
        Booking booking = bookingRepository.findByReferenceWithDetails(ref)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + ref));
        model.addAttribute("pageTitle", "Booking " + ref + " — Agent");
        model.addAttribute("activeSide", "bookings");
        model.addAttribute("booking", booking);
        model.addAttribute("guests", bookingGuestRepository.findByBookingIdOrderByIdAsc(booking.getId()));
        return "agent/booking-detail";
    }

    @PostMapping("/bookings/{ref}/status")
    @Transactional
    public String updateBookingStatus(
            @PathVariable String ref,
            @RequestParam BookingStatus status,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        Booking booking = bookingRepository.findByBookingReference(ref)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        if (booking.getAssignedAgent() == null) {
            booking.setAssignedAgent(userRepository.getReferenceById(principal.getId()));
        }
        booking.setBookingStatus(status);
        bookingRepository.save(booking);
        redirectAttributes.addFlashAttribute("successMessage", "Booking status updated to " + status);
        return "redirect:/agent/bookings/" + ref;
    }

    // --- Inquiries ---
    @GetMapping("/inquiries")
    public String inquiries(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("pageTitle", "Customer Inquiries — MahaYatra");
        model.addAttribute("activeSide", "inquiries");
        model.addAttribute("inquiryPage", inquiryRepository.findByOrderByCreatedAtDesc(PageRequest.of(Math.max(page, 0), 12)));
        model.addAttribute("statuses", InquiryStatus.values());
        return "agent/inquiries";
    }

    @PostMapping("/inquiries/{id}")
    @Transactional
    public String updateInquiry(
            @PathVariable Long id,
            @RequestParam InquiryStatus status,
            @RequestParam(required = false) String responseNotes,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        ContactInquiry inquiry = inquiryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inquiry not found"));
        inquiry.setStatus(status);
        inquiry.setResponseNotes(responseNotes);
        inquiry.setAssignedAgent(userRepository.getReferenceById(principal.getId()));
        inquiryRepository.save(inquiry);
        redirectAttributes.addFlashAttribute("successMessage", "Inquiry #" + id + " updated.");
        return "redirect:/agent/inquiries";
    }

    private void validatePackageDurationAndPrice(TourPackageForm form, BindingResult bindingResult) {
        if (form.getDurationNights() >= form.getDurationDays()) {
            bindingResult.rejectValue("durationNights", "duration.invalid",
                    "Nights must be less than Days (e.g., 2 Days / 1 Night).");
        }
        if (form.getOriginalPrice() != null && form.getSellingPrice() != null
                && form.getSellingPrice().compareTo(form.getOriginalPrice()) > 0) {
            bindingResult.rejectValue("sellingPrice", "price.invalid",
                    "Selling price cannot exceed original price.");
        }
    }

    private String storeOptionalImage(MultipartFile file, Model model) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        try {
            return imageStorageService.storeImage(file);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return null;
        }
    }

    private void applyPackageForm(TourPackage pkg, TourPackageForm form) {
        pkg.setTitle(form.getTitle().trim());
        pkg.setSlug(form.getSlug().trim().toLowerCase());
        pkg.setDepartureCity(form.getDepartureCity().trim());
        pkg.setDurationDays(form.getDurationDays());
        pkg.setDurationNights(form.getDurationNights());
        pkg.setOriginalPrice(form.getOriginalPrice());
        pkg.setSellingPrice(form.getSellingPrice());
        pkg.setChildPrice(form.getChildPrice());
        pkg.setSummary(form.getSummary().trim());
        pkg.setDescription(form.getDescription());
        pkg.setInclusions(form.getInclusions());
        pkg.setExclusions(form.getExclusions());
        pkg.setCoverImageUrl(form.getCoverImageUrl() == null || form.getCoverImageUrl().isBlank() ? "/images/img-1.jpg" : form.getCoverImageUrl().trim());
        pkg.setFeatured(form.isFeatured());
        pkg.setDataVerified(form.isDataVerified());
        pkg.setActive(form.isActive());
    }
}
