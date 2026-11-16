package com.wick66d.gamix_spring.store.listing.delivery;

import com.wick66d.gamix_spring.exception.InvalidListingTransitionException;
import com.wick66d.gamix_spring.identity.entities.User;
import com.wick66d.gamix_spring.identity.repository.UserRepository;
import com.wick66d.gamix_spring.seller.SellerProfile;
import com.wick66d.gamix_spring.seller.SellerProfileRepository;
import com.wick66d.gamix_spring.store.ListingInventory;
import com.wick66d.gamix_spring.store.ListingReservation;
import com.wick66d.gamix_spring.store.category.entities.Category;
import com.wick66d.gamix_spring.store.listing.ListingFixtures;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
import com.wick66d.gamix_spring.store.listing.repositories.ListingRepository;
import com.wick66d.gamix_spring.store.platform.Platform;
import com.wick66d.gamix_spring.store.platform.PlatformRepository;
import com.wick66d.gamix_spring.store.product.ProductRepository;
import com.wick66d.gamix_spring.store.product.entities.Product;
import com.wick66d.gamix_spring.store.region.Region;
import com.wick66d.gamix_spring.store.region.RegionRepository;
import com.wick66d.gamix_spring.support.MutableClock;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
@ActiveProfiles("test")
@SpringBootTest
@Transactional
class DeliveryCodeIntegrationTest {
    private static final Instant NOW = Instant.parse("2026-09-30T08:40:00Z");
    private static final UUID SELLER_ID = ListingFixtures.SELLER_ID;

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private DeliveryCodeService deliveryCodeService;
    @Autowired
    private DeliveryCodeRepository deliveryCodeRepository;
    @Autowired
    private ListingInventory listingInventory;
    @Autowired
    private ListingRepository listingRepository;
    @Autowired
    private SellerProfileRepository sellerProfileRepository;
    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private PlatformRepository platformRepository;
    @Autowired
    private RegionRepository regionRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private MutableClock testClock;

    private User seller;
    private Product product;
    private Category category;
    private Platform platform;
    private Region region;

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

        seller = userRepository.saveAndFlush(ListingFixtures.seller());
        SellerProfile profile = new SellerProfile(seller, NOW);
        profile.submitForReview(NOW);
        profile.verify(NOW);
        sellerProfileRepository.saveAndFlush(profile);

        product = ListingFixtures.product();
        category = ListingFixtures.category(product);
        productRepository.saveAndFlush(product);
        platform = platformRepository.saveAndFlush(ListingFixtures.platform(product));
        region = regionRepository.saveAndFlush(ListingFixtures.region(product));
    }

    @Test
    void storedValueIsCiphertextNotTheCode() {
        Long listingId = activeListingWithCodes(List.of("PLAIN-KEY-0001"));

        List<String> stored = jdbcTemplate.queryForList(
                "select secret_ciphertext from delivery_codes where listing_id = ?", String.class, listingId);

        assertEquals(1, stored.size());
        assertTrue(stored.get(0).startsWith("v1:"));
        assertFalse(stored.get(0).contains("PLAIN-KEY-0001"));
    }

    @Test
    void stockPlusReservationsAlwaysEqualsAvailableCodes() {
        Long listingId = activeListingWithCodes(List.of("K-1", "K-2", "K-3", "K-4", "K-5"));
        assertInvariant(listingId, 5);                                    // 5 + 0 = 5

        ListingReservation a = listingInventory.reserve(listingId, 2L, NOW);
        assertInvariant(listingId, 5);                                    // 3 + 2 = 5

        ListingReservation b = listingInventory.reserve(listingId, 1L, NOW);
        assertInvariant(listingId, 5);                                    // 2 + 3 = 5

        listingInventory.release(listingId, b.reservationId(), NOW);
        assertInvariant(listingId, 5);                                    // 3 + 2 = 5, no code row touched

        listingInventory.consume(listingId, a.reservationId(), NOW);
        assertInvariant(listingId, 3);                                    // 3 + 0 = 3
        assertEquals(2, deliveryCodeRepository
                .findByReservationIdAndStatusOrderByCreatedAtAsc(a.reservationId(), DeliveryCodeStatus.DELIVERED).size());

        deliveryCodeService.removeCode(SELLER_ID, listingId, anyAvailableCodeId(listingId));
        assertInvariant(listingId, 2);                                    // 2 + 0 = 2
    }

    @Test
    void codeCannotBeRemovedWhenAllStockIsReserved() {
        Long listingId = activeListingWithCodes(List.of("ONLY-KEY"));
        listingInventory.reserve(listingId, 1L, NOW);                    // stock 0, 1 reserved
        UUID codeId = anyAvailableCodeId(listingId);

        assertThrows(InvalidListingTransitionException.class,
                () -> deliveryCodeService.removeCode(SELLER_ID, listingId, codeId));
    }

    // helpers

    private Long activeListingWithCodes(List<String> codes) {
        Listing draft = listingRepository.saveAndFlush(
                ListingFixtures.autoDeliveryDraft(seller, product, category, platform, region));
        deliveryCodeService.publishCodes(SELLER_ID, draft.getId(), new UploadDeliveryCodesRequest(codes));
        ListingFixtures.submitAndApprove(draft);           // stock > 0 now, so submit is allowed
        listingRepository.saveAndFlush(draft);
        return draft.getId();
    }

    private void assertInvariant(Long listingId, long expectedAvailable) {
        entityManager.flush();
        entityManager.clear();

        Listing listing = listingRepository.findById(listingId).orElseThrow();
        long reserved = listing.getActiveReservations().values().stream().mapToLong(Long::longValue).sum();
        long available = deliveryCodeRepository.countByListing_IdAndStatus(listingId, DeliveryCodeStatus.AVAILABLE);

        assertEquals(expectedAvailable, available);
        assertEquals(available, listing.getQuantityInStock() + reserved);
    }

    private UUID anyAvailableCodeId(Long listingId) {
        return deliveryCodeRepository.findViewsByListingId(listingId).stream()
                .filter(view -> view.status() == DeliveryCodeStatus.AVAILABLE)
                .findFirst().orElseThrow()
                .id();
    }
}