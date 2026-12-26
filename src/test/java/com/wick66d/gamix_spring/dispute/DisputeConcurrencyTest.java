package com.wick66d.gamix_spring.dispute;

import com.wick66d.gamix_spring.exception.InvalidOrderTransitionException;
import com.wick66d.gamix_spring.order.Order;
import com.wick66d.gamix_spring.order.OrderFixtures;
import com.wick66d.gamix_spring.order.OrderRepository;
import com.wick66d.gamix_spring.order.OrderService;
import com.wick66d.gamix_spring.order.OrderStatus;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static com.wick66d.gamix_spring.order.OrderFixtures.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

@Testcontainers
@ActiveProfiles("test")
@SpringBootTest
class DisputeConcurrencyTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private DisputeService disputeService;
    @Autowired
    private DisputeRepository disputeRepository;
    @Autowired
    private OrderService orderService;
    @Autowired
    private OrderRepository orderRepository;

    @RepeatedTest(10)
    void doubleClickOnDisputeOpensOnlyOne() throws Exception {
        UUID orderId = orderRepository.saveAndFlush(OrderFixtures.manualDeliveredOrder()).getId();
        AtomicInteger rejected = new AtomicInteger();

        race(rejected,
                () -> disputeService.openDispute(orderId, BUYER_ID, DisputeReason.NOT_RECEIVED, "First click"),
                () -> disputeService.openDispute(orderId, BUYER_ID, DisputeReason.NOT_RECEIVED, "Second click"));

        assertEquals(1, rejected.get());
        assertEquals(1, disputesOf(orderId));
        assertEquals(OrderStatus.DISPUTED, statusOf(orderId));
    }

    @RepeatedTest(10)
    void disputeWhileTheSellerDeliversNeverLeavesHalfADispute() throws Exception {
        Order order = inFulfillmentOrder(SELLER_ID, confirmedOrder(processingOrder(pendingOrder())));
        UUID orderId = orderRepository.saveAndFlush(order).getId();

        race(new AtomicInteger(),
                () -> disputeService.openDispute(orderId, BUYER_ID, DisputeReason.NOT_RECEIVED, "Nothing arrived"),
                () -> orderService.deliverOrder(orderId, SELLER_ID));

        // whoever wins, the order is disputed exactly when a dispute exists
        long expectedDisputes = statusOf(orderId) == OrderStatus.DISPUTED ? 1 : 0;
        assertEquals(expectedDisputes, disputesOf(orderId));
    }

    private void race(AtomicInteger rejected, Runnable... actions) throws Exception {
        CountDownLatch ready = new CountDownLatch(actions.length);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();

        try (ExecutorService pool = Executors.newFixedThreadPool(actions.length)) {
            for (Runnable action : actions) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();
                    try {
                        action.run();
                    } catch (OptimisticLockingFailureException | InvalidOrderTransitionException expected) {
                        rejected.incrementAndGet();
                    }
                    return null;
                }));
            }

            ready.await();
            go.countDown();
            for (Future<?> future : futures) {
                future.get(10, TimeUnit.SECONDS);   // anything else, like a unique violation, fails the test here
            }
        }
    }

    private long disputesOf(UUID orderId) {
        return disputeRepository.findAll().stream().filter(dispute -> dispute.getOrderId().equals(orderId)).count();
    }

    private OrderStatus statusOf(UUID orderId) {
        return orderRepository.findById(orderId).orElseThrow().getOrderStatus();
    }
}
