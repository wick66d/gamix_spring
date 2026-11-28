package com.wick66d.gamix_spring.store.listing;

import com.wick66d.gamix_spring.exception.DuplicateListingException;
import com.wick66d.gamix_spring.exception.ListingNotFoundException;
import com.wick66d.gamix_spring.identity.config.SecurityConfig;
import com.wick66d.gamix_spring.identity.services.UserService;
import com.wick66d.gamix_spring.shared.Currency;
import com.wick66d.gamix_spring.store.CategoryType;
import com.wick66d.gamix_spring.store.InventoryStatus;
import com.wick66d.gamix_spring.store.ListingStatus;
import com.wick66d.gamix_spring.store.MarketType;
import com.wick66d.gamix_spring.store.listing.controllers.ListingSellerController;
import com.wick66d.gamix_spring.store.listing.delivery.DeliveryCodeService;
import com.wick66d.gamix_spring.store.listing.dtos.CreateListingDTO;
import com.wick66d.gamix_spring.store.listing.dtos.ListingDTO;
import com.wick66d.gamix_spring.store.listing.dtos.UpdateListingDTO;
import com.wick66d.gamix_spring.store.listing.services.ListingService;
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

import static com.wick66d.gamix_spring.store.listing.ListingFixtures.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ListingSellerController.class)
@Import(SecurityConfig.class)
public class ListingSellerControllerTest {
    private static final Instant CREATED_AT = Instant.parse("2026-08-10T09:00:20Z");
    private static final String REASON = "Out of stock for now";
    private static final String REASON_BODY = """
            {"reason": "Out of stock for now"}
            """;
    private static final String CREATE_BODY = """
            {
                "categoryId": 2,
                "productId": 1,
                "title": "10000 WoW gold",
                "description": "Test listing description",
                "currency": "EUR",
                "price": 10.00,
                "quantityInStock": 10,
                "platformId": 3,
                "regionId": 4,
                "listingType": "INGAMEMANUALTRADE"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DeliveryCodeService deliveryCodeService;

    @MockitoBean
    private ListingService listingService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private JwtDecoder jwtDecoder;


    @Test
    void createListingReturnsCreatedDraftForAuthenticatedSeller() throws Exception {
        CreateListingDTO expectedDto = new CreateListingDTO(2L, 1L, TITLE, DESCRIPTION, Currency.EUR,
                PRICE, STOCK, 3L, 4L, LISTING_TYPE);

        when(listingService.createDraftListing(expectedDto, SELLER_ID))
                .thenReturn(listingDto(ListingStatus.DRAFT));

        mockMvc.perform(post("/seller/listings")
                        .with(sellerJwt())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_BODY))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(LISTING_ID))
                .andExpect(jsonPath("$.title").value(TITLE))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.sellerId").value(SELLER_ID.toString()))
                .andExpect(jsonPath("$.createdAt").value(CREATED_AT.toString()));

        verify(listingService).createDraftListing(expectedDto, SELLER_ID);
    }

    @Test
    void createListingWithInvalidBodyReturnsBadRequest() throws Exception {
        String tooShortTitle = CREATE_BODY.replace(TITLE, "short");

        mockMvc.perform(post("/seller/listings")
                        .with(sellerJwt())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tooShortTitle))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(listingService);
    }

    @Test
    void createListingWithoutAuthenticationReturnsUnauthorized() throws Exception {
        mockMvc.perform(post("/seller/listings")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_BODY))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(listingService);
    }

    @Test
    void creatingDuplicateListingReturnsConflict() throws Exception {
        CreateListingDTO expectedDto = new CreateListingDTO(2L, 1L, TITLE, DESCRIPTION,
                Currency.EUR, PRICE, STOCK, 3L, 4L, LISTING_TYPE);

        when(listingService.createDraftListing(expectedDto, SELLER_ID))
                .thenThrow(new DuplicateListingException("You already have this offer"));

        mockMvc.perform(post("/seller/listings")
                        .with(sellerJwt())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_BODY))
                .andExpect(status().isConflict())
                .andExpect(content().string("You already have this offer"));
    }

    @Test
    void updateListingPassesPartialBodyAndSellerIdToService() throws Exception {
        UpdateListingDTO expectedDto = new UpdateListingDTO(
                null, null, new BigDecimal("12.50"), null, null, null
        );

        when(listingService.updateOwnListing(SELLER_ID, LISTING_ID, expectedDto))
                .thenReturn(listingDto(ListingStatus.DRAFT));

        mockMvc.perform(patch("/seller/listings/{id}", LISTING_ID)
                        .with(sellerJwt())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"price": 12.50}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(LISTING_ID))
                .andExpect(jsonPath("$.status").value("DRAFT"));

        verify(listingService).updateOwnListing(SELLER_ID, LISTING_ID, expectedDto);
    }

    @Test
    void updateListingWithInvalidPriceReturnsBadRequest() throws Exception {
        mockMvc.perform(patch("/seller/listings/{id}", LISTING_ID)
                        .with(sellerJwt())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"price": 0}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(listingService);
    }

    @Test
    void updatingUnknownListingReturnsNotFound() throws Exception {
        UpdateListingDTO expectedDto = new UpdateListingDTO(
                null, null, new BigDecimal("12.50"), null, null, null
        );

        when(listingService.updateOwnListing(SELLER_ID, LISTING_ID, expectedDto))
                .thenThrow(new ListingNotFoundException("Specified listing was not found."));

        mockMvc.perform(patch("/seller/listings/{id}", LISTING_ID)
                        .with(sellerJwt())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"price": 12.50}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Specified listing was not found."));
    }

    @Test
    void deleteListingReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/seller/listings/{id}", LISTING_ID)
                        .with(sellerJwt())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REASON_BODY))
                .andExpect(status().isNoContent());

        verify(listingService).deleteOwnListing(SELLER_ID, REASON, LISTING_ID);
    }

    @Test
    void deletingUnknownListingReturnsNotFound() throws Exception {
        doThrow(new ListingNotFoundException("Specified listing was not found"))
                .when(listingService).deleteOwnListing(SELLER_ID, REASON, LISTING_ID);

        mockMvc.perform(delete("/seller/listings/{id}", LISTING_ID)
                        .with(sellerJwt())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REASON_BODY))
                .andExpect(status().isNotFound())
                .andExpect(content()
                        .string("Specified listing was not found"));
    }

    @Test
    void submitForReviewReturnsOk() throws Exception {
        mockMvc.perform(post("/seller/listings/{listingId}/submission", LISTING_ID)
                        .with(sellerJwt())
                        .with(csrf()))
                .andExpect(status().isOk());

        verify(listingService).submitOwnReview(SELLER_ID, LISTING_ID);
    }

    @Test
    void pauseListingReturnsNoContent() throws Exception {
        mockMvc.perform(post("/seller/listings/{listingId}/pause", LISTING_ID)
                        .with(sellerJwt())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REASON_BODY))
                .andExpect(status().isNoContent());

        verify(listingService).pauseOwnListing(SELLER_ID, LISTING_ID, REASON);
    }

    @Test
    void pauseListingWithoutBodyReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/seller/listings/{listingId}/pause", LISTING_ID)
                        .with(sellerJwt())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(listingService);
    }

    @Test
    void resumeListingReturnsNoContent() throws Exception {
        mockMvc.perform(post("/seller/listings/{listingId}/resume", LISTING_ID)
                        .with(sellerJwt())
                        .with(csrf()))
                .andExpect(status().isNoContent());

        verify(listingService).resumeOwnListing(SELLER_ID, LISTING_ID);
    }

    private static RequestPostProcessor sellerJwt() {
        return jwt().jwt(builder -> builder.subject(SELLER_ID.toString()))
                .authorities(new SimpleGrantedAuthority("ROLE_SELLER"));
    }

    private static ListingDTO listingDto(ListingStatus status) {
        return new ListingDTO(
                LISTING_ID, TITLE, DESCRIPTION, PRICE, STOCK,
                2L, "Gold", status, LISTING_TYPE, InventoryStatus.AVAILABLE,
                CategoryType.CURRENCY, 1L, SELLER_ID, "test-seller", "World of Warcraft",
                MarketType.INGAME, 3L, "PC", 4L, "EU",
                CREATED_AT, null, null, null, null, null, null, null, null
        );
    }
}
