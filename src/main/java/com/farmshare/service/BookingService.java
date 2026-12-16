package com.farmshare.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.farmshare.entities.Booking;
import com.farmshare.entities.Equipment;
import com.farmshare.entities.User;
import com.farmshare.enums.BookingStatus;
import com.farmshare.enums.PaymentStatus;
import com.farmshare.repository.BookingRepository;
import com.farmshare.repository.EquipmentRepository;
import com.farmshare.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final EquipmentRepository equipmentRepository;
    private final UserRepository userRepository;

    // Fetch equipment for booking form
    public Equipment getEquipmentForBooking(Long equipmentId) {
        Equipment equipment = equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> new IllegalArgumentException("Equipment not found with ID: " + equipmentId));

        if (!Boolean.TRUE.equals(equipment.getAvailable())) {
            throw new IllegalStateException("This equipment is currently unavailable for booking.");
        }
        return equipment;
    }

    // Create a new PENDING booking
    @Transactional
    public Booking createBooking(Long equipmentId, String userEmail, LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("Start date and end date are required.");
        }
        if (startDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Start date cannot be in the past.");
        }
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("End date cannot be before start date.");
        }

        Equipment equipment = getEquipmentForBooking(equipmentId);

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("Logged-in user not found."));

        // Check overlapping ACCEPTED or ACTIVE bookings
        List<BookingStatus> blockingStatuses = List.of(BookingStatus.ACCEPTED, BookingStatus.ACTIVE);
        boolean hasOverlap = bookingRepository
                .existsByEquipment_IdAndBookingStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        equipmentId, blockingStatuses, endDate, startDate);

        if (hasOverlap) {
            throw new IllegalStateException("Equipment is already booked for the selected dates.");
        }

        // Inclusive days calculation (e.g., May 10 to May 12 = 3 days)
        long inclusiveDays = ChronoUnit.DAYS.between(startDate, endDate) + 1;
        BigDecimal totalAmount = equipment.getPricePerDay().multiply(BigDecimal.valueOf(inclusiveDays));

        Booking booking = Booking.builder()
                .startDate(startDate)
                .endDate(endDate)
                .totalAmount(totalAmount)
                .bookingStatus(BookingStatus.PENDING)
                .paymentStatus(PaymentStatus.PENDING)
                .user(user)
                .equipment(equipment)
                .build();

        return bookingRepository.save(booking);
    }

    // List all bookings of the logged-in user
    public List<Booking> getUserBookings(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));
        return bookingRepository.findByUser_Id(user.getId());
    }

    // Get details of a specific booking owned by the logged-in user
    public Booking getBookingDetailsForUser(Long bookingId, String userEmail) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found with ID: " + bookingId));

        if (!booking.getUser().getEmail().equalsIgnoreCase(userEmail)) {
            throw new SecurityException("You are not authorized to view this booking.");
        }
        return booking;
    }

    // Cancel eligible booking (PENDING or ACCEPTED)
    @Transactional
    public void cancelBooking(Long bookingId, String userEmail) {
        Booking booking = getBookingDetailsForUser(bookingId, userEmail);

        if (booking.getBookingStatus() != BookingStatus.PENDING
                && booking.getBookingStatus() != BookingStatus.ACCEPTED) {
            throw new IllegalStateException(
                    "Only PENDING or ACCEPTED bookings can be cancelled. Current status: " + booking.getBookingStatus());
        }

        booking.setBookingStatus(BookingStatus.CANCELLED);
        bookingRepository.save(booking);
    }
}