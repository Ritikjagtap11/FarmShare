package com.farmshare.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.farmshare.entities.Booking;
import com.farmshare.enums.BookingStatus;
import com.farmshare.enums.PaymentStatus;

//Razorpay
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

public interface BookingRepository
        extends JpaRepository<Booking, Long> {

    // Get latest 5 bookings for Admin Dashboard
    @EntityGraph(attributePaths = {"user", "equipment"})
    List<Booking> findTop5ByOrderByIdDesc();


    // Get bookings of a particular user
    List<Booking> findByUser_Id(Long userId);


    // Get user's bookings with equipment details
    @EntityGraph(attributePaths = {"equipment"})
    List<Booking> findByUser_Email(String email);


    // Get pending requests with user and equipment details
    @EntityGraph(attributePaths = {"user", "equipment"})
    List<Booking> findByBookingStatusOrderByStartDateAsc(
            BookingStatus status);


    // Get rentals with user and equipment details
    @EntityGraph(attributePaths = {"user", "equipment"})
    List<Booking> findByBookingStatusIn(
            List<BookingStatus> statuses);


    // Get bookings of a particular status
    List<Booking> findByBookingStatus(
            BookingStatus status);


    // Get all bookings of a particular equipment
    List<Booking> findByEquipment_Id(Long equipmentId);


    // Check date overlap for accepted and active bookings
    boolean existsByEquipment_IdAndBookingStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            Long equipmentId,
            List<BookingStatus> statuses,
            LocalDate requestedEndDate,
            LocalDate requestedStartDate
    );


    // Fetch booking with user and equipment details
    @EntityGraph(attributePaths = {"equipment", "user"})
    Optional<Booking> findWithDetailsById(Long id);


    // Count bookings by status
    long countByBookingStatus(BookingStatus status);


    // Calculate total paid revenue
    @Query("""
            SELECT COALESCE(SUM(b.totalAmount), 0)
            FROM Booking b
            WHERE b.paymentStatus = :paymentStatus
            """)
    java.math.BigDecimal calculateRevenueByPaymentStatus(
            @Param("paymentStatus") PaymentStatus paymentStatus);
    
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Booking b WHERE b.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") Long id);

}
//
//package com.farmshare.repository;
//
//import java.time.LocalDate;
//import java.util.List;
//import java.util.Optional;
//
//import org.springframework.data.jpa.repository.EntityGraph;
//import org.springframework.data.jpa.repository.JpaRepository;
//import org.springframework.data.jpa.repository.Query;
//import org.springframework.data.repository.query.Param;
//
//import com.farmshare.entities.Booking;
//import com.farmshare.enums.BookingStatus;
//import com.farmshare.enums.PaymentStatus;
//
//public interface BookingRepository extends JpaRepository<Booking, Long> {
//
//    // Get bookings of a particular user
//    List<Booking> findByUser_Id(Long userId);
//
//    // Get user's bookings with equipment details
//    @EntityGraph(attributePaths = {"equipment"})
//    List<Booking> findByUser_Email(String email);
//
//    // Get pending requests with user and equipment details
//    @EntityGraph(attributePaths = {"user", "equipment"})
//    List<Booking> findByBookingStatusOrderByStartDateAsc(BookingStatus status);
//
//    // Get rentals with user and equipment details
//    @EntityGraph(attributePaths = {"user", "equipment"})
//    List<Booking> findByBookingStatusIn(List<BookingStatus> statuses);
//
//    // Get bookings of a particular status
//    List<Booking> findByBookingStatus(BookingStatus status);
//
//    // Get all bookings of a particular equipment
//    List<Booking> findByEquipment_Id(Long equipmentId);
//
//    // Check date overlap for accepted/active bookings
//    boolean existsByEquipment_IdAndBookingStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
//            Long equipmentId,
//            List<BookingStatus> statuses,
//            LocalDate requestedEndDate,
//            LocalDate requestedStartDate
//    );
//
//    // Fetch booking with user and equipment
//    @EntityGraph(attributePaths = {"equipment", "user"})
//    Optional<Booking> findWithDetailsById(Long id);
//
//    // Count bookings by status
//    long countByBookingStatus(BookingStatus status);
//
//    // Calculate total paid revenue in the database
//    @Query("""
//           SELECT COALESCE(SUM(b.totalAmount), 0)
//           FROM Booking b
//           WHERE b.paymentStatus = :paymentStatus
//           """)
//    java.math.BigDecimal calculateRevenueByPaymentStatus(
//            @Param("paymentStatus") PaymentStatus paymentStatus);
//}
