package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.global_enums.FulfillmentState;
import com.wick66d.gamix_spring.global_enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrderRepository extends JpaRepository<Order, UUID> {
//    Checking for mypurchases for buyer
    Optional<Order> findByIdAndBuyerId(UUID orderId, UUID buyerId);

    Optional<Order> findByOrderItem_SellerIdAndId(UUID sellerId, UUID id);
    Page<Order> findByBuyerIdOrderByCreatedAtDesc(UUID buyerId, Pageable pageable);
//   Checking for mysales for seller
    Page<Order> findByOrderItem_SellerIdAndFulfillmentStatusAndOrderStatusOrderByCreatedAtDesc(UUID sellerId,
                                                                                 FulfillmentState fulfillmentStatus,
                                                                                 OrderStatus orderStatus,
                                                                                 Pageable pageable);
//    Checking for expired orders to expire them
    List<Order> findTop100ByOrderStatusAndExpiresAtLessThanEqualOrderByExpiresAtAsc(OrderStatus status, Instant now);
}
