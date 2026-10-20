package com.wick66d.gamix_spring.search.rebuild;

import com.wick66d.gamix_spring.global_enums.CategoryType;
import com.wick66d.gamix_spring.global_enums.InventoryStatus;
import com.wick66d.gamix_spring.global_enums.ListingStatus;
import com.wick66d.gamix_spring.global_enums.PauseSource;
import com.wick66d.gamix_spring.identity.entities.User;
import com.wick66d.gamix_spring.identity.repository.UserRepository;
import com.wick66d.gamix_spring.search.searchCategory.SearchCategory;
import com.wick66d.gamix_spring.search.searchListing.SearchListing;
import com.wick66d.gamix_spring.search.searchListing.SearchListingRepository;
import com.wick66d.gamix_spring.search.searchPlatform.SearchPlatform;
import com.wick66d.gamix_spring.search.searchPlatform.SearchPlatformRepository;
import com.wick66d.gamix_spring.search.searchProduct.entity.SearchProduct;
import com.wick66d.gamix_spring.search.searchProduct.repository.SearchProductRepository;
import com.wick66d.gamix_spring.search.searchRegion.SearchRegion;
import com.wick66d.gamix_spring.search.searchRegion.SearchRegionRepository;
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
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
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
class SearchProjectionRebuilderIntegrationTest {
    private static final Instant PAUSED_AT = Instant.parse("2026-10-05T19:00:00Z");
    private static final long STALE_LISTING_ID = 999_999L;

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private SearchProjectionRebuilder rebuilder;

    // store side: the source of truth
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

    // search side: the projection being rebuilt
    @Autowired
    private SearchListingRepository searchListingRepository;
    @Autowired
    private SearchProductRepository searchProductRepository;
    @Autowired
    private SearchPlatformRepository searchPlatformRepository;
    @Autowired
    private SearchRegionRepository searchRegionRepository;

    @Autowired
    private EntityManager entityManager;

    private User seller;
    private Product product;
    private Category category;
    private Platform platform;
    private Region euRegion;
    private Region naRegion;
    private Listing activeListing;
    private Listing pausedListing;

    @BeforeEach
    void setUp() {
        seller = userRepository.saveAndFlush(ListingFixtures.seller());

        product = ListingFixtures.product();
        category = ListingFixtures.category(product);
        productRepository.saveAndFlush(product);

        platform = platformRepository.saveAndFlush(ListingFixtures.platform(product));
        euRegion = regionRepository.saveAndFlush(ListingFixtures.region(product));
        naRegion = regionRepository.saveAndFlush(new Region("NA", product));

        // Saved straight through the repository: no events fire, exactly like the seeder.
        // Only the rebuild can get these into search.
        activeListing = listingRepository.saveAndFlush(
                ListingFixtures.activeListing(seller, product, category, platform, euRegion));

        // Different region, so it doesn't collide with the active one on the listing fingerprint index
        Listing toPause = ListingFixtures.activeListing(seller, product, category, platform, naRegion);
        toPause.pause(PauseSource.SELLER, seller.getId(), "Restocking", PAUSED_AT);
        pausedListing = listingRepository.saveAndFlush(toPause);

        // A leftover row that no longer exists in the store. The rebuild must remove it.
        SearchListing stale = new SearchListing();
        stale.setId(STALE_LISTING_ID);
        stale.setQuantityInStock(2L);
        stale.setStatus(ListingStatus.ACTIVE);
        stale.setInventoryStatus(InventoryStatus.AVAILABLE);
        stale.setTitle("Sold out long ago");
        searchListingRepository.saveAndFlush(stale);

        flushAndClear();
    }

    @Test
    void rebuildCopiesTheCatalogueAndDropsWhatIsNotActive() {
        rebuilder.rebuildAll();
        flushAndClear();

        // Listings: only the active one; the stale row is gone
        List<SearchListing> listings = searchListingRepository.findAll();
        assertEquals(1, listings.size());
        assertNotEquals(ListingStatus.ACTIVE, pausedListing.getStatus()); // guard: the fixture really is paused

        SearchListing listing = listings.getFirst();
        assertEquals(activeListing.getId(), listing.getId());
        assertEquals(activeListing.getTitle(), listing.getTitle());
        assertEquals(product.getName(), listing.getProductName());
        assertEquals(category.getName(), listing.getCategoryName());
        assertEquals(seller.getId(), listing.getSellerId());
        assertEquals(seller.getUsername(), listing.getSellerName());
        assertEquals(platform.getName(), listing.getPlatformName());
        assertEquals(euRegion.getName(), listing.getRegionName());

        assertTrue(searchListingRepository.findById(STALE_LISTING_ID).isEmpty());

        // Platforms: the productName must survive the rebuild (it was always null before the fix)
        SearchPlatform searchPlatform = searchPlatformRepository.findById(platform.getId()).orElseThrow();
        assertEquals(platform.getName(), searchPlatform.getName());
        assertEquals(product.getId(), searchPlatform.getProductId());
        assertEquals(product.getName(), searchPlatform.getProductName());

        // Regions: both, each with its productName
        List<SearchRegion> regions = searchRegionRepository.findAll();
        assertEquals(2, regions.size());
        assertTrue(regions.stream().allMatch(region -> product.getName().equals(region.getProductName())));

        // Products: with their categories, which travel as JSON
        SearchProduct searchProduct = searchProductRepository.findById(product.getId()).orElseThrow();
        assertEquals(product.getName(), searchProduct.getName());
        assertEquals(1, searchProduct.getCategories().size());

        SearchCategory searchCategory = searchProduct.getCategories().getFirst();
        assertEquals(category.getId(), searchCategory.getId());
        assertEquals(category.getName(), searchCategory.getName());
        assertEquals(CategoryType.CURRENCY, searchCategory.getCategoryType());
    }

    @Test
    void rebuildCanRunTwiceWithTheSameResult() {
        rebuilder.rebuildAll();
        flushAndClear();

        // The second run deletes rows with the same ids it then inserts again
        rebuilder.rebuildAll();
        flushAndClear();

        assertEquals(1, searchListingRepository.findAll().size());
        assertEquals(1, searchPlatformRepository.findAll().size());
        assertEquals(2, searchRegionRepository.findAll().size());
        assertEquals(1, searchProductRepository.findAll().size());
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}