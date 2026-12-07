package com.wick66d.gamix_spring.payout;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Profile({"local", "test"})
@Component
@ConditionalOnProperty(name = "gamix.payout.provider", havingValue = "mock")
class MockPayoutGateway implements PayoutGateway {

    @Override
    public String providerName() {
        return "MOCK";
    }

    @Override
    public PayoutGatewaySession createSession(PayoutGatewayRequest request) {
        String providerPayoutId = "mockPayout_" + UUID.randomUUID();

        return new PayoutGatewaySession(providerPayoutId);
    }
}
