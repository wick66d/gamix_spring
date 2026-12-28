package com.wick66d.gamix_spring.dispute;

import com.wick66d.gamix_spring.exception.InvalidDisputeTransitionException;
import com.wick66d.gamix_spring.identity.config.SecurityConfig;
import com.wick66d.gamix_spring.identity.services.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({DisputeController.class, AdminDisputeController.class})
@Import(SecurityConfig.class)
class DisputeControllerTest {
    private static final UUID USER_ID = UUID.randomUUID();
    private static final UUID ORDER_ID = UUID.randomUUID();
    private static final UUID DISPUTE_ID = UUID.randomUUID();
    private static final Instant NOW = Instant.parse("2026-12-26T10:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DisputeService disputeService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private UserService userService;

    // Buyer

    @Test
    void buyerOpensADispute() throws Exception {
        when(disputeService.openDispute(ORDER_ID, USER_ID, DisputeReason.NOT_RECEIVED, "Nothing arrived"))
                .thenReturn(response(DisputeStatus.OPEN));

        mockMvc.perform(post("/orders/{orderId}/dispute", ORDER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason": "NOT_RECEIVED", "evidence": "Nothing arrived"}""")
                        .with(userJwt()).with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.orderId").value(ORDER_ID.toString()));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            """
                    {"evidence": "No reason given"}""",
            """
                    {"reason": "NOT_RECEIVED", "evidence": "   "}""",
            """
                    {"reason": "I_CHANGED_MY_MIND", "evidence": "Unknown reason"}"""
    })
    void disputeNeedsAKnownReasonAndEvidence(String body) throws Exception {
        mockMvc.perform(post("/orders/{orderId}/dispute", ORDER_ID)
                        .contentType(MediaType.APPLICATION_JSON).content(body)
                        .with(userJwt()).with(csrf()))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(disputeService);
    }

    @Test
    void anonymousUserCannotOpenADispute() throws Exception {
        mockMvc.perform(post("/orders/{orderId}/dispute", ORDER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason": "NOT_RECEIVED", "evidence": "Nothing arrived"}""")
                        .with(csrf()))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(disputeService);
    }

    // Seller

    @Test
    void sellerListShowsOpenDisputesUnlessAskedOtherwise() throws Exception {
        when(disputeService.getSellerDisputes(eq(USER_ID), any(), any())).thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get("/seller/disputes").with(userJwt())).andExpect(status().isOk());
        mockMvc.perform(get("/seller/disputes").param("status", "SELLER_CONTESTED").with(userJwt())).andExpect(status().isOk());

        verify(disputeService).getSellerDisputes(eq(USER_ID), eq(DisputeStatus.OPEN), any());
        verify(disputeService).getSellerDisputes(eq(USER_ID), eq(DisputeStatus.SELLER_CONTESTED), any());
    }

    @Test
    void contestAfterTheDeadlineIsAConflict() throws Exception {
        when(disputeService.contestDispute(DISPUTE_ID, USER_ID, "Here is the screenshot"))
                .thenThrow(new InvalidDisputeTransitionException("The deadline to answer this dispute has passed"));

        mockMvc.perform(post("/seller/disputes/{disputeId}/contest", DISPUTE_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"response": "Here is the screenshot"}""")
                        .with(userJwt()).with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(content().string("The deadline to answer this dispute has passed"));
    }

    // Admin

    @Test
    void adminDecidesADispute() throws Exception {
        when(disputeService.resolveForSeller(DISPUTE_ID, USER_ID, "The trade is proven"))
                .thenReturn(response(DisputeStatus.RESOLVED_SELLER));

        mockMvc.perform(post("/admin/disputes/{disputeId}/resolve-for-seller", DISPUTE_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"note": "The trade is proven"}""")
                        .with(adminJwt()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED_SELLER"));
    }

    @Test
    void decisionNeedsANote() throws Exception {
        mockMvc.perform(post("/admin/disputes/{disputeId}/resolve-for-buyer", DISPUTE_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"note": " "}""")
                        .with(adminJwt()).with(csrf()))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(disputeService);
    }

    @Test
    void customerCannotReadOrDecideDisputes() throws Exception {
        mockMvc.perform(get("/admin/disputes").with(userJwt())).andExpect(status().isForbidden());
        for (String outcome : List.of("resolve-for-buyer", "resolve-for-seller")) {
            mockMvc.perform(post("/admin/disputes/{disputeId}/" + outcome, DISPUTE_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"note": "I decide for myself"}""")
                            .with(userJwt()).with(csrf()))
                    .andExpect(status().isForbidden());
        }

        verifyNoInteractions(disputeService);
    }

    private static RequestPostProcessor userJwt() {
        return jwt()
                .jwt(builder -> builder.subject(USER_ID.toString()))
                .authorities(new SimpleGrantedAuthority("ROLE_USER"));
    }

    private static RequestPostProcessor adminJwt() {
        return jwt()
                .jwt(builder -> builder.subject(USER_ID.toString()))
                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    private static DisputeResponse response(DisputeStatus status) {
        return new DisputeResponse(DISPUTE_ID, ORDER_ID, USER_ID, UUID.randomUUID(), status, DisputeReason.NOT_RECEIVED,
                "Nothing arrived", null, NOW.plusSeconds(60), null, NOW, null);
    }
}
