package com.wick66d.gamix_spring.seller;

import com.wick66d.gamix_spring.exception.SellerNotFoundException;
import com.wick66d.gamix_spring.identity.config.SecurityConfig;
import com.wick66d.gamix_spring.identity.services.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AdminSellerProfileController.class)
@Import(SecurityConfig.class)
class AdminSellerProfileControllerTest {
    private static final UUID ADMIN_ID =
            UUID.fromString("ab306524-933c-4a3c-96f6-f397dd77eb83");
    private static final UUID SELLER_ID =
            UUID.fromString("302946ec-12ed-453d-b7ce-7a12d4bcac05");
    private static final UUID USER_ID =
            UUID.fromString("c8016209-ed11-4562-9baa-b59d83c1e250");
    private static final Instant CREATED_AT = Instant.parse("2026-08-30T10:00:00Z");
    private static final Instant SUBMITTED_AT = Instant.parse("2026-08-30T11:00:00Z");
    private static final Instant DECIDED_AT = Instant.parse("2026-08-30T12:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SellerProfileService sellerProfileService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private UserService userService;

    @Test
    void adminCanGetPendingSellerProfiles() throws Exception {
        SellerProfileResponse response = pendingSellerResponse();
        PageRequest requestedPage = PageRequest.of(0, 10);

        when(sellerProfileService.getPendingProfiles(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(response), requestedPage, 1));

        mockMvc.perform(get("/admin/seller/profiles")
                        .param("page", "0")
                        .param("size", "10")
                        .with(adminJwt()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content[0].userId").value(SELLER_ID.toString()))
                .andExpect(jsonPath("$.content[0].status").value("PENDING_REVIEW"));

        var pageableCaptor = org.mockito.ArgumentCaptor.forClass(Pageable.class);
        verify(sellerProfileService).getPendingProfiles(pageableCaptor.capture());
        assertEquals(0, pageableCaptor.getValue().getPageNumber());
        assertEquals(10, pageableCaptor.getValue().getPageSize());
    }

    @Test
    void nonAdminCannotGetPendingSellerProfiles() throws Exception {
        mockMvc.perform(get("/admin/seller/profiles")
                        .with(customerJwt()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(sellerProfileService);
    }

    @Test
    void unauthenticatedUserCannotAccessAdminEndpoints() throws Exception {
        mockMvc.perform(post("/admin/seller/{sellerId}/verify", SELLER_ID)
                        .with(csrf()))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(sellerProfileService);
    }

    @Test
    void adminCanVerifySeller() throws Exception {
        SellerProfileResponse response = verifiedSellerResponse();

        when(sellerProfileService.verifyProfile(SELLER_ID))
                .thenReturn(response);

        mockMvc.perform(post("/admin/seller/{sellerId}/verify", SELLER_ID)
                        .with(adminJwt())
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(SELLER_ID.toString()))
                .andExpect(jsonPath("$.status").value("VERIFIED"))
                .andExpect(jsonPath("$.verifiedAt").value(DECIDED_AT.toString()));

        verify(sellerProfileService).verifyProfile(SELLER_ID);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/admin/seller/{sellerId}/verify",
            "/admin/seller/{sellerId}/reject",
            "/admin/seller/{sellerId}/suspend"
    })
    void nonAdminCannotChangeSellerStatus(String endpoint) throws Exception {
        mockMvc.perform(post(endpoint, SELLER_ID)
                        .with(customerJwt())
                        .with(csrf())
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("A reason that must never reach the service"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(sellerProfileService);
    }

    @Test
    void adminCanRejectSellerWithReason() throws Exception {
        String reason = "Identity information could not be verified";

        when(sellerProfileService.rejectProfile(SELLER_ID, reason))
                .thenReturn(rejectedSellerResponse(reason));

        mockMvc.perform(post("/admin/seller/{sellerId}/reject", SELLER_ID)
                        .with(adminJwt())
                        .with(csrf())
                        .contentType(MediaType.TEXT_PLAIN)
                        .content(reason))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(SELLER_ID.toString()))
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.rejectedAt").value(DECIDED_AT.toString()))
                .andExpect(jsonPath("$.rejectionReason").value(reason));

        verify(sellerProfileService).rejectProfile(SELLER_ID, reason);
    }

    @Test
    void adminCanSuspendSellerWithReason() throws Exception {
        String reason = "Repeated marketplace policy violations";

        when(sellerProfileService.suspendProfile(SELLER_ID, reason))
                .thenReturn(suspendedSellerResponse(reason));

        mockMvc.perform(post("/admin/seller/{sellerId}/suspend", SELLER_ID)
                        .with(adminJwt())
                        .with(csrf())
                        .contentType(MediaType.TEXT_PLAIN)
                        .content(reason))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(SELLER_ID.toString()))
                .andExpect(jsonPath("$.status").value("SUSPENDED"))
                .andExpect(jsonPath("$.suspendedAt").value(DECIDED_AT.toString()))
                .andExpect(jsonPath("$.suspensionReason").value(reason));

        verify(sellerProfileService).suspendProfile(SELLER_ID, reason);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/admin/seller/{sellerId}/reject",
            "/admin/seller/{sellerId}/suspend"
    })
    void reasonIsRequiredForRejectAndSuspend(String endpoint) throws Exception {
        mockMvc.perform(post(endpoint, SELLER_ID)
                        .with(adminJwt())
                        .with(csrf())
                        .contentType(MediaType.TEXT_PLAIN))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(sellerProfileService);
    }

    @Test
    void verifyingUnknownSellerReturnsNotFound() throws Exception {
        when(sellerProfileService.verifyProfile(SELLER_ID))
                .thenThrow(new SellerNotFoundException("Seller doesn't exist"));

        mockMvc.perform(post("/admin/seller/{sellerId}/verify", SELLER_ID)
                        .with(adminJwt())
                        .with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Seller doesn't exist"));

        verify(sellerProfileService).verifyProfile(SELLER_ID);
    }

    private static RequestPostProcessor adminJwt() {
        return jwt()
                .jwt(builder -> builder.subject(ADMIN_ID.toString()))
                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    private static RequestPostProcessor customerJwt() {
        return jwt()
                .jwt(builder -> builder.subject(USER_ID.toString()))
                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"));
    }

    private static SellerProfileResponse pendingSellerResponse() {
        return response(SellerOnboardingStatus.PENDING_REVIEW, null, null, null, null, null);
    }

    private static SellerProfileResponse verifiedSellerResponse() {
        return response(SellerOnboardingStatus.VERIFIED, DECIDED_AT, null, null, null, null);
    }

    private static SellerProfileResponse rejectedSellerResponse(String reason) {
        return response(SellerOnboardingStatus.REJECTED, null, DECIDED_AT, null, reason, null);
    }

    private static SellerProfileResponse suspendedSellerResponse(String reason) {
        return response(SellerOnboardingStatus.SUSPENDED, null, null, DECIDED_AT, null, reason);
    }

    private static SellerProfileResponse response(
            SellerOnboardingStatus status,
            Instant verifiedAt,
            Instant rejectedAt,
            Instant suspendedAt,
            String rejectionReason,
            String suspensionReason
    ) {
        return new SellerProfileResponse(
                SELLER_ID,
                "seller-name",
                status,
                CREATED_AT,
                SUBMITTED_AT,
                verifiedAt,
                rejectedAt,
                suspendedAt,
                rejectionReason,
                suspensionReason
        );
    }
}
