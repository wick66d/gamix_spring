package com.wick66d.gamix_spring.store.listing;

import com.wick66d.gamix_spring.exception.ListingNotFoundException;
import com.wick66d.gamix_spring.global_enums.CategoryType;
import com.wick66d.gamix_spring.global_enums.InventoryStatus;
import com.wick66d.gamix_spring.global_enums.ListingStatus;
import com.wick66d.gamix_spring.global_enums.MarketType;
import com.wick66d.gamix_spring.identity.config.SecurityConfig;
import com.wick66d.gamix_spring.identity.services.UserService;
import com.wick66d.gamix_spring.store.listing.controllers.ListingAdminController;
import com.wick66d.gamix_spring.store.listing.dtos.ListingDTO;
import com.wick66d.gamix_spring.store.listing.services.ListingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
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

import static com.wick66d.gamix_spring.store.listing.ListingFixtures.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ListingAdminController.class)
@Import(SecurityConfig.class)
class ListingAdminControllerTest {
    private static final Instant CREATED_AT = Instant.parse("2026-08-30T09:00:00Z");
    private static final Instant SUBMITTED_AT = Instant.parse("2026-08-30T10:00:00Z");
    private static final String REASON = "Violates marketplace policy";
    private static final String REASON_BODY = """
            {"reason": "Violates marketplace policy"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ListingService listingService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private UserService userService;

    @Test
    void adminCanGetPendingListings() throws Exception {
        PageRequest requestedPage = PageRequest.of(0, 10);

        when(listingService.getPendingListings(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(pendingListingDto()), requestedPage, 1));

        mockMvc.perform(get("/admin/listings/pending")
                        .param("page", "0")
                        .param("size", "10")
                        .with(adminJwt()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content[0].id").value(LISTING_ID))
                .andExpect(jsonPath("$.content[0].status").value("PENDING_REVIEW"));

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(listingService).getPendingListings(pageableCaptor.capture());
        assertEquals(0, pageableCaptor.getValue().getPageNumber());
        assertEquals(10, pageableCaptor.getValue().getPageSize());
    }

    @Test
    void adminCanGetSinglePendingListing() throws Exception {
        when(listingService.getPendingListing(LISTING_ID)).thenReturn(pendingListingDto());

        mockMvc.perform(get("/admin/listings/pending/{listingId}", LISTING_ID)
                        .with(adminJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(LISTING_ID))
                .andExpect(jsonPath("$.title").value(TITLE))
                .andExpect(jsonPath("$.status").value("PENDING_REVIEW"))
                .andExpect(jsonPath("$.sellerId").value(SELLER_ID.toString()))
                .andExpect(jsonPath("$.lastSubmittedAt").value(SUBMITTED_AT.toString()));

        verify(listingService).getPendingListing(LISTING_ID);
    }

    @Test
    void gettingUnknownPendingListingReturnsNotFound() throws Exception {
        when(listingService.getPendingListing(LISTING_ID))
                .thenThrow(new ListingNotFoundException("Specified listing not found"));

        mockMvc.perform(get("/admin/listings/pending/{listingId}", LISTING_ID)
                        .with(adminJwt()))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Specified listing not found"));
    }

    @Test
    void unauthenticatedUserCannotGetPendingListings() throws Exception {
        mockMvc.perform(get("/admin/listings/pending"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(listingService);
    }

    @Test
    void adminCanApproveListing() throws Exception {
        mockMvc.perform(post("/admin/listings/{listingId}/approve", LISTING_ID)
                        .with(adminJwt())
                        .with(csrf()))
                .andExpect(status().isNoContent());

        verify(listingService).approveListing(LISTING_ID, ADMIN_ID);
    }

    @Test
    void adminCanResumeListing() throws Exception {
        mockMvc.perform(post("/admin/listings/{listingId}/resume", LISTING_ID)
                        .with(adminJwt())
                        .with(csrf()))
                .andExpect(status().isNoContent());

        verify(listingService).resumeListing(LISTING_ID, ADMIN_ID);
    }

    @Test
    void adminCanPauseListingWithReason() throws Exception {
        mockMvc.perform(post("/admin/listings/{listingId}/pause", LISTING_ID)
                        .with(adminJwt())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REASON_BODY))
                .andExpect(status().isNoContent());

        verify(listingService).pauseListing(ADMIN_ID, LISTING_ID, REASON);
    }

    @Test
    void adminCanRejectListingWithReason() throws Exception {
        mockMvc.perform(post("/admin/listings/{listingId}/reject", LISTING_ID)
                        .with(adminJwt())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REASON_BODY))
                .andExpect(status().isNoContent());

        verify(listingService).rejectListing(ADMIN_ID, LISTING_ID, REASON);
    }

    @Test
    void adminCanSoftDeleteListingWithReason() throws Exception {
        mockMvc.perform(post("/admin/listings/{listingId}/delete", LISTING_ID)
                        .with(adminJwt())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REASON_BODY))
                .andExpect(status().isNoContent());

        verify(listingService).softDeleteListing(ADMIN_ID, REASON, LISTING_ID);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/admin/listings/{listingId}/pause",
            "/admin/listings/{listingId}/reject",
            "/admin/listings/{listingId}/delete"
    })
    void reasonBodyIsRequired(String endpoint) throws Exception {
        mockMvc.perform(post(endpoint, LISTING_ID)
                        .with(adminJwt())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(listingService);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/admin/listings/{listingId}/approve",
            "/admin/listings/{listingId}/resume",
            "/admin/listings/{listingId}/pause",
            "/admin/listings/{listingId}/reject",
            "/admin/listings/{listingId}/delete"
    })
    void unauthenticatedUserCannotModerateListings(String endpoint) throws Exception {
        mockMvc.perform(post(endpoint, LISTING_ID)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REASON_BODY))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(listingService);
    }

    @Test
    void approvingUnknownListingReturnsNotFound() throws Exception {
        doThrow(new ListingNotFoundException("Specified listing was not found."))
                .when(listingService).approveListing(LISTING_ID, ADMIN_ID);

        mockMvc.perform(post("/admin/listings/{listingId}/approve", LISTING_ID)
                        .with(adminJwt())
                        .with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Specified listing was not found."));
    }

    private static RequestPostProcessor adminJwt() {
        return jwt()
                .jwt(builder -> builder.subject(ADMIN_ID.toString()))
                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    private static ListingDTO pendingListingDto() {
        return new ListingDTO(
                LISTING_ID, TITLE, DESCRIPTION, PRICE, STOCK,
                2L, "Gold", ListingStatus.PENDING_REVIEW, LISTING_TYPE, InventoryStatus.AVAILABLE,
                CategoryType.CURRENCY, 1L, SELLER_ID, "test-seller", "World of Warcraft", MarketType.INGAME,
                3L, "PC", 4L, "EU",
                CREATED_AT, null, null, SUBMITTED_AT, null, null, null, null, null
        );
    }
}