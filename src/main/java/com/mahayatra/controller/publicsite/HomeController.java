package com.mahayatra.controller.publicsite;

import com.mahayatra.service.TourPackageService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Handles the public MahaYatra landing page backed by live database featured packages.
 */
@Controller
public class HomeController {

    private final TourPackageService tourPackageService;

    public HomeController(TourPackageService tourPackageService) {
        this.tourPackageService = tourPackageService;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("pageTitle", "MahaYatra — Explore Maharashtra");
        model.addAttribute("activeNav", "home");
        model.addAttribute("featuredPackages", tourPackageService.findFeaturedPackages());
        return "public/home";
    }
}
