package com.example.oms.payment;

import java.math.BigDecimal;

public interface PaymentGateway {
    /** Returns the provider's payment reference, or throws if the payment is declined. */
    String charge(Long orderId, BigDecimal amount, String paymentMethod);
}
