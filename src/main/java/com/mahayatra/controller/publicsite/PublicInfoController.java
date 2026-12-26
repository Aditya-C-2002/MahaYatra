package com.mahayatra.controller.publicsite;

import com.mahayatra.dto.ContactInquiryForm;
import com.mahayatra.service.ContactInquiryService;
import com.mahayatra.service.NotificationClient;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Handles informational public pages (About, FAQ, Privacy, Terms) and the Contact Us form.
 */
@Controller
public class PublicInfoController {

    private final ContactInquiryService contactInquiryService;
    private final NotificationClient notificationClient;

    public PublicInfoController(ContactInquiryService contactInquiryService,
                                NotificationClient notificationClient) {
        this.contactInquiryService = contactInquiryService;
        this.notificationClient = notificationClient;
    }

    @GetMapping("/about")
    public String about(Model model) {
        model.addAttribute("pageTitle", "About Us — MahaYatra");
        model.addAttribute("activeNav", "about");
        return "public/about";
    }

    @GetMapping("/faq")
    public String faq(Model model) {
        model.addAttribute("pageTitle", "FAQ — MahaYatra");
        model.addAttribute("activeNav", "faq");
        return "public/faq";
    }

    @GetMapping("/privacy-policy")
    public String privacyPolicy(Model model) {
        model.addAttribute("pageTitle", "Privacy Policy — MahaYatra");
        model.addAttribute("activeNav", "");
        return "public/privacy-policy";
    }

    @GetMapping("/terms")
    public String terms(Model model) {
        model.addAttribute("pageTitle", "Terms & Conditions — MahaYatra");
        model.addAttribute("activeNav", "");
        return "public/terms";
    }

    @GetMapping("/contact")
    public String showContactForm(Model model) {
        model.addAttribute("pageTitle", "Contact Us — MahaYatra");
        model.addAttribute("activeNav", "contact");
        if (!model.containsAttribute("inquiryForm")) {
            model.addAttribute("inquiryForm", new ContactInquiryForm());
        }
        return "public/contact";
    }

    @PostMapping("/contact")
    public String submitContactForm(
            @Valid @ModelAttribute("inquiryForm") ContactInquiryForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("pageTitle", "Contact Us — MahaYatra");
            model.addAttribute("activeNav", "contact");
            return "public/contact";
        }

        contactInquiryService.submitInquiry(form);
        notificationClient.sendEmailAsync(
                form.getEmail(),
                "Inquiry Received — MahaYatra",
                "Namaste " + form.getName() + ",\n\n"
                        + "Thank you for contacting MahaYatra regarding: " + form.getSubject()
                        + "\nOur travel team will reply shortly.\n\n— MahaYatra Team");
        redirectAttributes.addFlashAttribute("successMessage",
                "Thank you! Your inquiry has been received. Our team will respond shortly.");
        return "redirect:/contact";
    }
}
