package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.shared.Currency;
import com.wick66d.gamix_spring.store.CategoryType;
import com.wick66d.gamix_spring.store.ListingReservation;
import com.wick66d.gamix_spring.store.ListingType;
import org.jspecify.annotations.NonNull;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class OrderFixtures {
    public static final Instant CURRENT = Instant.parse("2026-07-17T21:41:00Z");
    public static final Instant LATER = Instant.parse("2026-07-17T21:42:00Z");
    public static final Instant EXPIRATION = Instant.parse("2026-07-17T21:43:00Z");
    public static final Instant AUTO_COMPLETE_AT = CURRENT.plus(Duration.ofHours(24));
    public static final Instant ACCEPT_BY = CURRENT.plus(Duration.ofHours(24));
    public static final Instant DELIVER_BY = CURRENT.plus(Duration.ofHours(24));
    public static final UUID BUYER_ID = UUID.fromString("20000000-0000-0000-0000-000000000002");
    public static final UUID SELLER_ID = UUID.fromString("10000000-0000-0000-0000-000000000001");
    public static final String TITLE = "10000 WoW gold";
    public static final Long LISTING_ID = 1448L;
    public static final UUID RESERVATION_ID = UUID.fromString("30000000-0000-0000-0000-000000000003");
    public static FeePolicyImpl feePolicyImpl = new FeePolicyImpl(new FeeProperties(getCategoryTypeFeeRateMap(), new FeeRate(BigDecimal.valueOf(0.04), BigDecimal.valueOf(0.20))));
    public static final Long quantity = 2L;

    public static Order pendingOrder() {
        return pendingOrder(ListingType.INGAMEMANUALTRADE, RESERVATION_ID);
    }

    public static Order pendingOrder(UUID reservationId) {
        return pendingOrder(ListingType.INGAMEMANUALTRADE, reservationId);
    }

    public static Order pendingOrder(ListingType listingType) {
        return pendingOrder(listingType, RESERVATION_ID);
    }

    public static Order pendingOrder(ListingType listingType, UUID reservationId) {
        return Order.createPendingOrder(createOrderDetails(reservationId), createListingSnapshot(listingType), feePolicyImpl, quantity);
    }

    public static Order processingOrder(Order order) {
        order.beginPayment(BUYER_ID, PaymentMethod.EXTERNAL, feePolicyImpl, CURRENT);
        return order;
    }

    public static Order confirmedOrder(Order order) {
        order.markPaid(CURRENT, ACCEPT_BY);
        return order;
    }

    public static Order inFulfillmentOrder(UUID sellerId, Order order) {
        order.startFulfillment(sellerId, CURRENT, DELIVER_BY);
        return order;
    }

    public static Order completedOrder(UUID buyerId, Order order, Instant now) {
        order.completeByBuyer(buyerId, now);
        return order;
    }

    public static Order refundPendingOrder(Order order) {
        order.startRefund(RefundDecision.sellerDidNotAnswerDispute(), CURRENT);
        return order;
    }

    public static Order refundedOrder(Order order) {
        refundPendingOrder(order).markRefund(CURRENT);
        return order;
    }

    public static Order disputedOrder(UUID buyerId, Order order) {
        order.openDispute(buyerId, CURRENT);
        return order;
    }

    public static Order deliveredOrder(UUID sellerId, Order order) {
        order.deliver(sellerId, CURRENT, AUTO_COMPLETE_AT);
        return order;
    }

    public static Order autoDeliveredOrder() {
        Order order = confirmedOrder(processingOrder(pendingOrder(ListingType.AUTODELIVERY)));
        order.deliverAutomatically(CURRENT, AUTO_COMPLETE_AT);
        return order;
    }

    public static Order manualDeliveredOrder() {
        return manualDeliveredOrder(RESERVATION_ID);
    }

    public static Order manualDeliveredOrder(UUID reservationId) {
        return deliveredOrder(SELLER_ID,
                inFulfillmentOrder(SELLER_ID, confirmedOrder(processingOrder(pendingOrder(ListingType.INGAMEMANUALTRADE, reservationId)))));
    }


    public static PendingOrderDetails createOrderDetails() {
        return createOrderDetails(RESERVATION_ID);
    }

    public static PendingOrderDetails createOrderDetails(UUID reservationId) {
        return new PendingOrderDetails(BUYER_ID, reservationId,
                CURRENT, EXPIRATION);
    }

    public static ListingReservation listingReservation() {
        return listingReservation(SELLER_ID);
    }

    public static ListingReservation listingReservation(UUID sellerId) {
        return new ListingReservation(RESERVATION_ID,
                LISTING_ID, TITLE,
                sellerId, "test-seller",
                200L, "World of Warcraft",
                50L, "Gold", CategoryType.CURRENCY,
                10L, "PC",
                8L, "EU",
                ListingType.AUTODELIVERY,
                Currency.EUR,
                new BigDecimal("10.00"));
    }


    public static ListingOrderItemSnapshot createListingSnapshot(ListingType listingType) {
        return new ListingOrderItemSnapshot(LISTING_ID, TITLE,
                SELLER_ID, "test-seller",
                200L,
                "World of Warcraft",
                50L,
                "Gold",
                CategoryType.CURRENCY,
                10L,
                "PC",
                8L,
                "EU",
                listingType,
                Currency.EUR,
                new BigDecimal("10.00")
        );
    }

    public static @NonNull Map<CategoryType, FeeRate> getCategoryTypeFeeRateMap() {
        Map<CategoryType, FeeRate> commission = new HashMap<>();
        commission.put(CategoryType.ACCOUNT, new FeeRate(BigDecimal.valueOf(0.02), BigDecimal.valueOf(2)));
        commission.put(CategoryType.CURRENCY, new FeeRate(BigDecimal.valueOf(0.04), BigDecimal.valueOf(4)));
        commission.put(CategoryType.SERVICE, new FeeRate(BigDecimal.valueOf(0.06), BigDecimal.valueOf(6)));
        commission.put(CategoryType.COURSES, new FeeRate(BigDecimal.valueOf(0.08), BigDecimal.valueOf(8)));
        commission.put(CategoryType.GAMES, new FeeRate(BigDecimal.valueOf(0.10), BigDecimal.valueOf(10)));
        commission.put(CategoryType.GIFTCARDS, new FeeRate(BigDecimal.valueOf(0.12), BigDecimal.valueOf(12)));
        commission.put(CategoryType.ITEMS, new FeeRate(BigDecimal.valueOf(0.14), BigDecimal.valueOf(14)));
        commission.put(CategoryType.SOFTWARE, new FeeRate(BigDecimal.valueOf(0.16), BigDecimal.valueOf(16)));
        commission.put(CategoryType.TOPUPS, new FeeRate(BigDecimal.valueOf(0.18), BigDecimal.valueOf(18)));
        commission.put(CategoryType.SUBSCRIPTIONS, new FeeRate(BigDecimal.valueOf(0.20), BigDecimal.valueOf(20)));
        return commission;
    }
}
