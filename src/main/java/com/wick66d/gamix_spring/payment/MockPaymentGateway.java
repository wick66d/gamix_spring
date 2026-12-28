package com.wick66d.gamix_spring.payment;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Profile({"local", "test"})
@Component
@ConditionalOnProperty(name = "gamix.payment.provider", havingValue = "mock")
public class MockPaymentGateway implements PaymentGateway {

    @Override
    public String providerName() {
        return "MOCK";
    }

    @Override
    public PaymentGatewaySession createSession(PaymentGatewayRequest request) {
        String providerPaymentId = "mock_" + UUID.randomUUID();

        String checkoutUrl = "/payments/mock/checkout/" + providerPaymentId;

        return new PaymentGatewaySession(providerPaymentId, checkoutUrl);
    }

    @Override
    public PaymentGatewaySession refund(PaymentGatewayRequest request) {
        String providerPaymentId = "mockRefund_" + UUID.randomUUID();

        String refundUrl = "/refunds/mock/begin/" + providerPaymentId;

        return new PaymentGatewaySession(providerPaymentId, refundUrl);
    }


}
