package com.farmshare.controller;

import com.farmshare.service.AdminBookingService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AdminDashboardController {

    private final AdminBookingService adminBookingService;

    public AdminDashboardController(AdminBookingService adminBookingService) {
        this.adminBookingService = adminBookingService;
    }

    // Access is restricted to ADMIN by SecurityConfig (/admin/** -> hasRole("ADMIN")).
    @GetMapping("/admin/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("stats", adminBookingService.getDashboardStats());
        return "admin/dashboard";
    }
}
