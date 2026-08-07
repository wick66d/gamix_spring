package com.wick66d.gamix_spring.payment;

import com.wick66d.gamix_spring.global_enums.Currency;
import com.wick66d.gamix_spring.global_enums.PaymentStatus;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentResponse(UUID paymentId, UUID orderId, String provider, String providerPaymentId,
                              PaymentStatus status, BigDecimal amount, Currency currency, String checkoutUrl) {
    public static PaymentResponse from(Payment payment){
        return new PaymentResponse(payment.getId(), payment.getOrderId(), payment.getProvider(), payment.getProviderPaymentId(),
                payment.getStatus(), payment.getAmount(), payment.getCurrency(), payment.getCheckoutUrl());
    }
}
