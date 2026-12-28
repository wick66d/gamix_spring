package com.wick66d.gamix_spring.order;

import com.wick66d.gamix_spring.support.MutableClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static com.wick66d.gamix_spring.order.OrderFixtures.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

@Testcontainers
@ActiveProfiles("test")
@SpringBootTest
@Transactional
public class OrderIntegrationTest {

    @Autowired
    private MutableClock testClock;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderService orderService;

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");
    private static final Instant NOW = Instant.parse("2026-09-30T08:40:00Z");

    @TestConfiguration(proxyBeanMethods = false)
    static class TestClockConfiguration {
        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock(NOW, ZoneOffset.UTC);
        }
    }

    @BeforeEach
    void setUp() {
        testClock.setInstant(NOW);
    }

    @Test
    void expiredAcceptByOrdersQueryFiltering() {
        // acceptBy is OrderFixtures.ACCEPT_BY for every confirmed order here
        Order late = orderRepository.save(confirmedOrder(processingOrder(pendingOrder(UUID.randomUUID()))));
        Order alreadyStarted = orderRepository.save(inFulfillmentOrder(SELLER_ID, confirmedOrder(processingOrder(pendingOrder(UUID.randomUUID())))));
        Order alreadyDisputed = orderRepository.save(disputedOrder(BUYER_ID, inFulfillmentOrder(SELLER_ID, confirmedOrder(processingOrder(pendingOrder(UUID.randomUUID()))))));
        Order unpaid = orderRepository.save(pendingOrder(UUID.randomUUID()));
        orderRepository.flush();

        testClock.setInstant(ACCEPT_BY.minusSeconds(1));
        assertEquals(List.of(), orderService.findExpiredAcceptByOrders());

        testClock.setInstant(ACCEPT_BY);
        List<UUID> found = orderService.findExpiredAcceptByOrders();

        assertEquals(List.of(late.getId()), found);
        assertFalse(found.contains(alreadyStarted.getId()));
        assertFalse(found.contains(alreadyDisputed.getId()));
        assertFalse(found.contains(unpaid.getId()));
    }
}
