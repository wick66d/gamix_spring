package com.wick66d.gamix_spring.payment;

import com.wick66d.gamix_spring.shared.Currency;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentGatewayRequest(UUID paymentId, UUID orderId, BigDecimal amount, Currency currency,
                                    String description) {
}
