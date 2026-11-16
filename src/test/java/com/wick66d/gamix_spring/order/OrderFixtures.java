package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.store.ListingReservation;
import com.wick66d.gamix_spring.store.ListingType;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

public final class OrderFixtures {
    public static final Instant CURRENT = Instant.parse("2026-07-17T21:41:00Z");
    public static final Instant LATER = Instant.parse("2026-07-17T21:42:00Z");
    public static final Instant EXPIRATION = Instant.parse("2026-07-17T21:43:00Z");
    public static final Instant AUTO_COMPLETE_AT = CURRENT.plus(Duration.ofHours(24));


    public static final UUID BUYER_ID = UUID.fromString("20000000-0000-0000-0000-000000000002");
    public static final UUID SELLER_ID = UUID.fromString("10000000-0000-0000-0000-000000000001");
    public static final String TITLE = "10000 WoW gold";
    public static final Long LISTING_ID = 1448L;
    public static final UUID RESERVATION_ID = UUID.fromString("30000000-0000-0000-0000-000000000003");
    public static final BigDecimal PLATFORM_FEE = BigDecimal.valueOf(2L);
    public static final Long quantity = 2L;

    public static Order pendingOrder() {
        return pendingOrder(ListingType.INGAMEMANUALTRADE);
    }

    public static Order pendingOrder(ListingType listingType) {
        return Order.createPendingOrder(createOrderDetails(), createListingSnapshot(listingType), quantity);
    }

    public static Order processingOrder(Order order) {
        order.beginPayment(BUYER_ID, CURRENT);
        return order;
    }

    public static Order confirmedOrder(Order order) {
        order.markPaid(CURRENT);
        return order;
    }

    public static Order inFulfillmentOrder(UUID sellerId, Order order) {
        order.startFulfillment(sellerId, CURRENT);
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
        return deliveredOrder(SELLER_ID,
                inFulfillmentOrder(SELLER_ID, confirmedOrder(processingOrder(pendingOrder(ListingType.INGAMEMANUALTRADE)))));
    }


    public static PendingOrderDetails createOrderDetails() {
        return new PendingOrderDetails(BUYER_ID, RESERVATION_ID, PLATFORM_FEE,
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
                50L, "Gold",
                10L, "PC",
                8L, "EU",
                ListingType.AUTODELIVERY,
                new BigDecimal("10.00"));
    }


    public static ListingOrderItemSnapshot createListingSnapshot(ListingType listingType) {
        return new ListingOrderItemSnapshot(LISTING_ID, TITLE,
                SELLER_ID, "test-seller",
                200L,
                "World of Warcraft",
                50L,
                "Gold",
                10L,
                "PC",
                8L,
                "EU",
                listingType,
                new BigDecimal("10.00")
        );
    }
}
