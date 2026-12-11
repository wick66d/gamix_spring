package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.exception.InvalidOrderTransitionException;
import com.wick66d.gamix_spring.exception.OrderNotFoundException;
import com.wick66d.gamix_spring.exception.UnauthorizedException;
import com.wick66d.gamix_spring.store.DeliveredCodes;
import com.wick66d.gamix_spring.store.ListingInventory;
import com.wick66d.gamix_spring.store.ListingReservation;
import com.wick66d.gamix_spring.store.ListingType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class OrderService {
    private final OrderRepository orderRepository;
    private final ListingInventory listingInventory;
    private final DeliveredCodes deliveredCodes;
    private final OrderMapper orderMapper;
    private final Clock clock;
    private final Duration paymentWindow;
    private final Duration autoDeliveryWindow;
    private final ApplicationEventPublisher eventPublisher;

    private final Duration inGameManualWindow;
    private final FeePolicy feePolicy;

    public OrderService(OrderRepository orderRepository, ListingInventory listingInventory, DeliveredCodes deliveredCodes,
                        OrderMapper orderMapper, Clock clock,
                        @Value("${gamix.orders.payment-window:PT15M}") Duration paymentWindow, @Value("${gamix.orders.auto-complete-window.auto-delivery:24h}") Duration autoDeliveryWindow, ApplicationEventPublisher eventPublisher,
                        @Value("${gamix.orders.auto-complete-window.manual-trade:72h}") Duration inGameManualWindow, FeePolicy feePolicy) {
        this.orderRepository = orderRepository;
        this.listingInventory = listingInventory;
        this.deliveredCodes = deliveredCodes;
        this.orderMapper = orderMapper;
        this.clock = clock;
        this.paymentWindow = paymentWindow;
        this.autoDeliveryWindow = autoDeliveryWindow;
        this.eventPublisher = eventPublisher;
        this.inGameManualWindow = inGameManualWindow;
        this.feePolicy = feePolicy;
    }

    //    reserve stock for a listing and create a pending order with an expiration of 15mins.
    @Transactional
    public OrderResponse buyNow(UUID buyerId, Long listingId, Long quantity) {
        Instant now = clock.instant();

        ListingReservation reservation = listingInventory.reserve(listingId, quantity, now);
        ListingOrderItemSnapshot listingOrderItemSnapshot = mapToSnapshot(reservation);

        Instant expiresAt = now.plus(paymentWindow);

        PendingOrderDetails orderDetails = new PendingOrderDetails(buyerId, reservation.reservationId(),
                now, expiresAt);

        Order order = Order.createPendingOrder(orderDetails, listingOrderItemSnapshot, feePolicy, quantity);

        Order savedOrder = orderRepository.save(order);

        return orderMapper.toResponse(savedOrder);
    }


    //    begin payment of a reserved order
    @Transactional
    public PayableOrder beginPayment(UUID orderId, UUID buyerId, PaymentMethod paymentMethod) {
        Order order = orderRepository.findByIdAndBuyerId(orderId, buyerId)
                .orElseThrow(() -> new OrderNotFoundException("The specified order has not been found"));

        if (!listingInventory.isPayable(order.getOrderItem().getListingId())) {
            throw new InvalidOrderTransitionException("This listing is no longer available. You have not been charged.");
        }

        Instant now = clock.instant();

        if (paymentMethod == null) {
            throw new InvalidOrderTransitionException("Must choose a payment method");
        }

        order.beginPayment(buyerId, paymentMethod, feePolicy, now);

        return new PayableOrder(
                order.getId(),
                order.getBuyerId(),
                order.getTotalAmount(),
                order.getCurrency()
        );
    }

    public OrderBuyerResponse getBuyerOrder(UUID orderId, UUID buyerId) {
        Order order = orderRepository.findByIdAndBuyerId(orderId, buyerId)
                .orElseThrow(() -> new OrderNotFoundException("The specified order has not been found"));

        return orderMapper.toBuyerResponse(order);
    }

    public OrderSellerResponse getSellerOrder(UUID orderId, UUID sellerId) {
        Order order = orderRepository.findByOrderItem_SellerIdAndId(sellerId, orderId)
                .orElseThrow(() -> new OrderNotFoundException("The specified order has not been found"));

        return orderMapper.toSellerResponse(order);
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
            Instant autoCompleteAt = deliveredAt.plus(autoCompleteWindow(order.getOrderItem().getListingTypeSnapshot()));
            order.deliver(sellerId, deliveredAt, autoCompleteAt);
        } else throw new UnauthorizedException("Only seller can deliver order");
    }

    //  used to complete a delivered order
    @Transactional
    public void completeOrder(UUID orderId, UUID buyerId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order hasn't been found"));
        order.completeByBuyer(buyerId, clock.instant());

        eventPublisher.publishEvent(new OrderCompletedEvent(orderId, order.getOrderItem().getSellerId(), order.getCurrency(),
                order.getTotalAmount(), order.getSellerNet(), order.getCommission(), order.getBuyerFee()));
    }

    @Transactional
    public void autoComplete(UUID orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order hasn't been found"));
        Instant now = clock.instant();

        if (!order.canAutoCompleteAt(now)) {
            return;
        }

        order.autoComplete(now);

        eventPublisher.publishEvent(new OrderCompletedEvent(orderId, order.getOrderItem().getSellerId(), order.getCurrency(),
                order.getTotalAmount(), order.getSellerNet(), order.getCommission(), order.getBuyerFee()));
    }

    public Page<OrderBuyerResponse> getMyPurchases(UUID buyerId, Pageable pageable) {
        return orderRepository.findByBuyerIdOrderByCreatedAtDesc(buyerId, pageable)
                .map(orderMapper::toBuyerResponse);
    }

    public Page<OrderSellerResponse> getMySales(UUID sellerId, Pageable pageable) {
        return orderRepository.findByOrderItem_SellerIdAndOrderStatusOrderByCreatedAtDesc(sellerId, OrderStatus.COMPLETED, pageable)
                .map(orderMapper::toSellerResponse);
    }

    public Page<OrderSellerResponse> getAwaitingSellerFulfillmentSales(UUID sellerId, Pageable pageable) {
        return orderRepository.findByOrderItem_SellerIdAndOrderStatusOrderByCreatedAtDesc(sellerId, OrderStatus.CONFIRMED, pageable)
                .map(orderMapper::toSellerResponse);
    }

