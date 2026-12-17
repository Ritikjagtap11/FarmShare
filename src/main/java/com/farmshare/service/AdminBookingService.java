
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
import com.farmshare.enums.PaymentMethod;
import com.farmshare.enums.PaymentStatus;
import com.farmshare.repository.BookingRepository;
import com.farmshare.repository.EquipmentRepository;
import com.farmshare.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class AdminBookingService {

    private final BookingRepository bookingRepository;

    private final UserRepository userRepository;

    private final EquipmentRepository equipmentRepository;


    // Booking statuses which block other bookings

    private static final Set<BookingStatus> BLOCKING =
            EnumSet.of(
                    BookingStatus.ACCEPTED,
                    BookingStatus.ACTIVE
            );


    // =====================================
    // ADMIN DASHBOARD STATISTICS
    // =====================================

    public record DashboardStats(

            long totalUsers,

            long totalEquipment,

            long total,

            long pending,

            long accepted,

            long active,

            long completed,

            BigDecimal paidRevenue,

            List<Booking> recentBookings

    ) {
    }


    // =====================================
    // GET DASHBOARD STATISTICS
    // =====================================

    @Transactional(readOnly = true)
    public DashboardStats getDashboardStats() {

        // Total registered accounts

        long totalUsers = userRepository.count();


        // Total equipment

        long totalEquipment = equipmentRepository.count();


        // Total bookings

        long totalBookings = bookingRepository.count();


        // Pending bookings

        long pendingBookings =
                bookingRepository.countByBookingStatus(
                        BookingStatus.PENDING);


        // Accepted bookings

        long acceptedBookings =
                bookingRepository.countByBookingStatus(
                        BookingStatus.ACCEPTED);


        // Active rentals

        long activeRentals =
                bookingRepository.countByBookingStatus(
                        BookingStatus.ACTIVE);


        // Completed rentals

        long completedRentals =
                bookingRepository.countByBookingStatus(
                        BookingStatus.COMPLETED);


        // Total paid revenue (CASH + ONLINE)

        BigDecimal totalRevenue =
                bookingRepository.calculateRevenueByPaymentStatus(
                        PaymentStatus.PAID);


        // Latest 5 bookings

        List<Booking> recentBookings =
                bookingRepository.findTop5ByOrderByIdDesc();


        return new DashboardStats(

                totalUsers,

                totalEquipment,

                totalBookings,

                pendingBookings,

                acceptedBookings,

                activeRentals,

                completedRentals,

                totalRevenue,

                recentBookings

        );
    }


    // =====================================
    // GET PENDING BOOKING REQUESTS
    // =====================================

    @Transactional(readOnly = true)
    public List<Booking> getPendingRequests() {

        return bookingRepository
                .findByBookingStatusOrderByStartDateAsc(
                        BookingStatus.PENDING);
    }


    // =====================================
    // GET RENTALS
    // =====================================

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

                                (Booking b) ->
                                        rank(b.getBookingStatus())

                        ).thenComparing(

                                Booking::getStartDate,

                                Comparator.reverseOrder()

                        )

                )

                .toList();
    }


    // =====================================
    // APPROVE OR REJECT BOOKING
    // =====================================

    public Booking decide(Long id, String decision) {

        Booking booking = getBooking(id);

        requireStatus(

                booking,

                BookingStatus.PENDING,

                "Only pending requests can be approved or rejected."

        );


        if ("ACCEPT".equalsIgnoreCase(decision)) {

            // Check equipment date conflict

            if (hasConflict(booking)) {

                throw new IllegalStateException(

                        "Cannot approve: these dates overlap an accepted or active rental for the same equipment."

                );
            }

            booking.setBookingStatus(
                    BookingStatus.ACCEPTED);

        }

        else if ("REJECT".equalsIgnoreCase(decision)) {

            booking.setBookingStatus(
                    BookingStatus.REJECTED);

        }

        else {

            throw new IllegalArgumentException(

                    "Unknown decision. Choose approve or reject."

            );
        }

        return bookingRepository.save(booking);
    }


    // =====================================
    // MARK CASH PAYMENT AS PAID
    // PENDING -> PAID
    // =====================================

    public void markAsPaid(Long bookingId) {

        Booking booking = getBooking(bookingId);


        // Booking must be accepted

        requireStatus(

                booking,

                BookingStatus.ACCEPTED,

                "Booking must be accepted before payment."

        );


        // Manual payment only allowed for CASH

        if (booking.getPaymentMethod()
                != PaymentMethod.CASH) {

            throw new IllegalStateException(

                    "Only cash payments can be marked as paid manually."

            );
        }


        // Prevent duplicate payment

        if (booking.getPaymentStatus()
                == PaymentStatus.PAID) {

            throw new IllegalStateException(

                    "Payment is already completed."

            );
        }


        // Update payment status

        booking.setPaymentStatus(
                PaymentStatus.PAID);


        // Save payment status

        bookingRepository.save(booking);
    }


    // =====================================
    // CONFIRM EQUIPMENT HANDOVER
    // ACCEPTED -> ACTIVE
    // =====================================

    public Booking confirmHandover(Long id) {

        Booking booking = getBooking(id);


        // Booking must be accepted

        requireStatus(

                booking,

                BookingStatus.ACCEPTED,

                "Handover can only be confirmed for accepted bookings."

        );


        // Full payment must be completed

        if (booking.getPaymentStatus()
                != PaymentStatus.PAID) {

            throw new IllegalStateException(

                    "Complete full payment before confirming equipment handover."

            );
        }


        // Update booking status to ACTIVE

        booking.setBookingStatus(
                BookingStatus.ACTIVE);


        // Save booking

        return bookingRepository.save(booking);
    }


    // =====================================
    // EXISTING CONTROLLER COMPATIBILITY
    // =====================================

    public Booking confirmHandover(
            Long id,
            boolean paymentReceived) {

        // Payment cannot be updated from handover.
        // Only the stored payment status is checked.

        return confirmHandover(id);
    }


    // =====================================
    // CONFIRM EQUIPMENT RETURN
    // ACTIVE -> COMPLETED
    // =====================================

    public Booking confirmReturn(Long id) {

        Booking booking = getBooking(id);

        requireStatus(

                booking,

                BookingStatus.ACTIVE,

                "Return can only be confirmed for rentals that are currently active."

        );


        booking.setBookingStatus(
                BookingStatus.COMPLETED);


        return bookingRepository.save(booking);
    }


    // =====================================
    // GET BOOKING BY ID WITH WRITE LOCK
    // =====================================

    private Booking getBooking(Long id) {

        bookingRepository.findByIdForUpdate(id)

                .orElseThrow(() ->

                        new IllegalArgumentException(

                                "Booking #" + id + " was not found."

                        )

                );

        return bookingRepository.findWithDetailsById(id)

                .orElseThrow(() ->

                        new IllegalArgumentException(

                                "Booking #" + id + " was not found."

                        )

                );
    }


    // =====================================
    // VALIDATE BOOKING STATUS
    // =====================================

    private void requireStatus(

            Booking booking,

            BookingStatus expected,

            String message) {

        if (booking.getBookingStatus() != expected) {

            throw new IllegalStateException(message);

        }
    }


    // =====================================
    // CHECK BOOKING DATE CONFLICT
    // =====================================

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


    // =====================================
    // RENTAL SORTING PRIORITY
    // =====================================

    private int rank(BookingStatus status) {

        return switch (status) {

            case ACTIVE -> 0;

            case ACCEPTED -> 1;

            default -> 2;

        };
    }

}

