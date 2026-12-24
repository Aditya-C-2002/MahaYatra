package com.mahayatra.controller.publicsite;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Handles the public landing page for MahaYatra.
 */
@Controller
public class HomeController {

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("pageTitle", "MahaYatra — Explore Maharashtra");
        model.addAttribute("activeNav", "home");
        return "public/home";
    }
}
