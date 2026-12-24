package com.mahayatra.controller.publicsite;

import com.mahayatra.entity.Destination;
import com.mahayatra.enums.DestinationCategory;
import com.mahayatra.service.DestinationService;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Public routes for discovering Maharashtra destinations by category and viewing destination details.
 */
@Controller
@RequestMapping("/destinations")
public class DestinationController {

    private static final int PAGE_SIZE = 6;

    private final DestinationService destinationService;

    public DestinationController(DestinationService destinationService) {
        this.destinationService = destinationService;
    }

    @GetMapping
    public String listDestinations(
            @RequestParam(required = false) DestinationCategory category,
            @RequestParam(defaultValue = "0") int page,
            Model model) {

        Page<Destination> destinationPage = destinationService.findActiveDestinations(category, page, PAGE_SIZE);

        model.addAttribute("pageTitle", "Destinations — MahaYatra");
        model.addAttribute("activeNav", "destinations");
        model.addAttribute("destinationPage", destinationPage);
        model.addAttribute("selectedCategory", category);
        model.addAttribute("categories", DestinationCategory.values());
        return "public/destinations";
    }

    @GetMapping("/{slug}")
    public String destinationDetails(@PathVariable String slug, Model model) {
        Destination destination = destinationService.getActiveBySlug(slug);

        model.addAttribute("pageTitle", destination.getName() + " — MahaYatra");
        model.addAttribute("activeNav", "destinations");
        model.addAttribute("destination", destination);
        model.addAttribute("hotels", destinationService.findHotelsForDestination(destination.getId()));
        model.addAttribute("relatedPackages", destinationService.findPackagesForDestination(destination.getId()));
        return "public/destination-detail";
    }
}
