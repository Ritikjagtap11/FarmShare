
package com.farmshare.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

import org.json.JSONObject;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.farmshare.dto.PaymentOrderResponse;
import com.farmshare.dto.PaymentVerifyRequest;

import com.farmshare.entities.Booking;

import com.farmshare.enums.BookingStatus;
import com.farmshare.enums.PaymentMethod;
import com.farmshare.enums.PaymentStatus;

import com.farmshare.repository.BookingRepository;

import com.razorpay.Order;
import com.razorpay.Payment;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final BookingRepository bookingRepository;

    private final RazorpayClient razorpayClient;


    @Value("${razorpay.key.id}")
    private String keyId;


    @Value("${razorpay.key.secret}")
    private String keySecret;


    // =====================================
    // CREATE RAZORPAY PAYMENT ORDER
    // =====================================

    @Transactional(rollbackFor = Exception.class)
    public PaymentOrderResponse createOrder(
            Long bookingId,
            String userEmail) throws RazorpayException {

        // Fetch booking with write lock

        Booking booking = getOwnedBooking(
                bookingId,
                userEmail
        );


        // Check payment method

        validateOnlinePayment(booking);


        // Prevent duplicate payment

        if (booking.getPaymentStatus()
                == PaymentStatus.PAID) {

            throw new IllegalStateException(
                    "This booking is already paid."
            );
        }


        // Check booking status

        validateAcceptedBooking(booking);


        // Convert rupees into paise

        long amountInPaise =
                calculateAmountInPaise(booking);


        // Check existing Razorpay order

        String razorpayOrderId =
                booking.getRazorpayOrderId();


        // Create new order only if required

        if (razorpayOrderId == null
                || razorpayOrderId.isBlank()) {

            JSONObject orderRequest =
                    new JSONObject();


            orderRequest.put(
                    "amount",
                    amountInPaise
            );

            orderRequest.put(
                    "currency",
                    "INR"
            );

            orderRequest.put(
                    "receipt",
                    "booking_" + booking.getId()
            );

            orderRequest.put(
                    "partial_payment",
                    false
            );


            // Additional booking information

            JSONObject notes = new JSONObject();

            notes.put(
                    "booking_id",
                    booking.getId().toString()
            );

            orderRequest.put(
                    "notes",
                    notes
            );


            // Create Razorpay order

            Order order =
                    razorpayClient.orders.create(
                            orderRequest
                    );


            razorpayOrderId = order.get("id");


            // Store Razorpay order ID

            booking.setRazorpayOrderId(
                    razorpayOrderId
            );


            bookingRepository.save(booking);

        } else {

            // Verify existing order before reuse

            Order existingOrder =
                    razorpayClient.orders.fetch(
                            razorpayOrderId
                    );

            Number orderAmount =
                    existingOrder.get("amount");

            String currency =
                    existingOrder.get("currency");

            String status =
                    existingOrder.get("status");


            if (orderAmount.longValue() != amountInPaise
                    || !"INR".equals(currency)) {

                throw new IllegalStateException(
                        "Existing payment order amount does not match booking."
                );
            }


            if ("paid".equals(status)) {

                throw new IllegalStateException(
                        "Payment has already been received by Razorpay. Refresh payment status."
                );
            }
        }


        // Send payment details to frontend

        return new PaymentOrderResponse(

                booking.getId(),

                razorpayOrderId,

                amountInPaise,

                "INR",

                keyId,

                booking.getUser().getName(),

                booking.getUser().getEmail(),

                Objects.toString(
                        booking.getUser().getPhone(),
                        ""
                )

        );
    }


    // =====================================
    // VERIFY RAZORPAY PAYMENT
    // =====================================

    @Transactional(rollbackFor = Exception.class)
    public void verifyPayment(
            PaymentVerifyRequest request,
            String userEmail) throws RazorpayException {


        // Fetch booking

        Booking booking = getOwnedBooking(
                request.getBookingId(),
                userEmail
        );


        // Validate online payment method

        validateOnlinePayment(booking);


        // Validate Razorpay order ID

        if (booking.getRazorpayOrderId() == null

                || !booking.getRazorpayOrderId()
                    .equals(request.getRazorpayOrderId())) {

            throw new SecurityException(
                    "Invalid Razorpay order ID."
            );
        }


        // Prepare payment signature verification

        JSONObject attributes =
                new JSONObject();


        attributes.put(
                "razorpay_order_id",
                booking.getRazorpayOrderId()
        );

        attributes.put(
                "razorpay_payment_id",
                request.getRazorpayPaymentId()
        );

        attributes.put(
                "razorpay_signature",
                request.getRazorpaySignature()
        );


        // Verify Razorpay signature

        boolean signatureVerified =
                Utils.verifyPaymentSignature(
                        attributes,
                        keySecret
                );


        if (!signatureVerified) {

            throw new SecurityException(
                    "Payment signature verification failed."
            );
        }


        // Handle duplicate verification requests

        if (booking.getPaymentStatus()
                == PaymentStatus.PAID) {

            if (request.getRazorpayPaymentId()
                    .equals(booking.getRazorpayPaymentId())) {

                return;
            }

            throw new IllegalStateException(
                    "This booking is already paid."
            );
        }


        // Booking must be accepted

        validateAcceptedBooking(booking);


        // Fetch actual payment details from Razorpay

        Payment payment =
                razorpayClient.payments.fetch(
                        request.getRazorpayPaymentId()
                );


        // Validate payment details

        validateCapturedPayment(
                booking,
                payment
        );


        // Mark online payment as PAID

        saveSuccessfulPayment(
                booking,
                payment
        );

    }


    // =====================================
    // REFRESH ONLINE PAYMENT STATUS
    // =====================================

    @Transactional(rollbackFor = Exception.class)
    public boolean refreshPaymentStatus(
            Long bookingId,
            String userEmail) throws RazorpayException {

        Booking booking = getOwnedBooking(
                bookingId,
                userEmail
        );


        validateOnlinePayment(booking);


        if (booking.getPaymentStatus()
                == PaymentStatus.PAID) {

            return true;
        }


        validateAcceptedBooking(booking);


        if (booking.getRazorpayOrderId() == null) {

            return false;
        }


        // Fetch payments associated with stored order

        for (Payment payment :
                razorpayClient.orders.fetchPayments(
                        booking.getRazorpayOrderId()
                )) {

            String status = payment.get("status");


            if ("captured".equals(status)) {

                validateCapturedPayment(
                        booking,
                        payment
                );

                saveSuccessfulPayment(
                        booking,
                        payment
                );

                return true;
            }
        }


        return false;
    }


    // =====================================
    // VALIDATE CAPTURED PAYMENT
    // =====================================

    private void validateCapturedPayment(
            Booking booking,
            Payment payment) {


        String paymentOrderId =
                payment.get("order_id");

        String paymentStatus =
                payment.get("status");

        String paymentCurrency =
                payment.get("currency");

        Number paymentAmount =
                payment.get("amount");

        Number refundedAmount =
                payment.get("amount_refunded");


        // Validate order ID

        if (!booking.getRazorpayOrderId()
                .equals(paymentOrderId)) {

            throw new SecurityException(
                    "Payment does not belong to this booking."
            );
        }


        // Validate full payment amount

        long expectedAmount =
                calculateAmountInPaise(booking);


        if (paymentAmount == null
                || paymentAmount.longValue()
                    != expectedAmount) {

            throw new SecurityException(
                    "Payment amount does not match booking amount."
            );
        }


        // Validate currency

        if (!"INR".equals(paymentCurrency)) {

            throw new SecurityException(
                    "Invalid payment currency."
            );
        }


        // Check captured status

        if (!"captured".equals(paymentStatus)) {

            throw new IllegalStateException(
                    "Payment has not been captured yet. Please refresh payment status."
            );
        }


        // Do not accept refunded payments

        if (refundedAmount != null
                && refundedAmount.longValue() > 0) {

            throw new IllegalStateException(
                    "This payment has been refunded."
            );
        }
    }


    // =====================================
    // SAVE SUCCESSFUL PAYMENT
    // =====================================

    private void saveSuccessfulPayment(
            Booking booking,
            Payment payment) {

        String paymentId = payment.get("id");


        // Save Razorpay payment ID

        booking.setRazorpayPaymentId(
                paymentId
        );


        // Automatically mark as PAID

        booking.setPaymentStatus(
                PaymentStatus.PAID
        );


        // Booking status remains ACCEPTED.
        // Admin will confirm equipment handover.

        bookingRepository.save(booking);
    }


    // =====================================
    // GET BOOKING AND VALIDATE OWNERSHIP
    // =====================================

    private Booking getOwnedBooking(
            Long bookingId,
            String userEmail) {


        Booking booking = bookingRepository

                .findByIdForUpdate(bookingId)

                .orElseThrow(() ->

                        new IllegalArgumentException(
                                "Booking not found."
                        )

                );


        // Only booking owner can make payment

        if (!booking.getUser().getEmail()
                .equalsIgnoreCase(userEmail)) {

            throw new SecurityException(
                    "You are not authorized to pay for this booking."
            );
        }


        return booking;
    }


    // =====================================
    // VALIDATE ONLINE PAYMENT METHOD
    // =====================================

    private void validateOnlinePayment(
            Booking booking) {


        if (booking.getPaymentMethod()
                != PaymentMethod.ONLINE) {

            throw new IllegalStateException(
                    "Razorpay payment is available only for online bookings."
            );
        }
    }


    // =====================================
    // VALIDATE BOOKING STATUS
    // =====================================

    private void validateAcceptedBooking(
            Booking booking) {


        if (booking.getBookingStatus()
                != BookingStatus.ACCEPTED) {

            throw new IllegalStateException(
                    "Payment is allowed only after admin accepts the booking."
            );
        }
    }


    // =====================================
    // CONVERT RUPEES INTO PAISE
    // =====================================

    private long calculateAmountInPaise(
            Booking booking) {


        BigDecimal totalAmount =
                booking.getTotalAmount();


        if (totalAmount == null
                || totalAmount.signum() <= 0) {

            throw new IllegalArgumentException(
                    "Invalid booking amount."
            );
        }


        return totalAmount

                .setScale(
                        2,
                        RoundingMode.UNNECESSARY
                )

                .multiply(
                        BigDecimal.valueOf(100)
                )

                .longValueExact();
    }

}