//    EVENT HANDLER METHODS

    //    marks an order payment as accepted - event handler method
    @Transactional
    public void markPaymentCaptured(UUID orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order hasn't been found"));

        Instant now = clock.instant();

        order.markPaid(now);
        listingInventory.consume(order.getOrderItem().getListingId(), order.getReservationId(), now);

        if (order.getOrderItem().getListingTypeSnapshot() == ListingType.AUTODELIVERY) {
            Instant autoCompleteAt = now.plus(autoCompleteWindow(order.getOrderItem().getListingTypeSnapshot()));
            order.deliverAutomatically(now, autoCompleteAt);
        }

        eventPublisher.publishEvent(new OrderPaidEvent(orderId, order.getOrderItem().getSellerId(), order.getPaymentMethod(), order.getCurrency(),
                order.getTotalAmount(), order.getSellerNet(), order.getCommission(), order.getBuyerFee()));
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
    public DeliveryCodeResponse revealDelivery(UUID orderId, UUID buyerId) {
        Order order = orderRepository.findByIdAndBuyerId(orderId, buyerId)
                .orElseThrow(() -> new OrderNotFoundException("Order hasn't been found"));

        if ((order.getOrderStatus() == OrderStatus.DELIVERED || order.getOrderStatus() == OrderStatus.COMPLETED)
                && order.getOrderItem().getListingTypeSnapshot() == ListingType.AUTODELIVERY) {

            List<String> revealedCodes = deliveredCodes.codesFor(order.getReservationId());
            if (revealedCodes.isEmpty()) {
                throw new IllegalStateException("Delivered auto-delivery has no codes");
            }

            Instant now = clock.instant();

            order.recordFirstReveal(now);

            DeliveryCodeResponse response = new DeliveryCodeResponse(order.getId(), revealedCodes, order.getFirstRevealedAt());

            return response;

        } else throw new InvalidOrderTransitionException("Only delivered, completed orders can be viewed");

    }

    @Transactional
    public void cancelOrder(UUID orderId, UUID buyerId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("The specified order hasn't been found"));

        Instant now = clock.instant();

        order.cancelByBuyer(buyerId, now);
        listingInventory.release(order.getOrderItem().getListingId(), order.getReservationId(), now);
    }

    @Transactional
    public void cancelOrderBySystem(UUID orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("The specified order hasn't been found"));

        Instant now = clock.instant();

        order.cancelBySystem("This listing is no longer available. You have not been charged.", now);
        listingInventory.release(order.getOrderItem().getListingId(), order.getReservationId(), now);
    }

    //seller refund/dispute commands
    @Transactional
    public void startDispute(UUID orderId, UUID buyerId) {
        Instant now = clock.instant();

        Order order = orderRepository.findByIdAndBuyerId(orderId, buyerId)
                .orElseThrow(() -> new OrderNotFoundException("The specified order hasn't been found"));

        order.openDispute(buyerId, orderId, now);
    }

    @Transactional
    public void startRefundProcess(UUID orderId, UUID buyerId) {
        Instant now = clock.instant();

        Order order = orderRepository.findByIdAndBuyerId(orderId, buyerId)
                .orElseThrow(() -> new OrderNotFoundException("The specified order hasn't been found"));

        order.startRefund(now);
    }

    //admin refund/dispute commands
    @Transactional
    public void markAsRefunded(UUID orderId, UUID buyerId) {
        Instant now = clock.instant();

        Order order = orderRepository.findByIdAndBuyerId(orderId, buyerId)
                .orElseThrow(() -> new OrderNotFoundException("The specified order hasn't been found"));

        order.markRefund(now);

        eventPublisher.publishEvent(new OrderRefundedEvent(order.getId(), buyerId, order.getOrderItem().getSellerId(), order.getPaymentMethod(),
                order.wasCompleted(now), order.getCurrency(), order.getTotalAmount(), order.getSellerNet(), order.getCommission(), order.getBuyerFee()));
    }


    @Transactional
    public void resolveDisputeForSeller(UUID orderId, UUID buyerId) {
        Instant now = clock.instant();

        Order order = orderRepository.findByIdAndBuyerId(orderId, buyerId)
                .orElseThrow(() -> new OrderNotFoundException("The specified order hasn't been found"));

        order.resolveDisputeForSeller(now);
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

        listingInventory.release(order.getOrderItem().getListingId(), order.getReservationId(), now);

        order.markExpired(now);
    }

    //  Method to find orders and expire them.
    public List<UUID> findAutoCompleteOrders() {
        Instant now = clock.instant();
        return this.orderRepository.findTop100ByOrderStatusAndAutoCompleteAtLessThanEqualOrderByAutoCompleteAtAsc(OrderStatus.DELIVERED, now)
                .stream()
                .map(Order::getId)
                .toList();
    }

    public List<UUID> findExpiredOrders() {
        Instant now = clock.instant();
        return this.orderRepository.findTop100ByOrderStatusAndExpiresAtLessThanEqualOrderByExpiresAtAsc(OrderStatus.PENDING_PAYMENT, now)
                .stream()
                .map(Order::getId)
                .toList();
    }

    private ListingOrderItemSnapshot mapToSnapshot(ListingReservation reservation) {
        return new ListingOrderItemSnapshot(reservation.listingId(), reservation.title(),
                reservation.sellerId(), reservation.sellerName(), reservation.productId(),
                reservation.productName(), reservation.categoryId(), reservation.categoryName(), reservation.categoryType(),
                reservation.platformId(), reservation.platformName(), reservation.regionId(),
                reservation.regionName(), reservation.listingType(), reservation.currency(), reservation.unitPrice());
    }

    private Duration autoCompleteWindow(ListingType listingType) {
        return switch (listingType) {
            case AUTODELIVERY -> autoDeliveryWindow;
            case INGAMEMANUALTRADE -> inGameManualWindow;
        };
    }


}
