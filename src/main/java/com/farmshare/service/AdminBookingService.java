
package com.farmshare.service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.farmshare.entities.Booking;
import com.farmshare.enums.BookingStatus;
import com.farmshare.enums.PaymentStatus;
import com.farmshare.repository.BookingRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class AdminBookingService {

    private static final Set<BookingStatus> BLOCKING =
            EnumSet.of(BookingStatus.ACCEPTED, BookingStatus.ACTIVE);

    private final BookingRepository bookingRepository;

    public record DashboardStats(
            long total,
            long pending,
            long accepted,
            long active,
            long completed,
            BigDecimal paidRevenue) {
    }

    // ---------- Queries ----------

    // Get only pending requests with user and equipment details
    @Transactional(readOnly = true)
    public List<Booking> getPendingRequests() {
        return bookingRepository.findByBookingStatusOrderByStartDateAsc(
                BookingStatus.PENDING);
    }

    // Get accepted, active and completed rentals
    @Transactional(readOnly = true)
    public List<Booking> getRentals() {

        List<BookingStatus> statuses = List.of(
                BookingStatus.ACCEPTED,
                BookingStatus.ACTIVE,
                BookingStatus.COMPLETED
        );

        return bookingRepository.findByBookingStatusIn(statuses)
                .stream()
                .sorted(
                    Comparator.comparingInt(
                        (Booking b) -> rank(b.getBookingStatus())
                    ).thenComparing(
                        Booking::getStartDate,
                        Comparator.reverseOrder()
                    )
                )
                .toList();
    }

    // Dashboard statistics calculated by database queries
    @Transactional(readOnly = true)
    public DashboardStats getDashboardStats() {

        return new DashboardStats(
                bookingRepository.count(),
                bookingRepository.countByBookingStatus(BookingStatus.PENDING),
                bookingRepository.countByBookingStatus(BookingStatus.ACCEPTED),
                bookingRepository.countByBookingStatus(BookingStatus.ACTIVE),
                bookingRepository.countByBookingStatus(BookingStatus.COMPLETED),
                bookingRepository.calculateRevenueByPaymentStatus(PaymentStatus.PAID)
        );
    }

    // ---------- Actions ----------

    // Approve or reject a pending request
    public Booking decide(Long id, String decision) {

        Booking booking = getBooking(id);

        requireStatus(
                booking,
                BookingStatus.PENDING,
                "Only pending requests can be approved or rejected."
        );

        if ("ACCEPT".equalsIgnoreCase(decision)) {

            if (hasConflict(booking)) {
                throw new IllegalStateException(
                        "Cannot approve: these dates overlap an accepted or active rental for the same equipment."
                );
            }

            booking.setBookingStatus(BookingStatus.ACCEPTED);

        } else if ("REJECT".equalsIgnoreCase(decision)) {

            booking.setBookingStatus(BookingStatus.REJECTED);

        } else {
            throw new IllegalArgumentException(
                    "Unknown decision. Choose approve or reject."
            );
        }

        return bookingRepository.save(booking);
    }

    // ACCEPTED -> ACTIVE
    // Payment must be recorded before handover
    public Booking confirmHandover(Long id, boolean paymentReceived) {

        Booking booking = getBooking(id);

        requireStatus(
                booking,
                BookingStatus.ACCEPTED,
                "Handover can only be confirmed for accepted bookings."
        );

        if (paymentReceived) {
            booking.setPaymentStatus(PaymentStatus.PAID);
        }

        if (booking.getPaymentStatus() != PaymentStatus.PAID) {
            throw new IllegalStateException(
                    "Record the payment before confirming handover."
            );
        }

        booking.setBookingStatus(BookingStatus.ACTIVE);

        return bookingRepository.save(booking);
    }

    // ACTIVE -> COMPLETED
    public Booking confirmReturn(Long id) {

        Booking booking = getBooking(id);

        requireStatus(
                booking,
                BookingStatus.ACTIVE,
                "Return can only be confirmed for rentals that are currently active."
        );

        booking.setBookingStatus(BookingStatus.COMPLETED);

        return bookingRepository.save(booking);
    }

    // ---------- Helpers ----------

    private Booking getBooking(Long id) {
        return bookingRepository.findWithDetailsById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Booking #" + id + " was not found."
                        )
                );
    }

    private void requireStatus(
            Booking booking,
            BookingStatus expected,
            String message) {

        if (booking.getBookingStatus() != expected) {
            throw new IllegalStateException(message);
        }
    }

    // Check conflicts directly in the database
    private boolean hasConflict(Booking booking) {

        List<BookingStatus> blockingStatuses =
                List.copyOf(BLOCKING);

        return bookingRepository
                .existsByEquipment_IdAndBookingStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        booking.getEquipment().getId(),
                        blockingStatuses,
                        booking.getEndDate(),
                        booking.getStartDate()
                );
    }

    private int rank(BookingStatus status) {
        return switch (status) {
            case ACTIVE -> 0;
            case ACCEPTED -> 1;
            default -> 2;
        };
    }
}
