package com.wick66d.gamix_spring.order;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrderRepository extends JpaRepository<Order, UUID> {
    List<Order> findByOrderStatusAndOrderItem_ListingId(OrderStatus orderStatus, Long listingId);

    //    Checking for mypurchases for buyer
    Optional<Order> findByIdAndBuyerId(UUID orderId, UUID buyerId);

    Optional<Order> findByOrderItem_SellerIdAndId(UUID sellerId, UUID id);

    @EntityGraph(attributePaths = "orderItem")
    Page<Order> findByBuyerIdOrderByCreatedAtDesc(UUID buyerId, Pageable pageable);

    //   Checking for mysales for seller
    @EntityGraph(attributePaths = "orderItem")
    Page<Order> findByOrderItem_SellerIdAndOrderStatusOrderByCreatedAtDesc(UUID sellerId,
                                                                           OrderStatus orderStatus,
                                                                           Pageable pageable);

    //    Checking for expired orders to expire them
    List<Order> findTop100ByOrderStatusAndExpiresAtLessThanEqualOrderByExpiresAtAsc(OrderStatus status, Instant now);

    //    Checking for ListingType = AUTODELIVERY, with OrderStatus = DELIVERED
    List<Order> findTop100ByOrderStatusAndAutoCompleteAtLessThanEqualOrderByAutoCompleteAtAsc(OrderStatus orderStatus, Instant now);

    // Checking for orders that are not infulfillment but confirmed with expired windows
    List<Order> findTop100ByOrderStatusAndAcceptByLessThanEqualOrderByAcceptByAsc(OrderStatus orderStatus, Instant now);

    // Checking for orders that are infulfillment with expired windows
    List<Order> findTop100ByOrderStatusAndDeliverByLessThanEqualOrderByDeliverByAsc(OrderStatus orderStatus, Instant now);
}
