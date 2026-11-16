package com.wick66d.gamix_spring.store.listing;

import com.wick66d.gamix_spring.identity.entities.User;
import com.wick66d.gamix_spring.store.CategoryType;
import com.wick66d.gamix_spring.store.ListingType;
import com.wick66d.gamix_spring.store.MarketType;
import com.wick66d.gamix_spring.store.category.entities.Category;
import com.wick66d.gamix_spring.store.listing.entities.DraftListingDetails;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
import com.wick66d.gamix_spring.store.platform.Platform;
import com.wick66d.gamix_spring.store.product.entities.Product;
import com.wick66d.gamix_spring.store.region.Region;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class ListingFixtures {
    public static final UUID SELLER_ID = UUID.fromString("10000000-0000-0000-0000-000000000001");
    public static final UUID ADMIN_ID = UUID.fromString("20000000-0000-0000-0000-000000000002");
    public static final UUID CUSTOMER_ID = UUID.fromString("90000009-0000-0000-0000-900000000009");
    public static final Long LISTING_ID = 1L;

    private static final Instant CREATED_AT =
            Instant.parse("2026-08-30T09:00:00Z");
    private static final Instant SUBMITTED_AT =
            Instant.parse("2026-08-30T10:00:00Z");
    private static final Instant APPROVED_AT =
            Instant.parse("2026-08-30T11:00:00Z");

    public static final String TITLE = "10000 WoW gold";
    public static final String DESCRIPTION = "Test listing description";
    public static final BigDecimal PRICE = new BigDecimal("10.00");
    public static final long STOCK = 10L;
    public static final ListingType LISTING_TYPE = ListingType.INGAMEMANUALTRADE;

    private static final ListingTextNormalizer NORMALIZER = new ListingTextNormalizer();

    private ListingFixtures() {

    }

    public static User seller() {
        return new User(SELLER_ID, "seller@gamix.test",
                "test-seller");
    }

    public static Product product() {
        return new Product("World of Warcraft", MarketType.INGAME, List.of("wow", "warcraft"));
    }

    public static Category category(Product product) {

        return product.addCategory("Gold", CategoryType.CURRENCY);
    }

    public static Platform platform(Product product) {
        return new Platform("PC", product);
    }

    public static Region region(Product product) {
        return new Region("EU", product);
    }

//    Unit tests

    public static Listing draftListing() {
        return inMemoryDraft(STOCK, PRICE);
    }

    public static Listing pendingReviewListing() {
        return submit(draftListing());
    }

    public static Listing activeListing() {
        return activeListing(STOCK, PRICE);
    }


    public static Listing activeListing(long stock, BigDecimal price) {
        return approve(submit(inMemoryDraft(stock, price)));
    }

    //  Integration tests
    public static Listing activeListing(User seller, Product product, Category category,
                                        Platform platform, Region region) {
        return approve(submit(newDraft(STOCK, PRICE, seller, product, category, platform, region)));
    }


    //    INTERNAL METHODS

    public static Listing autoDeliveryDraft(User seller, Product product, Category category,
                                            Platform platform, Region region) {
        ListingTextNormalizer.NormalizedText title = NORMALIZER.normalizeTitle(TITLE);
        DraftListingDetails details = new DraftListingDetails(title.displayValue(), title.comparisonKey(),
                DESCRIPTION, PRICE, null, ListingType.AUTODELIVERY);   // stock comes from uploaded codes
        return Listing.createDraft(details, seller, product, category, platform, region, CREATED_AT);
    }

    public static Listing submitAndApprove(Listing listing) {
        return approve(submit(listing));
    }
    
    private static Listing inMemoryDraft(long stock, BigDecimal price) {
        Product product = product();

        Listing listing = newDraft(stock, price, seller(), product,
                category(product), platform(product), region(product));

        ReflectionTestUtils.setField(listing, "id", LISTING_ID);
        return listing;
    }

    public static Listing draftListing(User seller, Product product, Category category,
                                       Platform platform, Region region) {
        return newDraft(STOCK, PRICE, seller, product, category, platform, region);
    }

    private static Listing newDraft(long stock, BigDecimal price, User seller, Product product,
                                    Category category, Platform platform, Region region) {
        ListingTextNormalizer.NormalizedText title = NORMALIZER.normalizeTitle(TITLE);

        DraftListingDetails listingDetails = new DraftListingDetails(
                title.displayValue(),
                title.comparisonKey(),
                DESCRIPTION,
                price,
                stock,
                LISTING_TYPE
        );

        return Listing.createDraft(listingDetails, seller, product,
                category, platform, region, CREATED_AT);
    }

    private static Listing submit(Listing listing) {
        listing.submitForReview(SUBMITTED_AT, SUBMITTED_AT);
        return listing;
    }

    private static Listing approve(Listing listing) {
        listing.approve(ADMIN_ID, APPROVED_AT, SUBMITTED_AT);
        return listing;
    }


}
