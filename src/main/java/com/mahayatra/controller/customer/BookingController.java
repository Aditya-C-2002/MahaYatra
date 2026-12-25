package com.mahayatra.controller.customer;

import com.mahayatra.dto.BookingForm;
import com.mahayatra.dto.BookingGuestForm;
import com.mahayatra.dto.CancellationRequestForm;
import com.mahayatra.entity.Booking;
import com.mahayatra.entity.BookingGuest;
import com.mahayatra.entity.PackageDestination;
import com.mahayatra.entity.TourPackage;
import com.mahayatra.enums.GuestType;
import com.mahayatra.security.CustomUserDetails;
import com.mahayatra.service.BookingService;
import com.mahayatra.service.TourPackageService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

/**
 * Customer portal routes for creating, viewing, adding travelers to, and cancelling tour bookings.
 */
@Controller
@RequestMapping("/customer/bookings")
public class BookingController {

    private final BookingService bookingService;
    private final TourPackageService tourPackageService;

    public BookingController(BookingService bookingService, TourPackageService tourPackageService) {
        this.bookingService = bookingService;
        this.tourPackageService = tourPackageService;
    }

    @GetMapping
    public String myBookings(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        model.addAttribute("pageTitle", "My Bookings — MahaYatra");
        model.addAttribute("activeNav", "dashboard");
        model.addAttribute("activeSide", "bookings");
        model.addAttribute("bookingPage", bookingService.findCustomerBookings(principal.getId(), page, 8));
        return "customer/bookings";
    }

    @GetMapping("/new")
    public String newBookingForm(@RequestParam("package") String packageSlug, Model model) {
        TourPackage tourPackage = tourPackageService.getActiveBySlug(packageSlug);
        List<PackageDestination> destinations = tourPackageService.findDestinationsForPackage(tourPackage.getId());

        if (!model.containsAttribute("bookingForm")) {
            BookingForm form = new BookingForm();
            form.setPackageSlug(tourPackage.getSlug());
            LocalDate defaultStart = LocalDate.now().plusDays(7);
            form.setTravelStartDate(defaultStart);
            form.setTravelEndDate(defaultStart.plusDays(Math.max(tourPackage.getDurationDays() - 1, 0)));
            model.addAttribute("bookingForm", form);
        }

        model.addAttribute("pageTitle", "Book " + tourPackage.getTitle() + " — MahaYatra");
        model.addAttribute("activeNav", "packages");
        model.addAttribute("pkg", tourPackage);
        model.addAttribute("hotelOptions", tourPackageService.findHotelOptionsForDestinations(destinations));
        model.addAttribute("today", LocalDate.now());
        return "customer/booking-form";
    }

    @PostMapping
    public String createBooking(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @ModelAttribute("bookingForm") BookingForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model) {

        TourPackage tourPackage = tourPackageService.getActiveBySlug(form.getPackageSlug());
        List<PackageDestination> destinations = tourPackageService.findDestinationsForPackage(tourPackage.getId());

        if (!bindingResult.hasErrors()) {
            try {
                Booking created = bookingService.createBooking(principal.getId(), form);
                redirectAttributes.addFlashAttribute("successMessage",
                        "Booking created! Reference: " + created.getBookingReference()
                                + ". Please add your traveler details below.");
                return "redirect:/customer/bookings/" + created.getBookingReference() + "/travelers";
            } catch (IllegalArgumentException ex) {
                model.addAttribute("errorMessage", ex.getMessage());
            }
        }

        model.addAttribute("pageTitle", "Book " + tourPackage.getTitle() + " — MahaYatra");
        model.addAttribute("activeNav", "packages");
        model.addAttribute("pkg", tourPackage);
        model.addAttribute("hotelOptions", tourPackageService.findHotelOptionsForDestinations(destinations));
        model.addAttribute("today", LocalDate.now());
        return "customer/booking-form";
    }

