package com.wick66d.gamix_spring.store.listing;

import com.wick66d.gamix_spring.events.ListingInventoryChangedEvent;
import com.wick66d.gamix_spring.exception.InvalidPurchaseQuantityException;
import com.wick66d.gamix_spring.exception.ListingNotFoundException;
import com.wick66d.gamix_spring.exception.ListingUnavailableException;
import com.wick66d.gamix_spring.global_enums.InventoryStatus;
import com.wick66d.gamix_spring.global_enums.PauseSource;
import com.wick66d.gamix_spring.identity.entities.User;
import com.wick66d.gamix_spring.identity.repository.UserRepository;
import com.wick66d.gamix_spring.store.ListingInventory;
import com.wick66d.gamix_spring.store.ListingReservation;
import com.wick66d.gamix_spring.store.category.entities.Category;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
import com.wick66d.gamix_spring.store.listing.repositories.ListingRepository;
import com.wick66d.gamix_spring.store.platform.Platform;
import com.wick66d.gamix_spring.store.platform.PlatformRepository;
import com.wick66d.gamix_spring.store.product.ProductRepository;
import com.wick66d.gamix_spring.store.product.entities.Product;
import com.wick66d.gamix_spring.store.region.Region;
import com.wick66d.gamix_spring.store.region.RegionRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
@ActiveProfiles("test")
@SpringBootTest
@Transactional
@RecordApplicationEvents
class ListingInventoryServiceTest {
    private static final Instant NOW = Instant.parse("2026-10-20T10:00:00Z");

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private ListingInventory listingInventory;   // the public door, not the implementation class

    @Autowired
    private ApplicationEvents applicationEvents;

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private PlatformRepository platformRepository;
    @Autowired
    private RegionRepository regionRepository;
    @Autowired
    private ListingRepository listingRepository;
    @Autowired
    private EntityManager entityManager;

    private User seller;
    private Product product;
    private Category category;
    private Platform platform;
    private Region region;
    private Listing listing;

    @BeforeEach
    void setUp() {
        seller = userRepository.saveAndFlush(ListingFixtures.seller());

        product = ListingFixtures.product();
        category = ListingFixtures.category(product);
        productRepository.saveAndFlush(product);

        platform = platformRepository.saveAndFlush(ListingFixtures.platform(product));
        region = regionRepository.saveAndFlush(ListingFixtures.region(product));

        listing = listingRepository.saveAndFlush(
                ListingFixtures.activeListing(seller, product, category, platform, region));
    }

    // reserve

    @Test
    void reserveLowersStockAndDescribesTheListing() {
        ListingReservation reservation = listingInventory.reserve(listing.getId(), 2L, NOW);

        // the record carries everything order copies
        assertNotNull(reservation.reservationId());
        assertEquals(listing.getId(), reservation.listingId());
        assertEquals(listing.getTitle(), reservation.title());
        assertEquals(seller.getId(), reservation.sellerId());
        assertEquals(seller.getUsername(), reservation.sellerName());
        assertEquals(product.getName(), reservation.productName());
        assertEquals(category.getName(), reservation.categoryName());
        assertEquals(platform.getName(), reservation.platformName());
        assertEquals(region.getName(), reservation.regionName());
        assertEquals(0, ListingFixtures.PRICE.compareTo(reservation.unitPrice()));

        Listing reloaded = reloadListing();
        assertEquals(ListingFixtures.STOCK - 2, reloaded.getQuantityInStock());
        assertEquals(Long.valueOf(2L), reloaded.getActiveReservations().get(reservation.reservationId()));

        // the event announces the new stock level, not the reserved amount
        ListingInventoryChangedEvent event = singleInventoryEvent();
        assertEquals(listing.getId(), event.listingId());
        assertEquals(ListingFixtures.STOCK - 2, event.quantityInStock());
        assertEquals(InventoryStatus.AVAILABLE, event.inventoryStatus());
    }

    @Test
    void reservingTheLastUnitsMarksTheListingSoldOut() {
        listingInventory.reserve(listing.getId(), ListingFixtures.STOCK, NOW);

        Listing reloaded = reloadListing();
        assertEquals(0, reloaded.getQuantityInStock());
        assertEquals(InventoryStatus.SOLD_OUT, reloaded.getInventoryStatus());
        assertEquals(InventoryStatus.SOLD_OUT, singleInventoryEvent().inventoryStatus());
    }

    @Test
    void reserveRejectsAPausedListing() {
        listing.pause(PauseSource.SELLER, seller.getId(), "Restocking", NOW);
        listingRepository.saveAndFlush(listing);

        assertThrows(ListingUnavailableException.class,
                () -> listingInventory.reserve(listing.getId(), 2L, NOW));

        assertEquals(ListingFixtures.STOCK, reloadListing().getQuantityInStock());
        assertTrue(inventoryEvents().isEmpty());
    }

    @Test
    void reserveRejectsMoreThanIsInStock() {
        assertThrows(InvalidPurchaseQuantityException.class,
                () -> listingInventory.reserve(listing.getId(), ListingFixtures.STOCK + 1, NOW));

        assertEquals(ListingFixtures.STOCK, reloadListing().getQuantityInStock());
        assertTrue(inventoryEvents().isEmpty());
    }

    @Test
    void reserveRejectsAnUnknownListing() {
        assertThrows(ListingNotFoundException.class,
                () -> listingInventory.reserve(999_999L, 1L, NOW));
    }

    // release

    @Test
    void releaseRestoresStockAndAnnouncesTheNewLevel() {
        ListingReservation reservation = listingInventory.reserve(listing.getId(), 2L, NOW);

        listingInventory.release(listing.getId(), reservation.reservationId(), NOW.plusSeconds(60));

        Listing reloaded = reloadListing();
        assertEquals(ListingFixtures.STOCK, reloaded.getQuantityInStock());
        assertTrue(reloaded.getActiveReservations().isEmpty());

        List<ListingInventoryChangedEvent> events = inventoryEvents();
        assertEquals(2, events.size());                                   // reserve, then release
        assertEquals(ListingFixtures.STOCK, events.getLast().quantityInStock());
    }

    // consume

    @Test
    void consumeKeepsStockReducedAndDropsTheReservation() {
        ListingReservation reservation = listingInventory.reserve(listing.getId(), 2L, NOW);

        listingInventory.consume(listing.getId(), reservation.reservationId(), NOW.plusSeconds(60));

        Listing reloaded = reloadListing();
        assertEquals(ListingFixtures.STOCK - 2, reloaded.getQuantityInStock());   // sold, not returned
        assertTrue(reloaded.getActiveReservations().isEmpty());

        // stock didn't change on consume, so there's nothing new to announce
        assertEquals(1, inventoryEvents().size());
    }

    // helpers

    private Listing reloadListing() {
        entityManager.flush();
        entityManager.clear();
        return listingRepository.findById(listing.getId()).orElseThrow();
    }

    private List<ListingInventoryChangedEvent> inventoryEvents() {
        return applicationEvents.stream(ListingInventoryChangedEvent.class).toList();
    }

    private ListingInventoryChangedEvent singleInventoryEvent() {
        List<ListingInventoryChangedEvent> events = inventoryEvents();
        assertEquals(1, events.size());
        return events.getFirst();
    }
}