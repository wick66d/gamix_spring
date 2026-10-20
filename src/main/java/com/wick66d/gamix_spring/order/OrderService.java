package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.events.ListingInventoryChangedEvent;
import com.wick66d.gamix_spring.exception.*;
import com.wick66d.gamix_spring.global_enums.ListingStatus;
import com.wick66d.gamix_spring.global_enums.OrderStatus;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
import com.wick66d.gamix_spring.store.listing.repositories.ListingRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class OrderService {
    private final BigDecimal platformFee = BigDecimal.valueOf(2); //Change later!
    private final OrderRepository orderRepository;
    private final ListingRepository listingRepository;
    private final ApplicationEventPublisher events;
    private final OrderMapper orderMapper;
    private final Clock clock;
    private final Duration paymentWindow;


    public OrderService(OrderRepository orderRepository, ListingRepository listingRepository,
                        ApplicationEventPublisher events, OrderMapper orderMapper, Clock clock,
                        @Value("${gamix.orders.payment-window:PT15M}") Duration paymentWindow) {
        this.orderRepository = orderRepository;
        this.listingRepository = listingRepository;
        this.events = events;
        this.orderMapper = orderMapper;
        this.clock = clock;
        this.paymentWindow = paymentWindow;
    }

    //    reserve stock for a listing and create a pending order with an expiration of 15mins.
    @Transactional
    public OrderResponse buyNow(UUID buyerId, Long listingId, Long quantity) {
        Instant now = clock.instant();

        Listing listing = getAndValidateListing(listingId, buyerId);
        ListingOrderItemSnapshot listingOrderItemSnapshot = snapshotOf(listing);

        UUID reservationId = UUID.randomUUID();

        listing.reserveStock(reservationId, quantity, now);

        events.publishEvent(new ListingInventoryChangedEvent(listing.getId(), listing.getQuantityInStock(), listing.getInventoryStatus()));

        Instant expiresAt = now.plus(paymentWindow);

        PendingOrderDetails orderDetails = new PendingOrderDetails(buyerId, reservationId,
                platformFee, now, expiresAt);

        Order order = Order.createPendingOrder(orderDetails, listingOrderItemSnapshot, quantity);

        Order savedOrder = orderRepository.save(order);

        return orderMapper.toResponse(savedOrder);
    }

    //    begin payment of a reserved order
    @Transactional
    public PayableOrder beginPayment(UUID orderId, UUID buyerId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("The specified order has not been found"));

        Instant now = clock.instant();

        order.beginPayment(buyerId, now);

        return new PayableOrder(
                order.getId(),
                order.getBuyerId(),
                order.getTotalAmount(),
                order.getCurrency()
        );
    }

    public OrderResponse getBuyerOrder(UUID orderId, UUID buyerId) {
        Order order = orderRepository.findByIdAndBuyerId(orderId, buyerId)
                .orElseThrow(() -> new OrderNotFoundException("The specified order has not been found"));

        return orderMapper.toResponse(order);
    }

    public OrderResponse getSellerOrder(UUID orderId, UUID sellerId) {
        Order order = orderRepository.findByOrderItem_SellerIdAndId(sellerId, orderId)
                .orElseThrow(() -> new OrderNotFoundException("The specified order has not been found"));

        return orderMapper.toResponse(order);
    }

    //  when payment is done - order is confirmed, seller part - to start fulfillment of the order that was paid for.
    @Transactional
    public void startFulfillment(UUID orderId, UUID sellerId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order hasn't been found"));
        if (sellerId.equals(order.getOrderItem().getSellerId())) {
            Instant now = clock.instant();
            order.startFulfillment(sellerId, now);
        } else throw new UnauthorizedException("Only the seller can fulfill his listing");
    }

    //  used to mark an order as delivered
    @Transactional
    public void deliverOrder(UUID orderId, UUID sellerId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order hasn't been found"));
        if (sellerId.equals(order.getOrderItem().getSellerId())) {
            Instant deliveredAt = clock.instant();
            order.deliver(sellerId, deliveredAt);
        } else throw new UnauthorizedException("Only seller can deliver order");
    }

    //  used to complete a delivered order
    @Transactional
    public void confirmDelivery(UUID orderId, UUID buyerId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order hasn't been found"));
        if (buyerId.equals(order.getBuyerId())) {
            Instant completedAt = clock.instant();
            order.complete(completedAt);
        } else throw new UnauthorizedException("Only the buyer can confirm the delivered order.");
    }

    public Page<OrderResponse> getMyPurchases(UUID buyerId, Pageable pageable) {
        return orderRepository.findByBuyerIdOrderByCreatedAtDesc(buyerId, pageable)
                .map(orderMapper::toResponse);
    }

    public Page<OrderResponse> getMySales(UUID sellerId, Pageable pageable) {
        return orderRepository.findByOrderItem_SellerIdAndOrderStatusOrderByCreatedAtDesc(sellerId, OrderStatus.COMPLETED, pageable)
                .map(orderMapper::toResponse);
    }

    public Page<OrderResponse> getAwaitingSellerFulfillmentSales(UUID sellerId, Pageable pageable) {
        return orderRepository.findByOrderItem_SellerIdAndOrderStatusOrderByCreatedAtDesc(sellerId, OrderStatus.CONFIRMED, pageable)
                .map(orderMapper::toResponse);
    }

