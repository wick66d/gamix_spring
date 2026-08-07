package com.wick66d.gamix_spring.payment;

public record PaymentGatewaySession(String providerPaymentId, String checkoutUrl) {
}
