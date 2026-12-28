package com.wick66d.gamix_spring.payment;

import com.wick66d.gamix_spring.exception.RefundNotAllowedException;
import com.wick66d.gamix_spring.identity.config.SecurityConfig;
import com.wick66d.gamix_spring.identity.services.UserService;
import com.wick66d.gamix_spring.shared.Currency;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AdminRefundController.class)
@Import(SecurityConfig.class)
class AdminRefundControllerTest {
    private static final UUID ADMIN_ID = UUID.randomUUID();
    private static final UUID ORDER_ID = UUID.randomUUID();
    private static final UUID KEY = UUID.randomUUID();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RefundService refundService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private UserService userService;

    @Test
    void adminRefundsACompletedOrder() throws Exception {
        when(refundService.refundCompletedOrder(ORDER_ID, KEY, ADMIN_ID, "Chargeback"))
                .thenReturn(new RefundResponse(UUID.randomUUID(), ORDER_ID, "MOCK", "refund-1", RefundStatus.IN_PROGRESS,
                        new BigDecimal("22.00"), Currency.EUR, null, Instant.parse("2026-12-26T10:00:00Z")));

        mockMvc.perform(post("/admin/refunds/orders/{orderId}", ORDER_ID)
                        .header("Idempotency-Key", KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason": "Chargeback"}""")
                        .with(as("ROLE_ADMIN")).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refundStatus").value("IN_PROGRESS"));
    }

    @Test
    void refundNeedsAReasonAndAnIdempotencyKey() throws Exception {
        mockMvc.perform(post("/admin/refunds/orders/{orderId}", ORDER_ID)
                        .header("Idempotency-Key", KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason": ""}""")
                        .with(as("ROLE_ADMIN")).with(csrf()))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/admin/refunds/orders/{orderId}/retry", ORDER_ID)
                        .with(as("ROLE_ADMIN")).with(csrf()))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(refundService);
    }

    @Test
    void retryingARefundInProgressIsAConflict() throws Exception {
        when(refundService.retryRefund(ORDER_ID, KEY)).thenThrow(new RefundNotAllowedException("Only a failed refund can be retried"));

        mockMvc.perform(post("/admin/refunds/orders/{orderId}/retry", ORDER_ID)
                        .header("Idempotency-Key", KEY)
                        .with(as("ROLE_ADMIN")).with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(content().string("Only a failed refund can be retried"));
    }

    @Test
    void customerCannotRefundAnything() throws Exception {
        mockMvc.perform(get("/admin/refunds/failed").with(as("ROLE_USER"))).andExpect(status().isForbidden());
        mockMvc.perform(post("/admin/refunds/orders/{orderId}/retry", ORDER_ID)
                        .header("Idempotency-Key", KEY)
                        .with(as("ROLE_USER")).with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/admin/refunds/orders/{orderId}", ORDER_ID)
                        .header("Idempotency-Key", KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason": "I want my money back"}""")
                        .with(as("ROLE_USER")).with(csrf()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(refundService);
    }

    private static RequestPostProcessor as(String role) {
        return jwt()
                .jwt(builder -> builder.subject(ADMIN_ID.toString()))
                .authorities(new SimpleGrantedAuthority(role));
    }
}
