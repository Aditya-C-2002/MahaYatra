package com.mahayatra.service;

import com.mahayatra.dto.BookingForm;
import com.mahayatra.dto.BookingGuestForm;
import com.mahayatra.entity.Booking;
import com.mahayatra.entity.BookingGuest;
import com.mahayatra.entity.TourPackage;
import com.mahayatra.entity.User;
import com.mahayatra.enums.BookingStatus;
import com.mahayatra.enums.GuestType;
import com.mahayatra.repository.BookingGuestRepository;
import com.mahayatra.repository.BookingRepository;
import com.mahayatra.repository.HotelOptionRepository;
import com.mahayatra.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock private BookingRepository bookingRepository;
    @Mock private BookingGuestRepository bookingGuestRepository;
    @Mock private TourPackageService tourPackageService;
    @Mock private HotelOptionRepository hotelOptionRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks private BookingService bookingService;

    private User customer;
    private TourPackage tourPackage;

    @BeforeEach
    void setUp() {
        customer = new User();
        customer.setId(1L);
        customer.setFullName("Demo Traveler");

        tourPackage = new TourPackage();
        tourPackage.setId(10L);
        tourPackage.setSlug("mahabaleshwar-ratnagiri-ganpatipule");
        tourPackage.setDurationDays(5);
        tourPackage.setDurationNights(4);
        tourPackage.setSellingPrice(new BigDecimal("16800.00"));
        tourPackage.setChildPrice(new BigDecimal("8400.00"));
    }

    @Test
    void createBookingCalculatesServerPriceAndFixedReturnDate() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(tourPackageService.getActiveBySlug(tourPackage.getSlug())).thenReturn(tourPackage);
        when(bookingRepository.findByBookingReference(anyString())).thenReturn(Optional.empty());
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        LocalDate start = LocalDate.now().plusDays(10);
        BookingForm form = new BookingForm();
        form.setPackageSlug(tourPackage.getSlug());
        form.setTravelStartDate(start);
        form.setTravelEndDate(start.plusDays(30)); // tampered end date must be ignored
        form.setAdultCount(2);
        form.setChildCount(1);

        Booking booking = bookingService.createBooking(1L, form);

        assertEquals(start, booking.getTravelStartDate());
        assertEquals(start.plusDays(4), booking.getTravelEndDate());
        assertEquals(0, booking.getTotalAmount().compareTo(new BigDecimal("42000.00")));
        assertEquals(BookingStatus.PENDING_PAYMENT, booking.getBookingStatus());
        assertTrue(booking.getBookingReference().startsWith("MY-"));
    }

    @Test
    void createBookingRejectsPastStartDate() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(tourPackageService.getActiveBySlug(tourPackage.getSlug())).thenReturn(tourPackage);

        BookingForm form = new BookingForm();
        form.setPackageSlug(tourPackage.getSlug());
        form.setTravelStartDate(LocalDate.now().minusDays(1));
        form.setAdultCount(1);

        assertThrows(IllegalArgumentException.class, () -> bookingService.createBooking(1L, form));
    }

    @Test
    void addGuestDerivesChildTypeFromAgeWithoutIdProof() {
        Booking booking = sampleBooking(1, 1, BookingStatus.PENDING_PAYMENT);
        when(bookingRepository.findCustomerBookingWithDetails("MY-TEST-1", 1L)).thenReturn(Optional.of(booking));
        when(bookingGuestRepository.findByBookingIdOrderByIdAsc(100L)).thenReturn(List.of());
        when(bookingGuestRepository.save(any(BookingGuest.class))).thenAnswer(inv -> inv.getArgument(0));

        BookingGuestForm guestForm = new BookingGuestForm();
        guestForm.setFullName("Young Traveler");
        guestForm.setAge(14);

        BookingGuest saved = bookingService.addGuest("MY-TEST-1", 1L, guestForm);
        assertEquals(GuestType.CHILD, saved.getGuestType());
    }

    @Test
    void addGuestRequiresIdProofForAdult() {
        Booking booking = sampleBooking(1, 1, BookingStatus.PENDING_PAYMENT);
        when(bookingRepository.findCustomerBookingWithDetails("MY-TEST-1", 1L)).thenReturn(Optional.of(booking));

        BookingGuestForm guestForm = new BookingGuestForm();
        guestForm.setFullName("Adult Traveler");
        guestForm.setAge(25);

        assertThrows(IllegalArgumentException.class,
                () -> bookingService.addGuest("MY-TEST-1", 1L, guestForm));
    }

    @Test
    void addGuestBlocksExceedingAdultSlots() {
        Booking booking = sampleBooking(1, 1, BookingStatus.PENDING_PAYMENT);
        BookingGuest existingAdult = new BookingGuest();
        existingAdult.setFullName("First Adult");
        existingAdult.setAge(30);
        existingAdult.setGuestType(GuestType.ADULT);

        when(bookingRepository.findCustomerBookingWithDetails("MY-TEST-1", 1L)).thenReturn(Optional.of(booking));
        when(bookingGuestRepository.findByBookingIdOrderByIdAsc(100L)).thenReturn(List.of(existingAdult));

        BookingGuestForm secondAdult = new BookingGuestForm();
        secondAdult.setFullName("Second Adult");
        secondAdult.setAge(28);
        secondAdult.setIdProofType("Aadhaar Card");
        secondAdult.setIdProofLast4("1234");

        assertThrows(IllegalStateException.class,
                () -> bookingService.addGuest("MY-TEST-1", 1L, secondAdult));
    }

    @Test
    void addGuestLocksCancelledBookings() {
        Booking booking = sampleBooking(1, 0, BookingStatus.CANCELLED);
        when(bookingRepository.findCustomerBookingWithDetails("MY-TEST-1", 1L)).thenReturn(Optional.of(booking));

        BookingGuestForm guestForm = new BookingGuestForm();
        guestForm.setFullName("Adult Traveler");
        guestForm.setAge(25);
        guestForm.setIdProofType("Passport");
        guestForm.setIdProofLast4("9999");

        assertThrows(IllegalStateException.class,
                () -> bookingService.addGuest("MY-TEST-1", 1L, guestForm));
    }

    private Booking sampleBooking(int adults, int children, BookingStatus status) {
        Booking b = new Booking();
        b.setId(100L);
        b.setBookingReference("MY-TEST-1");
        b.setUser(customer);
        b.setTourPackage(tourPackage);
        b.setAdultCount(adults);
        b.setChildCount(children);
        b.setBookingStatus(status);
        return b;
    }
}
