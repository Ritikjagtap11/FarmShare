package com.farmshare.service;

import com.farmshare.entities.Booking;
import com.farmshare.enums.BookingStatus;
import com.farmshare.enums.PaymentStatus;
import com.farmshare.repository.BookingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Admin side of the booking lifecycle:
 * PENDING -> ACCEPTED / REJECTED -> ACTIVE (handover) -> COMPLETED (return).
 *
 * Uses only the standard JpaRepository methods of M4's BookingRepository,
 * so it compiles without waiting for custom query methods.
 */
@Service
@Transactional
public class AdminBookingService {

    /** Statuses that block the same equipment from being rented on overlapping dates. */
    private static final Set<BookingStatus> BLOCKING =
            EnumSet.of(BookingStatus.ACCEPTED, BookingStatus.ACTIVE);

    private final BookingRepository bookingRepository;

    public AdminBookingService(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    /** Summary numbers for the admin dashboard. */
    public record DashboardStats(long total, long pending, long accepted,
                                 long active, long completed, BigDecimal paidRevenue) {
    }

    // ---------- Queries ----------

    public List<Booking> getPendingRequests() {
        return bookingRepository.findAll().stream()
                .filter(b -> b.getBookingStatus() == BookingStatus.PENDING)
                .sorted(Comparator.comparing(Booking::getStartDate))
                .toList();
    }

    /** Accepted, active and completed bookings: active first, then waiting for handover, then history. */
    public List<Booking> getRentals() {
        return bookingRepository.findAll().stream()
                .filter(b -> b.getBookingStatus() == BookingStatus.ACCEPTED
                        || b.getBookingStatus() == BookingStatus.ACTIVE
                        || b.getBookingStatus() == BookingStatus.COMPLETED)
                .sorted(Comparator.comparingInt((Booking b) -> rank(b.getBookingStatus()))
                        .thenComparing(Booking::getStartDate, Comparator.reverseOrder()))
                .toList();
    }

    public DashboardStats getDashboardStats() {
        List<Booking> all = bookingRepository.findAll();
        BigDecimal paid = all.stream()
                .filter(b -> b.getPaymentStatus() == PaymentStatus.PAID)
                .map(Booking::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new DashboardStats(
                all.size(),
                count(all, BookingStatus.PENDING),
                count(all, BookingStatus.ACCEPTED),
                count(all, BookingStatus.ACTIVE),
                count(all, BookingStatus.COMPLETED),
                paid);
    }

    // ---------- Actions ----------

    /** Approve or reject a PENDING request. Approval rechecks date conflicts. */
    public Booking decide(Long id, String decision) {
        Booking booking = getBooking(id);
        requireStatus(booking, BookingStatus.PENDING,
                "Only pending requests can be approved or rejected.");

        if ("ACCEPT".equalsIgnoreCase(decision)) {
            if (hasConflict(booking)) {
                throw new IllegalStateException(
                        "Cannot approve: these dates overlap an accepted or active rental for the same equipment.");
            }
            booking.setBookingStatus(BookingStatus.ACCEPTED);
        } else if ("REJECT".equalsIgnoreCase(decision)) {
            booking.setBookingStatus(BookingStatus.REJECTED);
        } else {
            throw new IllegalArgumentException("Unknown decision. Choose approve or reject.");
        }
        return bookingRepository.save(booking);
    }

    /** ACCEPTED -> ACTIVE. Payment must be recorded as PAID before the equipment leaves. */
    public Booking confirmHandover(Long id, boolean paymentReceived) {
        Booking booking = getBooking(id);
        requireStatus(booking, BookingStatus.ACCEPTED,
                "Handover can only be confirmed for accepted bookings.");

        if (paymentReceived) {
            booking.setPaymentStatus(PaymentStatus.PAID);
        }
        if (booking.getPaymentStatus() != PaymentStatus.PAID) {
            throw new IllegalStateException("Record the payment before confirming handover.");
        }
        booking.setBookingStatus(BookingStatus.ACTIVE);
        return bookingRepository.save(booking);
    }

    /** ACTIVE -> COMPLETED. */
    public Booking confirmReturn(Long id) {
        Booking booking = getBooking(id);
        requireStatus(booking, BookingStatus.ACTIVE,
                "Return can only be confirmed for rentals that are currently active.");
        booking.setBookingStatus(BookingStatus.COMPLETED);
        return bookingRepository.save(booking);
    }

    // ---------- Helpers ----------

    private Booking getBooking(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Booking #" + id + " was not found."));
    }

    private void requireStatus(Booking booking, BookingStatus expected, String message) {
        if (booking.getBookingStatus() != expected) {
            throw new IllegalStateException(message);
        }
    }

    /** True if another ACCEPTED/ACTIVE booking for the same equipment overlaps these dates. */
    private boolean hasConflict(Booking booking) {
        Long equipmentId = booking.getEquipment().getId();
        return bookingRepository.findAll().stream().anyMatch(other ->
                !other.getId().equals(booking.getId())
                        && other.getEquipment().getId().equals(equipmentId)
                        && BLOCKING.contains(other.getBookingStatus())
                        && !other.getStartDate().isAfter(booking.getEndDate())
                        && !other.getEndDate().isBefore(booking.getStartDate()));
    }

    private long count(List<Booking> bookings, BookingStatus status) {
        return bookings.stream().filter(b -> b.getBookingStatus() == status).count();
    }

    private int rank(BookingStatus status) {
        return switch (status) {
            case ACTIVE -> 0;
            case ACCEPTED -> 1;
            default -> 2;
        };
    }
}
