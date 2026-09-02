package com.wick66d.gamix_spring.seller;

import com.wick66d.gamix_spring.exception.DuplicateSellerException;
import com.wick66d.gamix_spring.exception.SellerNotFoundException;
import com.wick66d.gamix_spring.identity.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SellerProfileController.class)
@Import(SecurityConfig.class)
class SellerProfileControllerTest {
    private static final UUID USER_ID =
            UUID.fromString("c8016209-ed11-4562-9baa-b59d83c1e250");
    private static final Instant CREATED_AT =
            Instant.parse("2026-08-30T10:00:00Z");
    private static final Instant SUBMITTED_AT =
            Instant.parse("2026-08-30T11:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SellerProfileService sellerProfileService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void createProfileCallsServiceForAuthenticatedUser() throws Exception {
        SellerProfileResponse response = draftSellerResponse();

        when(sellerProfileService.createProfile(USER_ID)).thenReturn(response);

        mockMvc.perform(post("/seller/create")
                        .with(userJwt())
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.userId").value(USER_ID.toString()))
                .andExpect(jsonPath("$.status").value("DRAFT"));

        verify(sellerProfileService).createProfile(USER_ID);
    }

    @Test
    void createProfileDoesNotCallServiceForUnauthenticatedUser() throws Exception {
        mockMvc.perform(post("/seller/create")
                        .with(csrf()))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(sellerProfileService);
    }

    @Test
    void creatingDuplicateProfileReturnsForbidden() throws Exception {
        when(sellerProfileService.createProfile(USER_ID))
                .thenThrow(new DuplicateSellerException("A seller of this user already exists"));

        mockMvc.perform(post("/seller/create")
                        .with(userJwt())
                        .with(csrf()))
                .andExpect(status().isForbidden())
                .andExpect(content().string("A seller of this user already exists"));

        verify(sellerProfileService).createProfile(USER_ID);
    }

    @Test
    void getMyProfileReturnsAuthenticatedUserProfile() throws Exception {
        SellerProfileResponse response = draftSellerResponse();

        when(sellerProfileService.getMyProfile(USER_ID)).thenReturn(response);

        mockMvc.perform(get("/seller/me")
                        .with(userJwt()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.userId").value(USER_ID.toString()))
                .andExpect(jsonPath("$.username").value("seller-name"))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.createdAt").value(CREATED_AT.toString()));

        verify(sellerProfileService).getMyProfile(USER_ID);
    }

    @Test
    void getMyProfileWithoutAuthenticationReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/seller/me"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(sellerProfileService);
    }

    @Test
    void gettingMissingSellerProfileReturnsNotFound() throws Exception {
        when(sellerProfileService.getMyProfile(USER_ID))
                .thenThrow(new SellerNotFoundException("Seller doesn't exist"));

        mockMvc.perform(get("/seller/me")
                        .with(userJwt()))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Seller doesn't exist"));

        verify(sellerProfileService).getMyProfile(USER_ID);
    }

    @Test
    void submitForReviewUsesAuthenticatedUsersId() throws Exception {
        SellerProfileResponse response = pendingReviewSellerResponse();

        when(sellerProfileService.submitForReview(USER_ID)).thenReturn(response);

        mockMvc.perform(post("/seller/submit-for-review")
                        .with(userJwt())
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.userId").value(USER_ID.toString()))
                .andExpect(jsonPath("$.status").value("PENDING_REVIEW"))
                .andExpect(jsonPath("$.submittedAt").value(SUBMITTED_AT.toString()));

        verify(sellerProfileService).submitForReview(USER_ID);
    }

    @Test
    void submitForReviewWithoutAuthenticationReturnsUnauthorized() throws Exception {
        mockMvc.perform(post("/seller/submit-for-review")
                        .with(csrf()))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(sellerProfileService);
    }

    @Test
    void submittingMissingSellerProfileReturnsNotFound() throws Exception {
        when(sellerProfileService.submitForReview(USER_ID))
                .thenThrow(new SellerNotFoundException("Seller doesn't exist"));

        mockMvc.perform(post("/seller/submit-for-review")
                        .with(userJwt())
                        .with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Seller doesn't exist"));

        verify(sellerProfileService).submitForReview(USER_ID);
    }

    private static RequestPostProcessor userJwt() {
        return jwt().jwt(builder -> builder.subject(USER_ID.toString()));
    }

    private static SellerProfileResponse draftSellerResponse() {
        return new SellerProfileResponse(
                USER_ID,
                "seller-name",
                SellerOnboardingStatus.DRAFT,
                CREATED_AT,
                null,
                null,
                null,
                null,
                null
        );
    }

    private static SellerProfileResponse pendingReviewSellerResponse() {
        return new SellerProfileResponse(
                USER_ID,
                "seller-name",
                SellerOnboardingStatus.PENDING_REVIEW,
                CREATED_AT,
                SUBMITTED_AT,
                null,
                null,
                null,
                null
        );
    }
}
