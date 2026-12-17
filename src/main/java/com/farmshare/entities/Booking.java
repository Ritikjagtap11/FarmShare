package com.farmshare.entities;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.farmshare.enums.BookingStatus;
import com.farmshare.enums.PaymentStatus;

import jakarta.persistence.*;
import lombok.*;

import com.farmshare.enums.PaymentMethod;

@Entity
@Table(name = "bookings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"user", "equipment"})
@EqualsAndHashCode(exclude = {"user", "equipment"})
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "booking_status", nullable = false, length = 20)
    @Builder.Default
    private BookingStatus bookingStatus = BookingStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 20)
    @Builder.Default
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", length = 20)
    private PaymentMethod paymentMethod;

    @Column(name = "razorpay_order_id", 
            unique = true, length = 100)
    private String razorpayOrderId;

    @Column(name = "razorpay_payment_id", 
            unique = true, length = 100)
    private String razorpayPaymentId;

    // Many Bookings belong to One User
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // Many Bookings belong to One Equipment
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipment_id", nullable = false)
    private Equipment equipment;
}