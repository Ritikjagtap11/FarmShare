package com.farmshare.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.farmshare.service.AdminBookingService;
import com.farmshare.service.AdminBookingService.DashboardStats;

import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
public class AdminDashboardController {

    private final AdminBookingService adminBookingService;


    // =====================================
    // ADMIN DASHBOARD
    // =====================================

    @GetMapping("/admin/dashboard")
    public String dashboard(Model model) {

        // Fetch dashboard statistics from service

        DashboardStats stats =
                adminBookingService.getDashboardStats();


        // Send dashboard statistics to Thymeleaf

        model.addAttribute("stats", stats);


        // Send recent bookings to Thymeleaf

        model.addAttribute(
                "recentBookings",
                stats.recentBookings()
        );


        // Return dashboard page

        return "admin/Dashboard";

    }

}
//package com.farmshare.controller;
//
//import com.farmshare.service.AdminBookingService;
//import org.springframework.stereotype.Controller;
//import org.springframework.ui.Model;
//import org.springframework.web.bind.annotation.GetMapping;
//
//@Controller
//public class AdminDashboardController {
//
//    private final AdminBookingService adminBookingService;
//
//    public AdminDashboardController(AdminBookingService adminBookingService) {
//        this.adminBookingService = adminBookingService;
//    }
//
//    // Access is restricted to ADMIN by SecurityConfig (/admin/** -> hasRole("ADMIN")).
//    @GetMapping("/admin/dashboard")
//    public String dashboard(Model model) {
//        model.addAttribute("stats", adminBookingService.getDashboardStats());
//        return "admin/dashboard";
//    }
//}
