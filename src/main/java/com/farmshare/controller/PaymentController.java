
package com.farmshare.controller;

import java.security.Principal;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.farmshare.dto.PaymentOrderResponse;
import com.farmshare.dto.PaymentVerifyRequest;

import com.farmshare.service.PaymentService;

import com.razorpay.RazorpayException;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;


    // =====================================
    // CREATE RAZORPAY ORDER
    // =====================================

    @PostMapping("/create-order/{bookingId}")
    public ResponseEntity<?> createOrder(

            @PathVariable Long bookingId,

            Principal principal) {

        try {

            PaymentOrderResponse response =
                    paymentService.createOrder(

                            bookingId,

                            principal.getName()

                    );


            return ResponseEntity.ok(response);


        } catch (SecurityException ex) {

            return ResponseEntity

                    .status(HttpStatus.FORBIDDEN)

                    .body(Map.of(

                            "success", false,

                            "message", ex.getMessage()

                    ));


        } catch (IllegalArgumentException
                | IllegalStateException ex) {

            return ResponseEntity

                    .badRequest()

                    .body(Map.of(

                            "success", false,

                            "message", ex.getMessage()

                    ));


        } catch (RazorpayException ex) {

            return ResponseEntity

                    .status(HttpStatus.BAD_GATEWAY)

                    .body(Map.of(

                            "success", false,

                            "message",
                            "Unable to create Razorpay order. Please try again."

                    ));
        }
    }


    // =====================================
    // VERIFY RAZORPAY PAYMENT
    // =====================================

    @PostMapping("/verify")
    public ResponseEntity<?> verifyPayment(

            @Valid @RequestBody
            PaymentVerifyRequest request,

            Principal principal) {


        try {

            paymentService.verifyPayment(

                    request,

                    principal.getName()

            );


            return ResponseEntity.ok(

                    Map.of(

                            "success", true,

                            "message",
                            "Payment completed successfully.",

                            "paymentStatus", "PAID",

                            "bookingId",
                            request.getBookingId()

                    )

            );


        } catch (SecurityException ex) {

            return ResponseEntity

                    .status(HttpStatus.FORBIDDEN)

                    .body(Map.of(

                            "success", false,

                            "message", ex.getMessage()

                    ));


        } catch (IllegalArgumentException
                | IllegalStateException ex) {

            return ResponseEntity

                    .badRequest()

                    .body(Map.of(

                            "success", false,

                            "message", ex.getMessage()

                    ));


        } catch (RazorpayException ex) {

            return ResponseEntity

                    .status(HttpStatus.BAD_GATEWAY)

                    .body(Map.of(

                            "success", false,

                            "message",
                            "Unable to verify payment. Please refresh payment status."

                    ));
        }
    }


    // =====================================
    // REFRESH PAYMENT STATUS
    // =====================================

    @PostMapping("/refresh/{bookingId}")
    public ResponseEntity<?> refreshPaymentStatus(

            @PathVariable Long bookingId,

            Principal principal) {


        try {

            boolean paid =
                    paymentService.refreshPaymentStatus(

                            bookingId,

                            principal.getName()

                    );


            if (paid) {

                return ResponseEntity.ok(

                        Map.of(

                                "success", true,

                                "paymentStatus", "PAID",

                                "message",
                                "Payment verified successfully."

                        )

                );
            }


            return ResponseEntity.ok(

                    Map.of(

                            "success", true,

                            "paymentStatus", "PENDING",

                            "message",
                            "Payment has not been completed yet."

                    )

            );


        } catch (SecurityException ex) {

            return ResponseEntity

                    .status(HttpStatus.FORBIDDEN)

                    .body(Map.of(

                            "success", false,

                            "message", ex.getMessage()

                    ));


        } catch (IllegalArgumentException
                | IllegalStateException ex) {

            return ResponseEntity

                    .badRequest()

                    .body(Map.of(

                            "success", false,

                            "message", ex.getMessage()

                    ));


        } catch (RazorpayException ex) {

            return ResponseEntity

                    .status(HttpStatus.BAD_GATEWAY)

                    .body(Map.of(

                            "success", false,

                            "message",
                            "Unable to refresh payment status."

                    ));
        }
    }

}
