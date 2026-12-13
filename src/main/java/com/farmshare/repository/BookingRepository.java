package com.farmshare.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.farmshare.entities.Booking;
import com.farmshare.enums.BookingStatus;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    // Get bookings of a particular user
    List<Booking> findByUser_Id(Long userId);

    // Get bookings of a particular status
    List<Booking> findByBookingStatus(BookingStatus status);

    // Get all bookings of a particular equipment
    List<Booking> findByEquipment_Id(Long equipmentId);

    // Check date overlap for accepted/active bookings
    boolean existsByEquipment_IdAndBookingStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            Long equipmentId,
            List<BookingStatus> statuses,
            LocalDate requestedEndDate,
            LocalDate requestedStartDate
    );
}