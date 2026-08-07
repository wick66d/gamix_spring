package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.events.PaymentCapturedEvent;
import com.wick66d.gamix_spring.exception.*;
import com.wick66d.gamix_spring.global_enums.*;
import com.wick66d.gamix_spring.store.listing.ListingRepository;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class OrderService {
    private final BigDecimal platformFee = BigDecimal.valueOf(2); //Change later!
    private final OrderRepository orderRepository;
    private final ListingRepository listingRepository;
    private final OrderMapper orderMapper;
    public OrderService(OrderRepository orderRepository, ListingRepository listingRepository, OrderMapper orderMapper) {
        this.orderRepository = orderRepository;
        this.listingRepository = listingRepository;
        this.orderMapper = orderMapper;
    }

    @Transactional
    public OrderResponse buyNow(UUID buyerId, Long listingId, Long quantity) {

        Listing listing = getAndValidateListing(listingId, buyerId);

        listing.reserveStock(quantity);

        Instant now = Instant.now();
        Instant expiresAt = now.plus(Duration.ofMinutes(15));

        Order order = createPendingOrder(listing, quantity, now, expiresAt ,buyerId);

        Order savedOrder = orderRepository.save(order);

        return orderMapper.toResponse(savedOrder);
    }

    @Transactional
    public PayableOrder beginPayment(UUID orderId, UUID buyerId, Instant now){
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("The specified order has not been found"));

        order.beginPayment(buyerId, now);

        return new PayableOrder(
                order.getId(),
                order.getBuyerId(),
                order.getTotalAmount(),
                order.getCurrency()
        );
    }

    @Transactional
    public void markPaymentCaptured(UUID orderId, Instant capturedAt){
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order hasn't been found"));

        order.markPaymentCaptured(capturedAt);
    }

    @Transactional
    public void markPaymentFailed(UUID orderId){
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order hasn't been found"));

        order.markPaymentFailed();
    }

    @Transactional
    public void expire(Instant now, UUID id){
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException("The specified order hasn't been found"));

        if(!order.canExpireAt(now)){
            return;
        }

        OrderItem item = order.getOrderItem();

        Listing listing = listingRepository.findById(item.getListingId())
                .orElseThrow(() -> new ListingNotFoundException("The specified listing hasn't been found"));

        listing.releaseStock(item.getQuantity());
        order.markExpired(now);
    }

    private Listing getAndValidateListing(Long listingId, UUID buyerId){
        Listing listing = this.listingRepository.findById(listingId)
                .orElseThrow(() -> new ListingNotFoundException("Listing is not found"));

        if(listing.getStatus() != ListingStatus.ACTIVE) {
            throw new ListingUnavailableException("Listing is not active for purchase");
        }

        if(buyerId.equals(listing.getSeller().getId())) {
            throw new SelfPurchaseNotAllowedException("Owner of listing cannot purchase the item");
        }

        return listing;
    }

    public List<UUID> findExpiredOrders(Instant now){
        return this.orderRepository.findTop100ByOrderStatusAndExpiresAtLessThanEqualOrderByExpiresAtAsc(OrderStatus.PENDING_PAYMENT, now)
                .stream()
                .map(Order::getId)
                .toList();
    }

    private Order createPendingOrder(Listing listing, Long quantity, Instant now, Instant expiresAt, UUID buyerId){
        Order order = new Order();
        OrderItem item = new OrderItem(listing.getId(), listing.getTitle(),
                listing.getSeller().getId(), listing.getSeller().getUsername(),
                listing.getProduct().getId(), listing.getProduct().getName(),
                listing.getPlatform().getId(), listing.getPlatform().getName(),
                listing.getRegion().getId(), listing.getRegion().getName(),
                listing.getCategory().getId(), listing.getCategory().getName(),
                quantity, listing.getPrice(),
                listing.getPrice().multiply(BigDecimal.valueOf(quantity)),
                FulfillmentState.NOT_STARTED
        );
        order.setBuyerId(buyerId);
        order.setOrderStatus(OrderStatus.PENDING_PAYMENT);
        order.setPaymentStatus(PaymentStatus.NOT_STARTED);
        order.setFulfillmentStatus(FulfillmentState.NOT_STARTED);
        order.setCurrency(Currency.EUR); //make dynamic
        order.setSubtotalAmount(item.getLineTotal());
        order.setPlatformFeeAmount(platformFee);
        order.setTotalAmount(item.getLineTotal().add(platformFee));
        order.setCreatedAt(now);
        order.setExpiresAt(expiresAt);
        order.assignItem(item);

        return order;
    }
}
