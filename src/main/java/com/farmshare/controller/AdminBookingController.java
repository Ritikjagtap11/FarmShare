package com.farmshare.controller;

import com.farmshare.entities.Booking;
import com.farmshare.service.AdminBookingService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminBookingController {

    private final AdminBookingService adminBookingService;

    public AdminBookingController(AdminBookingService adminBookingService) {
        this.adminBookingService = adminBookingService;
    }

    // ---------- Booking requests ----------

    @GetMapping("/bookings")
    public String bookingRequests(Model model) {
        model.addAttribute("bookings", adminBookingService.getPendingRequests());
        return "admin/booking-requests";
    }

    @PostMapping("/bookings/{id}/decision")
    public String decide(@PathVariable Long id,
                         @RequestParam String decision,
                         RedirectAttributes redirect) {
        try {
            Booking booking = adminBookingService.decide(id, decision);
            String result = "ACCEPT".equalsIgnoreCase(decision) ? "approved" : "rejected";
            redirect.addFlashAttribute("success", "Booking #" + booking.getId() + " " + result + ".");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/bookings";
    }

    // ---------- Rentals ----------

    @GetMapping("/rentals")
    public String manageRentals(Model model) {
        model.addAttribute("rentals", adminBookingService.getRentals());
        return "admin/manage-rentals";
    }

    @PostMapping("/rentals/{id}/handover")
    public String handover(@PathVariable Long id,
                           @RequestParam(defaultValue = "false") boolean paymentReceived,
                           RedirectAttributes redirect) {
        try {
            adminBookingService.confirmHandover(id, paymentReceived);
            redirect.addFlashAttribute("success", "Handover confirmed for booking #" + id + ". The rental is now active.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/rentals";
    }

    @PostMapping("/rentals/{id}/return")
    public String confirmReturn(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            adminBookingService.confirmReturn(id);
            redirect.addFlashAttribute("success", "Return confirmed for booking #" + id + ". The rental is completed.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/rentals";
    }
}
