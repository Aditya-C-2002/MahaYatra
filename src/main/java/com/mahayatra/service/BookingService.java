package com.mahayatra.service;

import com.mahayatra.dto.BookingForm;
import com.mahayatra.dto.BookingGuestForm;
import com.mahayatra.entity.Booking;
import com.mahayatra.entity.BookingGuest;
import com.mahayatra.entity.HotelOption;
import com.mahayatra.entity.TourPackage;
import com.mahayatra.entity.User;
import com.mahayatra.enums.BookingStatus;
import com.mahayatra.enums.GuestType;
import com.mahayatra.exception.ResourceNotFoundException;
import com.mahayatra.repository.BookingGuestRepository;
import com.mahayatra.repository.BookingRepository;
import com.mahayatra.repository.HotelOptionRepository;
import com.mahayatra.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Business logic for customer tour bookings, server-side pricing, traveler lists, and cancellation requests.
 */
@Service
public class BookingService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter REF_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final BookingRepository bookingRepository;
    private final BookingGuestRepository bookingGuestRepository;
    private final TourPackageService tourPackageService;
    private final HotelOptionRepository hotelOptionRepository;
    private final UserRepository userRepository;

    public BookingService(BookingRepository bookingRepository,
                          BookingGuestRepository bookingGuestRepository,
                          TourPackageService tourPackageService,
                          HotelOptionRepository hotelOptionRepository,
                          UserRepository userRepository) {
        this.bookingRepository = bookingRepository;
        this.bookingGuestRepository = bookingGuestRepository;
        this.tourPackageService = tourPackageService;
        this.hotelOptionRepository = hotelOptionRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public Page<Booking> findCustomerBookings(Long userId, int page, int size) {
        return bookingRepository.findByUserIdWithPackage(userId, PageRequest.of(Math.max(page, 0), size));
    }

    @Transactional(readOnly = true)
    public Booking getCustomerBooking(String bookingReference, Long userId) {
        return bookingRepository.findCustomerBookingWithDetails(bookingReference, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + bookingReference));
    }

    @Transactional(readOnly = true)
    public List<BookingGuest> findGuests(Long bookingId) {
        return bookingGuestRepository.findByBookingIdOrderByIdAsc(bookingId);
    }

    @Transactional
    public Booking createBooking(Long userId, BookingForm form) {
        User customer = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        TourPackage tourPackage = tourPackageService.getActiveBySlug(form.getPackageSlug());

        // Compute authoritative return date from the package duration (never trust client-submitted end dates)
        LocalDate startDate = form.getTravelStartDate();
        if (startDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Travel start date cannot be in the past.");
        }
        LocalDate calculatedEndDate = startDate.plusDays(Math.max(tourPackage.getDurationDays() - 1, 0));

        BigDecimal adultTotal = tourPackage.getSellingPrice()
                .multiply(BigDecimal.valueOf(form.getAdultCount()));
        BigDecimal childTotal = tourPackage.getChildPrice()
                .multiply(BigDecimal.valueOf(form.getChildCount()));
        BigDecimal baseAmount = adultTotal.add(childTotal);

        HotelOption selectedHotel = null;
        BigDecimal hotelAddon = BigDecimal.ZERO;
        if (form.getHotelOptionId() != null) {
            List<Long> packageDestinationIds = tourPackageService
                    .findDestinationsForPackage(tourPackage.getId())
                    .stream()
                    .map(pd -> pd.getDestination().getId())
                    .toList();
            selectedHotel = hotelOptionRepository.findById(form.getHotelOptionId())
                    .filter(HotelOption::isActive)
                    .filter(h -> packageDestinationIds.contains(h.getDestination().getId()))
                    .orElseThrow(() -> new IllegalArgumentException("Selected hotel option is invalid for this package."));
            int nights = Math.max(tourPackage.getDurationNights(), 0);
            hotelAddon = selectedHotel.getPricePerNightAddon().multiply(BigDecimal.valueOf(nights));
        }

        Booking booking = new Booking();
        booking.setBookingReference(generateUniqueReference());
        booking.setUser(customer);
        booking.setTourPackage(tourPackage);
        booking.setHotelOption(selectedHotel);
        booking.setTravelStartDate(startDate);
        booking.setTravelEndDate(calculatedEndDate);
        booking.setAdultCount(form.getAdultCount());
        booking.setChildCount(form.getChildCount());
        booking.setVehiclePreference(blankToNull(form.getVehiclePreference()));
        booking.setSpecialRequests(blankToNull(form.getSpecialRequests()));
        booking.setBaseAmount(baseAmount);
        booking.setHotelAddonAmount(hotelAddon);
        booking.setTotalAmount(baseAmount.add(hotelAddon));
        booking.setBookingStatus(BookingStatus.PENDING_PAYMENT);
        return bookingRepository.save(booking);
    }

    public boolean canEditTravelers(Booking booking) {
        BookingStatus status = booking.getBookingStatus();
        return status == BookingStatus.PENDING_PAYMENT || status == BookingStatus.CONFIRMED;
    }

    @Transactional
    public BookingGuest addGuest(String bookingReference, Long userId, BookingGuestForm form) {
        Booking booking = getCustomerBooking(bookingReference, userId);
        if (!canEditTravelers(booking)) {
            throw new IllegalStateException("Travelers cannot be modified for status: " + booking.getBookingStatus());
        }

        // Derive ADULT vs CHILD strictly from age (never trust client-supplied guest type)
        GuestType derivedType = form.getAge() < 18 ? GuestType.CHILD : GuestType.ADULT;
        String cleanName = form.getFullName().trim();
        String idType = blankToNull(form.getIdProofType());
        String idLast4 = blankToNull(form.getIdProofLast4());

        if (derivedType == GuestType.ADULT && (idType == null || idLast4 == null)) {
            throw new IllegalArgumentException("Adult travelers (18+) must provide an ID Proof Type and masked last 4 characters.");
        }

        List<BookingGuest> existing = bookingGuestRepository.findByBookingIdOrderByIdAsc(booking.getId());
        boolean duplicate = existing.stream()
                .anyMatch(g -> g.getFullName().equalsIgnoreCase(cleanName) && g.getAge() == form.getAge());
        if (duplicate) {
            throw new IllegalArgumentException("A traveler with the same name and age is already added to this booking.");
        }

        long adultsAdded = existing.stream().filter(g -> g.getGuestType() == GuestType.ADULT).count();
        long childrenAdded = existing.stream().filter(g -> g.getGuestType() == GuestType.CHILD).count();

        if (derivedType == GuestType.ADULT && adultsAdded >= booking.getAdultCount()) {
            throw new IllegalStateException("All " + booking.getAdultCount() + " adult slot(s) are already filled. Add a child traveler (< 18) instead.");
        }
        if (derivedType == GuestType.CHILD && childrenAdded >= booking.getChildCount()) {
            throw new IllegalStateException("All " + booking.getChildCount() + " child slot(s) are already filled. Add an adult traveler (18+) instead.");
        }

        BookingGuest guest = new BookingGuest();
        guest.setBooking(booking);
        guest.setFullName(cleanName);
        guest.setAge(form.getAge());
        guest.setGender(blankToNull(form.getGender()));
        guest.setGuestType(derivedType);
        guest.setIdProofType(idType);
        guest.setIdProofLast4(idLast4 == null ? null : idLast4.toUpperCase());
        return bookingGuestRepository.save(guest);
    }

    @Transactional
    public void removeGuest(String bookingReference, Long guestId, Long userId) {
        Booking booking = getCustomerBooking(bookingReference, userId);
        if (!canEditTravelers(booking)) {
            throw new IllegalStateException("Travelers cannot be removed for status: " + booking.getBookingStatus());
        }
        BookingGuest guest = bookingGuestRepository.findById(guestId)
                .filter(g -> g.getBooking().getId().equals(booking.getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Traveler not found"));
        bookingGuestRepository.delete(guest);
    }

    @Transactional
    public void requestCancellation(String bookingReference, Long userId, String reason) {
        Booking booking = getCustomerBooking(bookingReference, userId);
        BookingStatus status = booking.getBookingStatus();
        if (status != BookingStatus.PENDING_PAYMENT
                && status != BookingStatus.CONFIRMED
                && status != BookingStatus.IN_PROGRESS) {
            throw new IllegalStateException("Cancellation cannot be requested for status: " + status);
        }
        booking.setBookingStatus(BookingStatus.CANCELLATION_REQUESTED);
        booking.setCancellationReason(reason.trim());
        bookingRepository.save(booking);
    }

    private String generateUniqueReference() {
        String datePart = LocalDate.now().format(REF_DATE);
        for (int attempt = 0; attempt < 5; attempt++) {
            String hex = String.format("%06X", RANDOM.nextInt(0x1000000));
            String candidate = "MY-" + datePart + "-" + hex;
            if (bookingRepository.findByBookingReference(candidate).isEmpty()) {
                return candidate;
            }
        }
        throw new IllegalStateException("Unable to generate unique booking reference");
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