    @GetMapping("/{ref}/travelers")
    public String travelersPage(
            @PathVariable("ref") String bookingRef,
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model) {
        Booking booking = bookingService.getCustomerBooking(bookingRef, principal.getId());
        if (!model.containsAttribute("guestForm")) {
            model.addAttribute("guestForm", new BookingGuestForm());
        }
        populateTravelersModel(booking, model);
        return "customer/booking-travelers";
    }

    @PostMapping("/{ref}/travelers")
    public String addTraveler(
            @PathVariable("ref") String bookingRef,
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @ModelAttribute("guestForm") BookingGuestForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model) {

        if (!bindingResult.hasErrors()) {
            try {
                bookingService.addGuest(bookingRef, principal.getId(), form);
                redirectAttributes.addFlashAttribute("successMessage", "Traveler added.");
                return "redirect:/customer/bookings/" + bookingRef + "/travelers";
            } catch (IllegalArgumentException | IllegalStateException ex) {
                model.addAttribute("errorMessage", ex.getMessage());
            }
        }

        Booking booking = bookingService.getCustomerBooking(bookingRef, principal.getId());
        populateTravelersModel(booking, model);
        return "customer/booking-travelers";
    }

    @PostMapping("/{ref}/travelers/{guestId}/delete")
    public String removeTraveler(
            @PathVariable("ref") String bookingRef,
            @PathVariable Long guestId,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            bookingService.removeGuest(bookingRef, guestId, principal.getId());
            redirectAttributes.addFlashAttribute("successMessage", "Traveler removed.");
        } catch (IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/customer/bookings/" + bookingRef + "/travelers";
    }

    @GetMapping("/{ref}")
    public String bookingDetails(
            @PathVariable("ref") String bookingRef,
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model) {
        Booking booking = bookingService.getCustomerBooking(bookingRef, principal.getId());
        if (!model.containsAttribute("cancelForm")) {
            model.addAttribute("cancelForm", new CancellationRequestForm());
        }
        populateDetailModel(booking, model);
        return "customer/booking-detail";
    }

    @PostMapping("/{ref}/cancel")
    public String requestCancellation(
            @PathVariable("ref") String bookingRef,
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @ModelAttribute("cancelForm") CancellationRequestForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model) {
        if (bindingResult.hasErrors()) {
            Booking booking = bookingService.getCustomerBooking(bookingRef, principal.getId());
            populateDetailModel(booking, model);
            return "customer/booking-detail";
        }
        try {
            bookingService.requestCancellation(bookingRef, principal.getId(), form.getReason());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Cancellation request submitted. An administrator will review it shortly.");
        } catch (IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/customer/bookings/" + bookingRef;
    }

    private void populateTravelersModel(Booking booking, Model model) {
        List<BookingGuest> guests = bookingService.findGuests(booking.getId());
        long adultsAdded = guests.stream().filter(g -> g.getGuestType() == GuestType.ADULT).count();
        long childrenAdded = guests.stream().filter(g -> g.getGuestType() == GuestType.CHILD).count();

        model.addAttribute("pageTitle", "Travelers — " + booking.getBookingReference());
        model.addAttribute("activeNav", "dashboard");
        model.addAttribute("activeSide", "bookings");
        model.addAttribute("booking", booking);
        model.addAttribute("guests", guests);
        model.addAttribute("adultsAdded", adultsAdded);
        model.addAttribute("childrenAdded", childrenAdded);
        model.addAttribute("maxGuests", booking.getAdultCount() + booking.getChildCount());
        model.addAttribute("canEditTravelers", bookingService.canEditTravelers(booking));
    }

    private void populateDetailModel(Booking booking, Model model) {
        List<BookingGuest> guests = bookingService.findGuests(booking.getId());
        boolean allAdded = guests.size() == (booking.getAdultCount() + booking.getChildCount());

        model.addAttribute("pageTitle", "Booking " + booking.getBookingReference() + " — MahaYatra");
        model.addAttribute("activeNav", "dashboard");
        model.addAttribute("activeSide", "bookings");
        model.addAttribute("booking", booking);
        model.addAttribute("guests", guests);
        model.addAttribute("allTravelersAdded", allAdded);
        model.addAttribute("canEditTravelers", bookingService.canEditTravelers(booking));
    }
}
