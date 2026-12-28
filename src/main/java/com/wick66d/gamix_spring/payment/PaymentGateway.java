package com.wick66d.gamix_spring.payment;

public interface PaymentGateway {
    String providerName();

    PaymentGatewaySession createSession(PaymentGatewayRequest request);

    PaymentGatewaySession refund(PaymentGatewayRequest request);

}
