package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.global_enums.Currency;

import java.math.BigDecimal;
import java.util.UUID;

public record PayableOrder(UUID orderId, UUID buyerId, BigDecimal totalAmount, Currency currency) {
}
