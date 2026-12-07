package com.wick66d.gamix_spring.payout;

import java.math.BigDecimal;
import java.util.UUID;

public record PayoutGatewayRequest(
        UUID payoutId,
        UUID sellerId,
        BigDecimal amount
) {
}
