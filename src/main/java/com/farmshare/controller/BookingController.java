package com.farmshare.controller;

import java.security.Principal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.farmshare.entities.Booking;
import com.farmshare.entities.Equipment;
import com.farmshare.service.BookingService;

import lombok.RequiredArgsConstructor;
import com.farmshare.enums.PaymentMethod;

@Controller
@RequestMapping("/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    // 1. GET /bookings/new/{equipmentId} -> Booking form
    @GetMapping("/new/{equipmentId}")
    public String showBookingForm(@PathVariable Long equipmentId, Model model, RedirectAttributes redirectAttributes) {
        try {
            Equipment equipment = bookingService.getEquipmentForBooking(equipmentId);
            model.addAttribute("equipment", equipment);
            model.addAttribute("today", LocalDate.now());
            return "booking/booking-form";
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/equipment";
        }
    }

    // 2. POST /bookings/create -> Submit booking
    @PostMapping("/create")
    public String createBooking(

            @RequestParam Long equipmentId,

            @RequestParam
            @DateTimeFormat(
                iso = DateTimeFormat.ISO.DATE
            )
            LocalDate startDate,

            @RequestParam
            @DateTimeFormat(
                iso = DateTimeFormat.ISO.DATE
            )
            LocalDate endDate,

            @RequestParam PaymentMethod paymentMethod,

            Principal principal,

            RedirectAttributes redirectAttributes) {

        try {

            Booking savedBooking =
                    bookingService.createBooking(
                        equipmentId,
                        principal.getName(),
                        startDate,
                        endDate,
                        paymentMethod
                    );

            redirectAttributes.addFlashAttribute(
                "successMessage",
                "Booking request submitted successfully!"
                + " Booking ID: #"
                + savedBooking.getId()
            );

            return "redirect:/bookings/"
                    + savedBooking.getId();

        } catch (RuntimeException ex) {

            redirectAttributes.addFlashAttribute(
                "errorMessage",
                ex.getMessage()
            );

            return "redirect:/bookings/new/"
                    + equipmentId;
        }
    }
//    @PostMapping("/create")
//    public String createBooking(
//            @RequestParam Long equipmentId,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
//            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
//            Principal principal,
//            RedirectAttributes redirectAttributes) {
//        try {
//            Booking savedBooking = bookingService.createBooking(equipmentId, principal.getName(), startDate, endDate);
//            redirectAttributes.addFlashAttribute("successMessage",
//                    "Booking request submitted successfully! Booking ID: #" + savedBooking.getId());
//            return "redirect:/bookings/" + savedBooking.getId();
//        } catch (RuntimeException ex) {
//            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
//            return "redirect:/bookings/new/" + equipmentId;
//        }
//    }

    // 3. GET /bookings/my -> My bookings
    @GetMapping("/my")
    public String myBookings(Principal principal, Model model) {
        model.addAttribute("bookings", bookingService.getUserBookings(principal.getName()));
        return "booking/my-bookings";
    }

    // 4. GET /bookings/{id} -> Booking details
    @GetMapping("/{id}")
    public String bookingDetails(@PathVariable Long id, Principal principal, Model model,
            RedirectAttributes redirectAttributes) {
        try {
            Booking booking = bookingService.getBookingDetailsForUser(id, principal.getName());
            long totalDays = ChronoUnit.DAYS.between(booking.getStartDate(), booking.getEndDate()) + 1;
            model.addAttribute("booking", booking);
            model.addAttribute("totalDays", totalDays);
            return "booking/booking-details";
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/bookings/my";
        }
    }

    // 5. POST /bookings/cancel/{id} -> Cancel eligible booking
    @PostMapping("/cancel/{id}")
    public String cancelBooking(@PathVariable Long id, Principal principal, RedirectAttributes redirectAttributes) {
        try {
            bookingService.cancelBooking(id, principal.getName());
            redirectAttributes.addFlashAttribute("successMessage", "Booking #" + id + " has been cancelled.");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/bookings/" + id;
    }
}