//    EVENT HANDLER METHODS

    //    marks an order payment as accepted - event handler method
    @Transactional
    public void markPaymentCaptured(UUID orderId, Instant capturedAt) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order hasn't been found"));

        Listing listing = listingRepository.findByIdForUpdate(order.getOrderItem().getListingId())
                .orElseThrow(() -> new ListingNotFoundException("The listing hasn't been found"));

        order.markPaid(capturedAt);
        listing.consumeReservation(order.getReservationId(), capturedAt);
    }

    //    marks an order payment as failed - event handler method
    @Transactional
    public void markPaymentFailed(UUID orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order hasn't been found"));
        Instant now = clock.instant();

        order.markPaymentFailed(now);
    }

    @Transactional
    public void cancelOrder(UUID orderId, UUID buyerId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("The specified order hasn't been found"));

        OrderItem item = order.getOrderItem();
        Instant now = clock.instant();

        lockAndPublishReleasedStockEvent(order, item, now);

        order.cancelByBuyer(buyerId, now);
    }

    //    OrderExpirationJob.java METHODS
//    Used to expire expired orders
    @Transactional
    public void expire(UUID orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("The specified order hasn't been found"));

        Instant now = clock.instant();

        if (!order.canExpireAt(now)) {
            return;
        }

        OrderItem item = order.getOrderItem();

        lockAndPublishReleasedStockEvent(order, item, now);

        order.markExpired(now);
    }

    //  Method to find expired orders and expire them.
    public List<UUID> findExpiredOrders() {
        Instant now = clock.instant();
        return this.orderRepository.findTop100ByOrderStatusAndExpiresAtLessThanEqualOrderByExpiresAtAsc(OrderStatus.PENDING_PAYMENT, now)
                .stream()
                .map(Order::getId)
                .toList();
    }

    public ListingOrderItemSnapshot snapshotOf(Listing listing) {
        return new ListingOrderItemSnapshot(
                listing.getId(), listing.getTitle(),
                listing.getSeller().getId(), listing.getSeller().getUsername(),
                listing.getProduct().getId(), listing.getProduct().getName(),
                listing.getCategory().getId(), listing.getCategory().getName(),
                listing.getPlatform().getId(), listing.getPlatform().getName(),
                listing.getRegion().getId(), listing.getRegion().getName(), listing.getPrice());
    }

//  HELPER METHODS

    //    For buyNow() methods :
//    validates listing if available to buynow()
    private Listing getAndValidateListing(Long listingId, UUID buyerId) {
        Listing listing = this.listingRepository.findByIdForUpdate(listingId)
                .orElseThrow(() -> new ListingNotFoundException("Listing is not found"));

        if (listing.getStatus() != ListingStatus.ACTIVE) {
            throw new ListingUnavailableException("Listing is not active for purchase");
        }

        if (buyerId.equals(listing.getSeller().getId())) {
            throw new SelfPurchaseNotAllowedException("Owner of listing cannot purchase the item");
        }

        return listing;
    }

    private void lockAndPublishReleasedStockEvent(Order order, OrderItem item, Instant now) {
        Listing listing = listingRepository.findByIdForUpdate(item.getListingId())
                .orElseThrow(() -> new ListingNotFoundException("The specified listing hasn't been found"));

        listing.releaseStock(order.getReservationId(), now);

        events.publishEvent(new ListingInventoryChangedEvent(listing.getId(), listing.getQuantityInStock(), listing.getInventoryStatus()));
    }

}