//package com.farmshare.service;
//
//import java.math.BigDecimal;
//import java.util.Comparator;
//import java.util.EnumSet;
//import java.util.List;
//import java.util.Set;
//
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//
//import com.farmshare.entities.Booking;
//import com.farmshare.enums.BookingStatus;
//import com.farmshare.enums.PaymentStatus;
//import com.farmshare.repository.BookingRepository;
//
//import lombok.RequiredArgsConstructor;
//
//@Service
//@RequiredArgsConstructor
//@Transactional
//public class AdminBookingService {
//
//    private static final Set<BookingStatus> BLOCKING =
//            EnumSet.of(BookingStatus.ACCEPTED, BookingStatus.ACTIVE);
//
//    private final BookingRepository bookingRepository;
//
//    public record DashboardStats(
//            long total,
//            long pending,
//            long accepted,
//            long active,
//            long completed,
//            BigDecimal paidRevenue) {
//    }
//
//    // ---------- Queries ----------
//
//    // Get only pending requests with user and equipment details
//    @Transactional(readOnly = true)
//    public List<Booking> getPendingRequests() {
//        return bookingRepository.findByBookingStatusOrderByStartDateAsc(
//                BookingStatus.PENDING);
//    }
//
//    // Get accepted, active and completed rentals
//    @Transactional(readOnly = true)
//    public List<Booking> getRentals() {
//
//        List<BookingStatus> statuses = List.of(
//                BookingStatus.ACCEPTED,
//                BookingStatus.ACTIVE,
//                BookingStatus.COMPLETED
//        );
//
//        return bookingRepository.findByBookingStatusIn(statuses)
//                .stream()
//                .sorted(
//                    Comparator.comparingInt(
//                        (Booking b) -> rank(b.getBookingStatus())
//                    ).thenComparing(
//                        Booking::getStartDate,
//                        Comparator.reverseOrder()
//                    )
//                )
//                .toList();
//    }
//
//    // Dashboard statistics calculated by database queries
//    @Transactional(readOnly = true)
//    public DashboardStats getDashboardStats() {
//
//        return new DashboardStats(
//                bookingRepository.count(),
//                bookingRepository.countByBookingStatus(BookingStatus.PENDING),
//                bookingRepository.countByBookingStatus(BookingStatus.ACCEPTED),
//                bookingRepository.countByBookingStatus(BookingStatus.ACTIVE),
//                bookingRepository.countByBookingStatus(BookingStatus.COMPLETED),
//                bookingRepository.calculateRevenueByPaymentStatus(PaymentStatus.PAID)
//        );
//    }
//
//    // ---------- Actions ----------
//
//    // Approve or reject a pending request
//    public Booking decide(Long id, String decision) {
//
//        Booking booking = getBooking(id);
//
//        requireStatus(
//                booking,
//                BookingStatus.PENDING,
//                "Only pending requests can be approved or rejected."
//        );
//
//        if ("ACCEPT".equalsIgnoreCase(decision)) {
//
//            if (hasConflict(booking)) {
//                throw new IllegalStateException(
//                        "Cannot approve: these dates overlap an accepted or active rental for the same equipment."
//                );
//            }
//
//            booking.setBookingStatus(BookingStatus.ACCEPTED);
//
//        } else if ("REJECT".equalsIgnoreCase(decision)) {
//
//            booking.setBookingStatus(BookingStatus.REJECTED);
//
//        } else {
//            throw new IllegalArgumentException(
//                    "Unknown decision. Choose approve or reject."
//            );
//        }
//
//        return bookingRepository.save(booking);
//    }
//
//    // ACCEPTED -> ACTIVE
//    // Payment must be recorded before handover
//    public Booking confirmHandover(Long id, boolean paymentReceived) {
//
//        Booking booking = getBooking(id);
//
//        requireStatus(
//                booking,
//                BookingStatus.ACCEPTED,
//                "Handover can only be confirmed for accepted bookings."
//        );
//
//        if (paymentReceived) {
//            booking.setPaymentStatus(PaymentStatus.PAID);
//        }
//
//        if (booking.getPaymentStatus() != PaymentStatus.PAID) {
//            throw new IllegalStateException(
//                    "Record the payment before confirming handover."
//            );
//        }
//
//        booking.setBookingStatus(BookingStatus.ACTIVE);
//
//        return bookingRepository.save(booking);
//    }
//
//    // ACTIVE -> COMPLETED
//    public Booking confirmReturn(Long id) {
//
//        Booking booking = getBooking(id);
//
//        requireStatus(
//                booking,
//                BookingStatus.ACTIVE,
//                "Return can only be confirmed for rentals that are currently active."
//        );
//
//        booking.setBookingStatus(BookingStatus.COMPLETED);
//
//        return bookingRepository.save(booking);
//    }
//
//    // ---------- Helpers ----------
//
//    private Booking getBooking(Long id) {
//        return bookingRepository.findWithDetailsById(id)
//                .orElseThrow(() ->
//                        new IllegalArgumentException(
//                                "Booking #" + id + " was not found."
//                        )
//                );
//    }
//
//    private void requireStatus(
//            Booking booking,
//            BookingStatus expected,
//            String message) {
//
//        if (booking.getBookingStatus() != expected) {
//            throw new IllegalStateException(message);
//        }
//    }
//
//    // Check conflicts directly in the database
//    private boolean hasConflict(Booking booking) {
//
//        List<BookingStatus> blockingStatuses =
//                List.copyOf(BLOCKING);
//
//        return bookingRepository
//                .existsByEquipment_IdAndBookingStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
//                        booking.getEquipment().getId(),
//                        blockingStatuses,
//                        booking.getEndDate(),
//                        booking.getStartDate()
//                );
//    }
//
//    private int rank(BookingStatus status) {
//        return switch (status) {
//            case ACTIVE -> 0;
//            case ACCEPTED -> 1;
//            default -> 2;
//        };
//    }
//}
