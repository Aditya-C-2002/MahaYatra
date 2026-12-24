package com.mahayatra.controller.publicsite;

import com.mahayatra.entity.PackageDestination;
import com.mahayatra.entity.TourPackage;
import com.mahayatra.service.TourPackageService;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * Public routes for searching, filtering, sorting, and viewing Maharashtra tour packages.
 */
@Controller
@RequestMapping("/packages")
public class PackageController {

    private static final int PAGE_SIZE = 6;

    private final TourPackageService tourPackageService;

    public PackageController(TourPackageService tourPackageService) {
        this.tourPackageService = tourPackageService;
    }

    @GetMapping
    public String listPackages(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "featured") String sort,
            @RequestParam(defaultValue = "0") int page,
            Model model) {

        Page<TourPackage> packagePage = tourPackageService.searchActivePackages(q, sort, page, PAGE_SIZE);

        model.addAttribute("pageTitle", "Tour Packages — MahaYatra");
        model.addAttribute("activeNav", "packages");
        model.addAttribute("packagePage", packagePage);
        model.addAttribute("query", q == null ? "" : q.trim());
        model.addAttribute("sort", sort);
        return "public/packages";
    }

    @GetMapping("/{slug}")
    public String packageDetails(@PathVariable String slug, Model model) {
        TourPackage tourPackage = tourPackageService.getActiveBySlug(slug);
        List<PackageDestination> destinations = tourPackageService.findDestinationsForPackage(tourPackage.getId());

        model.addAttribute("pageTitle", tourPackage.getTitle() + " — MahaYatra");
        model.addAttribute("activeNav", "packages");
        model.addAttribute("pkg", tourPackage);
        model.addAttribute("packageDestinations", destinations);
        model.addAttribute("itineraryDays", tourPackageService.findItineraryForPackage(tourPackage.getId()));
        model.addAttribute("hotelOptions", tourPackageService.findHotelOptionsForDestinations(destinations));
        model.addAttribute("reviews", tourPackageService.findApprovedReviews(tourPackage.getId()));
        return "public/package-detail";
    }
}
