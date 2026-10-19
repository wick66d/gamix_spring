package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.store.listing.ListingFixtures;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class OrderFixtures {
    public static final Instant CURRENT = Instant.parse("2026-07-17T21:41:00Z");
    public static final Instant LATER = Instant.parse("2026-07-17T21:42:00Z");
    public static final Instant EXPIRATION = Instant.parse("2026-07-17T21:43:00Z");


    public static final UUID BUYER_ID = UUID.fromString("20000000-0000-0000-0000-000000000002");
    public static final Long LISTING_ID = 1448L;
    public static final UUID RESERVATION_ID = UUID.fromString("30000000-0000-0000-0000-000000000003");
    public static final BigDecimal PLATFORM_FEE = BigDecimal.valueOf(2L);
    public static final Long quantity = 2L;

    public static Order pendingOrder() {

        PendingOrderDetails pendingOrderDetails = createOrderDetails();
        ListingOrderItemSnapshot snapshot = createListingSnapshot();

        return Order.createPendingOrder(pendingOrderDetails, snapshot, quantity);
    }

    public static Order processingOrder(Order order) {
        order.beginPayment(BUYER_ID, CURRENT);
        return order;
    }

    public static Order confirmedOrder(Order order) {
        order.markPaid(CURRENT);
        return order;
    }

    public static Order inFulfillmentOrder(Order order) {
        order.startFulfillment();
        return order;
    }

    public static Order deliveredOrder(Order order) {
        order.deliver(CURRENT);
        return order;
    }

    public static Order completedOrder(Order order) {
        order.complete(CURRENT);
        return order;
    }

    public static PendingOrderDetails createOrderDetails() {
        return new PendingOrderDetails(BUYER_ID, RESERVATION_ID, PLATFORM_FEE,
                CURRENT, EXPIRATION);
    }

    public static ListingOrderItemSnapshot createListingSnapshot() {
        return new ListingOrderItemSnapshot(LISTING_ID, ListingFixtures.TITLE,
                ListingFixtures.SELLER_ID, "test-seller",
                200L,
                "World of Warcraft",
                50L,
                "Gold",
                10L,
                "PC",
                8L,
                "EU",
                new BigDecimal("10.00")
        );
    }
}
