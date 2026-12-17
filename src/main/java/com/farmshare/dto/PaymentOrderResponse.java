
package com.farmshare.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PaymentOrderResponse {

    private Long bookingId;

    private String razorpayOrderId;

    private Long amount;

    private String currency;

    private String keyId;

    private String customerName;

    private String customerEmail;

    private String customerPhone;

}
