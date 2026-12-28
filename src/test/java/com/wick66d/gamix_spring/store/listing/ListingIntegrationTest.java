package com.wick66d.gamix_spring.store.listing;

import com.wick66d.gamix_spring.exception.DuplicateListingException;
import com.wick66d.gamix_spring.exception.ListingNotFoundException;
import com.wick66d.gamix_spring.exception.SellerNotFoundException;
import com.wick66d.gamix_spring.identity.entities.User;
import com.wick66d.gamix_spring.identity.repository.UserRepository;
import com.wick66d.gamix_spring.search.searchListing.SearchListingDTO;
import com.wick66d.gamix_spring.search.searchListing.SearchListingService;
import com.wick66d.gamix_spring.seller.SellerProfile;
import com.wick66d.gamix_spring.store.InventoryStatus;
import com.wick66d.gamix_spring.store.ListingStatus;
import com.wick66d.gamix_spring.store.category.entities.Category;
import com.wick66d.gamix_spring.store.listing.dtos.CreateListingDTO;
import com.wick66d.gamix_spring.store.listing.dtos.ListingDTO;
import com.wick66d.gamix_spring.store.listing.dtos.UpdateListingDTO;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
import com.wick66d.gamix_spring.store.listing.entities.moderation.ListingLifecycleActionType;
import com.wick66d.gamix_spring.store.listing.entities.moderation.ListingModerationAction;
import com.wick66d.gamix_spring.store.listing.entities.moderation.ListingModerationActionRepository;
import com.wick66d.gamix_spring.store.listing.repositories.ListingRepository;
import com.wick66d.gamix_spring.store.listing.services.ListingService;
import com.wick66d.gamix_spring.store.platform.Platform;
import com.wick66d.gamix_spring.store.platform.PlatformRepository;
import com.wick66d.gamix_spring.store.product.ProductRepository;
import com.wick66d.gamix_spring.store.product.entities.Product;
import com.wick66d.gamix_spring.store.region.Region;
import com.wick66d.gamix_spring.store.region.RegionRepository;
import jakarta.persistence.EntityManager;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@ActiveProfiles("test")
@Testcontainers
@SpringBootTest
@Transactional
public class ListingIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ListingService listingService;
    @Autowired
    private SearchListingService searchListingService;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private PlatformRepository platformRepository;
    @Autowired
    private RegionRepository regionRepository;
    @Autowired
    private ListingModerationActionRepository listingModerationActionRepository;
    private static final Instant SETUP_TIME = Instant.parse("2026-10-05T19:00:00Z");
    private Product product;
    private Category category;
    private Platform platform;
    private Region region;
    private User seller;
    @Autowired
    private ListingRepository listingRepository;

    @BeforeEach
    void setUp() {
        seller = saveUser(ListingFixtures.seller());

        SellerProfile profile = new SellerProfile(seller, SETUP_TIME);
        profile.submitForReview(SETUP_TIME);
        profile.verify(SETUP_TIME);
        entityManager.persist(profile);
        product = ListingFixtures.product();
        category = ListingFixtures.category(product);
        productRepository.saveAndFlush(product);
        platform = platformRepository.saveAndFlush(ListingFixtures.platform(product));
        region = regionRepository.saveAndFlush(ListingFixtures.region(product));
    }

    @Test
    @WithMockUser(roles = {"SELLER", "ADMIN"})
    void approvedListingAppearsInSearch() {
        createApprovedListing("WoW 20k Gold!");

        List<SearchListingDTO> results = searchResults();
        assertEquals(1, results.size());
        SearchListingDTO found = results.getFirst();

        assertMatchesCatalog(found);
        assertEquals("WoW 20k Gold!", found.title());
        assertEquals(0, ListingFixtures.PRICE.compareTo(found.price()));
    }

    private void assertMatchesCatalog(SearchListingDTO found) {
        assertEquals(product.getId(), found.productId());
        assertEquals(category.getId(), found.categoryId());
        assertEquals(seller.getId(), found.sellerId());
        assertEquals(platform.getId(), found.platformId());
        assertEquals(platform.getName(), found.platformName());
        assertEquals(region.getId(), found.regionId());
        assertEquals(region.getName(), found.regionName());
        assertEquals(InventoryStatus.AVAILABLE, found.inventoryStatus());
    }

    private List<SearchListingDTO> searchResults() {
        flushAndClear();

        return searchListingService.getListings(product.getMarketType(), product.getId(),
                category.getId(), null, null, null, PageRequest.of(0, 10)).getContent();
    }

    @Test
    @WithMockUser(roles = {"SELLER", "ADMIN"})
    void draftAndPendingListingsAreNotInSearch() {
        ListingDTO dto = createDraft("WoW 20k Gold!");

        List<SearchListingDTO> firstResults = searchResults();
        assertEquals(0, firstResults.size());

        listingService.submitOwnReview(seller.getId(), dto.id());

        List<SearchListingDTO> secondResults = searchResults();
        assertEquals(0, secondResults.size());
    }

    @Test
    @WithMockUser(roles = {"SELLER", "ADMIN"})
    void pausedListingLeavesSearchAndReturnsOnResume() {
        ListingDTO dto = createApprovedListing("WoW 20k Gold!");


        List<SearchListingDTO> firstResults = searchResults();
        assertEquals(1, firstResults.size());

        listingService.pauseOwnListing(seller.getId(), dto.id(), "Too many requests");

        List<SearchListingDTO> secondResults = searchResults();
        assertEquals(0, secondResults.size());

        listingService.resumeOwnListing(seller.getId(), dto.id());
        List<SearchListingDTO> thirdResults = searchResults();
        assertEquals(1, thirdResults.size());

        SearchListingDTO found = thirdResults.getFirst();
        assertMatchesCatalog(found);
        assertEquals("WoW 20k Gold!", found.title());
        assertEquals(0, ListingFixtures.PRICE.compareTo(found.price()));
    }

    @Test
    @WithMockUser(roles = {"SELLER", "ADMIN"})
    void sensitiveEditRemovesListingFromSearchUntilReapproved() {
        ListingDTO dto = createApprovedListing("WoW 20k Gold!");

        List<SearchListingDTO> firstResults = searchResults();
        assertEquals(1, firstResults.size());

        listingService.updateOwnListing(seller.getId(), dto.id(), title("Updated WoW 20k Gold title"));

        List<SearchListingDTO> secondResults = searchResults();
        assertEquals(0, secondResults.size());

        listingService.approveListing(dto.id(), ListingFixtures.ADMIN_ID);
        List<SearchListingDTO> thirdResults = searchResults();
        assertEquals(1, thirdResults.size());

        SearchListingDTO found = thirdResults.getFirst();
        assertMatchesCatalog(found);
        assertEquals("Updated WoW 20k Gold title", found.title());
        assertEquals(0, ListingFixtures.PRICE.compareTo(found.price()));
    }

    @Test
    @WithMockUser(roles = {"SELLER", "ADMIN"})
    void stockEditUpdatesSearchInPlace() {
        ListingDTO dto = createApprovedListing("WoW 20k Gold!");


        List<SearchListingDTO> firstResults = searchResults();
        assertEquals(1, firstResults.size());

        listingService.updateOwnListing(seller.getId(), dto.id(), stock(29L));

        List<SearchListingDTO> secondResults = searchResults();
        assertEquals(1, secondResults.size());

        SearchListingDTO found = secondResults.getFirst();
        assertMatchesCatalog(found);
        assertEquals(29L, found.quantityInStock());
        assertEquals(0, ListingFixtures.PRICE.compareTo(found.price()));
    }

    @Test
    @WithMockUser(roles = {"SELLER", "ADMIN"})
    void deletedListingLeavesSearch() {
        ListingDTO dto = createApprovedListing("WoW 20k Gold!");

        List<SearchListingDTO> firstResults = searchResults();
        assertEquals(1, firstResults.size());

        listingService.deleteOwnListing(seller.getId(), "Sold out", dto.id());

        List<SearchListingDTO> secondResults = searchResults();
        assertEquals(0, secondResults.size());
    }

    @Test
    @WithMockUser(roles = {"SELLER", "ADMIN"})
    void lifecycleActionsAreStoredInOrder() {
        ListingDTO dto = createApprovedListing("WoW 20k Gold!");

        List<ListingLifecycleActionType> types = listingModerationActionRepository
                .findByListing_IdOrderByOccurredAtAscIdAsc(dto.id()).stream()
                .map(ListingModerationAction::getActionType).toList();

        assertEquals(List.of(ListingLifecycleActionType.CREATED,
                ListingLifecycleActionType.SUBMITTED_FOR_REVIEW,
                ListingLifecycleActionType.APPROVED), types);
    }

    @Test
    @WithMockUser(roles = {"SELLER"})
    void sameOfferCannotBeCreatedTwice() {
        ListingDTO dto = createDraft("WoW 20k Gold!");
        assertThrows(DuplicateListingException.class, () ->
                createDraft("   WOW 20K     GOLD!   "));
    }

    @Test
    @WithMockUser(roles = {"SELLER", "ADMIN"})
    void offerCanBeRecreatedAfterDeletion() {
        ListingDTO firstDraft = createDraft("WoW 20k Gold!");
        listingService.submitOwnReview(seller.getId(), firstDraft.id());
        listingService.approveListing(firstDraft.id(), ListingFixtures.ADMIN_ID);

        listingService.deleteOwnListing(seller.getId(), "Sold out", firstDraft.id());

        ListingDTO secondDraft = createDraft("WoW 20k Gold!");
        listingService.submitOwnReview(seller.getId(), secondDraft.id());
        listingService.approveListing(secondDraft.id(), ListingFixtures.ADMIN_ID);

        assertNotEquals(firstDraft.id(), secondDraft.id());
        assertEquals(1, searchResults().size());
    }

    @Test
    void userWithoutSellerProfileCannotCreateListing() {
        User customer = saveUser(new User(ListingFixtures.CUSTOMER_ID,
                "buyer@gamix.test", "test-buyer"));
        CreateListingDTO dto = new CreateListingDTO(category.getId(), product.getId(), ListingFixtures.TITLE, ListingFixtures.DESCRIPTION,
                ListingFixtures.PRICE, ListingFixtures.STOCK, platform.getId(), region.getId(),
                ListingFixtures.LISTING_TYPE);

        assertThrows(SellerNotFoundException.class, () -> listingService.createDraftListing(dto, customer.getId()));

        assertEquals(0, listingRepository.count());

    }

    @Test
    @WithMockUser
    void nonAdminCannotApproveListing() {
        ListingDTO dto = createDraft("WoW 20K gold!", seller.getId());
        listingService.submitOwnReview(seller.getId(), dto.id());

        assertThrows(AccessDeniedException.class, () ->
                listingService.approveListing(dto.id(), ListingFixtures.ADMIN_ID));

        flushAndClear();
        assertEquals(ListingStatus.PENDING_REVIEW,
                listingRepository.findById(dto.id()).orElseThrow().getStatus());
    }

    @Test
    void databaseRejectsDuplicateEvenWithoutThePreCheck() {
        createDraft(ListingFixtures.TITLE, seller.getId());

        Listing duplicate = ListingFixtures
                .activeListing(seller, product, category, platform, region);

        DataIntegrityViolationException thrown = assertThrows(DataIntegrityViolationException.class,
                () -> listingRepository.saveAndFlush(duplicate));

        ConstraintViolationException cause =
                assertInstanceOf(ConstraintViolationException.class, thrown.getCause());

        assertEquals("uq_listing_offer_fingerprint_not_deleted", cause.getConstraintName());
    }

    @Test
    @WithMockUser(roles = {"SELLER", "ADMIN"})
    void sellerSeesTheirOwnListingsInEveryStatusExceptDeleted() {
        ListingDTO paused = createApprovedListing("WoW 20k Gold!");
        listingService.pauseOwnListing(seller.getId(), paused.id(), "Restocking");
        ListingDTO draft = createDraft("WoW 30k Gold!");
        ListingDTO deleted = createDraft("WoW 40k Gold!");
        listingService.deleteOwnListing(seller.getId(), "Not selling this anymore", deleted.id());
        flushAndClear();

        List<Long> ownIds = listingService.getOwnListings(seller.getId(), PageRequest.of(0, 10))
                .map(ListingDTO::id).getContent();
        assertEquals(2, ownIds.size());
        assertTrue(ownIds.containsAll(List.of(paused.id(), draft.id())));

        ListingDTO found = listingService.getOwnListing(seller.getId(), paused.id());
        assertEquals(ListingStatus.PAUSED, found.status());
        assertEquals("Restocking", found.pauseReason());
        assertNotNull(found.lastSubmittedAt());
    }

    @Test
    @WithMockUser(roles = {"SELLER", "ADMIN"})
    void anotherSellersDraftIsNotVisible() {
        ListingDTO draft = createDraft("WoW 20k Gold!");
        UUID stranger = UUID.randomUUID();

        assertEquals(0, listingService.getOwnListings(stranger, PageRequest.of(0, 10)).getTotalElements());
        assertThrows(ListingNotFoundException.class, () -> listingService.getOwnListing(stranger, draft.id()));
    }

    private ListingDTO createDraft(String title) {
        CreateListingDTO dto = new CreateListingDTO(category.getId(), product.getId(), title, ListingFixtures.DESCRIPTION,
                ListingFixtures.PRICE, ListingFixtures.STOCK, platform.getId(), region.getId(),
                ListingFixtures.LISTING_TYPE);

        return listingService.createDraftListing(dto, seller.getId());
    }

    private ListingDTO createDraft(String title, UUID actingUserId) {
        CreateListingDTO dto = new CreateListingDTO(category.getId(), product.getId(), title, ListingFixtures.DESCRIPTION,
                ListingFixtures.PRICE, ListingFixtures.STOCK, platform.getId(), region.getId(),
                ListingFixtures.LISTING_TYPE);

        return listingService.createDraftListing(dto, actingUserId);
    }

    private ListingDTO createApprovedListing(String title) {
        ListingDTO dto = createDraft(title);
        listingService.submitOwnReview(seller.getId(), dto.id());
        listingService.approveListing(dto.id(), ListingFixtures.ADMIN_ID);

        return dto;
    }

    private UpdateListingDTO title(String title) {
        return new UpdateListingDTO(title, null, null, null, null, null);
    }

    private UpdateListingDTO stock(Long stock) {
        return new UpdateListingDTO(null, null, null, null, null, stock);
    }

    private User saveUser(User user) {
        return userRepository.saveAndFlush(user);
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
