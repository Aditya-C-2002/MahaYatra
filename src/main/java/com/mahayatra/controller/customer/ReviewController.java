package com.mahayatra.controller.customer;

import com.mahayatra.dto.ReviewForm;
import com.mahayatra.entity.Review;
import com.mahayatra.entity.TourPackage;
import com.mahayatra.enums.ReviewStatus;
import com.mahayatra.exception.ResourceNotFoundException;
import com.mahayatra.repository.ReviewRepository;
import com.mahayatra.repository.TourPackageRepository;
import com.mahayatra.repository.UserRepository;
import com.mahayatra.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Customer review routes. Submitted reviews start as PENDING until moderated by an admin.
 */
@Controller
@RequestMapping("/customer/reviews")
public class ReviewController {

    private final ReviewRepository reviewRepository;
    private final TourPackageRepository tourPackageRepository;
    private final UserRepository userRepository;

    public ReviewController(ReviewRepository reviewRepository,
                            TourPackageRepository tourPackageRepository,
                            UserRepository userRepository) {
        this.reviewRepository = reviewRepository;
        this.tourPackageRepository = tourPackageRepository;
        this.userRepository = userRepository;
    }

    @GetMapping
    public String myReviews(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        if (!model.containsAttribute("reviewForm")) {
            model.addAttribute("reviewForm", new ReviewForm());
        }
        model.addAttribute("pageTitle", "My Reviews — MahaYatra");
        model.addAttribute("activeNav", "dashboard");
        model.addAttribute("activeSide", "reviews");
        model.addAttribute("reviews", reviewRepository.findByUserIdWithPackage(principal.getId()));
        model.addAttribute("packages", tourPackageRepository.findAll());
        return "customer/reviews";
    }

    @PostMapping
    @Transactional
    public String submitReview(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @ModelAttribute ReviewForm reviewForm,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("pageTitle", "My Reviews — MahaYatra");
            model.addAttribute("activeNav", "dashboard");
            model.addAttribute("activeSide", "reviews");
            model.addAttribute("reviews", reviewRepository.findByUserIdWithPackage(principal.getId()));
            model.addAttribute("packages", tourPackageRepository.findAll());
            return "customer/reviews";
        }
        TourPackage pkg = tourPackageRepository.findById(reviewForm.getPackageId())
                .orElseThrow(() -> new ResourceNotFoundException("Tour package not found"));

        Review review = new Review();
        review.setUser(userRepository.getReferenceById(principal.getId()));
        review.setTourPackage(pkg);
        review.setRating(reviewForm.getRating());
        review.setTitle(reviewForm.getTitle() == null || reviewForm.getTitle().isBlank() ? null : reviewForm.getTitle().trim());
        review.setComment(reviewForm.getComment().trim());
        review.setStatus(ReviewStatus.PENDING);
        reviewRepository.save(review);

        redirectAttributes.addFlashAttribute("successMessage",
                "Thank you! Your review has been submitted and will appear publicly after admin approval.");
        return "redirect:/customer/reviews";
    }
}
