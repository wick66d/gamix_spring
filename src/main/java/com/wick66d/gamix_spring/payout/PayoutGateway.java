package com.wick66d.gamix_spring.payout;

public interface PayoutGateway {
    String providerName();

    PayoutGatewaySession createSession(PayoutGatewayRequest request);
}
