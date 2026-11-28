package com.wick66d.gamix_spring.store.seed;

import com.wick66d.gamix_spring.identity.entities.User;
import com.wick66d.gamix_spring.shared.Currency;
import com.wick66d.gamix_spring.store.*;
import com.wick66d.gamix_spring.store.category.entities.Category;
import com.wick66d.gamix_spring.store.listing.ListingTextNormalizer;
import com.wick66d.gamix_spring.store.listing.delivery.DeliveryCode;
import com.wick66d.gamix_spring.store.listing.delivery.DeliverySecretCipher;
import com.wick66d.gamix_spring.store.listing.entities.DraftListingDetails;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
import com.wick66d.gamix_spring.store.platform.Platform;
import com.wick66d.gamix_spring.store.product.entities.Product;
import com.wick66d.gamix_spring.store.region.Region;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

final class ListingSeedGenerator {
    private static final int MAX_ATTEMPTS_PER_LISTING = 20;
    private static final Map<CategoryType, List<String>> TITLE_TEMPLATES = Map.of(
            CategoryType.CURRENCY, List.of(
                    "{n}k {game} {category} - {perk}",
                    "Cheap {game} {category} {n}k",
                    "{game} {category} x{n}k | {perk}"),
            CategoryType.ACCOUNT, List.of(
                    "Level {n} {game} account - {perk}",
                    "{game} account with {n}+ hours | {perk}",
                    "Ranked-ready {game} account #{n}"),
            CategoryType.ITEMS, List.of(
                    "{game} {category} bundle x{n} - {perk}",
                    "Rare {game} {category} drop #{n}",
                    "{n}x {game} {category} | {perk}"),
            CategoryType.SERVICE, List.of(
                    "{game} {category} in {n}h - {perk}",
                    "Pro {game} {category} service #{n}",
                    "{game} {category} | {perk} | slot {n}"),
            CategoryType.TOPUPS, List.of(
                    "{n} EUR {game} {category} - {perk}",
                    "{game} {category} {n} EUR | {perk}"));

    private static final List<String> DEFAULT_TITLE_TEMPLATES = List.of(
            "{game} {category} - {n} month access",
            "{game} {category} key #{n} | {perk}");

    private static final List<String> PERKS = List.of(
            "Instant delivery", "Fast delivery", "Online 24/7", "Best price", "Trusted seller", "Safe trade");

    private static final List<String> INTROS = List.of(
            "Hand-farmed, no bots or exploits.",
            "Stock is ready and waiting.",
            "Selling since 2019 with hundreds of happy buyers.",
            "Legit source, completely safe for your account.");

    private static final List<String> MANUAL_DELIVERY = List.of(
            "Delivered in-game within 15 minutes after payment.",
            "I trade in-game, usually within 30 minutes.",
            "Face-to-face trade, online most evenings (CET).");

    private static final List<String> AUTO_DELIVERY = List.of(
            "Delivered automatically right after payment.",
            "You receive the details instantly, any time of day.");

    private static final List<String> CLOSERS = List.of(
            "Message me if you need a custom amount.",
            "Full refund if I can't deliver.",
            "Discounts for repeat buyers.",
            "Check my other listings for more offers.");

    private static final List<String> REJECTION_REASONS = List.of(
            "Title is misleading", "Description is missing delivery details", "Price looks like a typo");

    private static final List<String> PAUSE_REASONS = List.of(
            "Restocking", "Away for a few days", "Too many open orders");

    record GeneratedListings(List<Listing> listings, List<DeliveryCode> deliveredCodes) {
    }

    private static final int MAX_SEED_CODES = 20;

    private final Random random;
    private final ListingTextNormalizer normalizer;
    private final DeliverySecretCipher cipher;
    private final Instant now;
    private final UUID adminId;
    private final MinimumPricePolicy minimumPricePolicy;

    private final Set<String> usedFingerprints = new HashSet<>();

    private final List<DeliveryCode> deliveryCodes = new ArrayList<>();
    private int codeSequence;

    ListingSeedGenerator(Random random, ListingTextNormalizer normalizer, DeliverySecretCipher cipher, MinimumPricePolicy minimumPricePolicy, Instant now, UUID adminId) {
        this.random = random;
        this.normalizer = normalizer;
        this.cipher = cipher;
        this.minimumPricePolicy = minimumPricePolicy;
        this.now = now;
        this.adminId = adminId;
    }

    GeneratedListings generate(List<SeededProduct> catalog,
                               List<User> sellers, int count) {
        List<Listing> listings = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            nextUniqueListing(catalog, sellers).ifPresent(listings::add);
        }
        return new GeneratedListings(listings, List.copyOf(deliveryCodes));
    }

    private Optional<Listing> nextUniqueListing(List<SeededProduct> catalog,
                                                List<User> sellers) {
        for (int attempt = 0; attempt < MAX_ATTEMPTS_PER_LISTING; attempt++) {
            SeededProduct entry = pick(catalog);
            Product product = entry.product();
            Category category = pick(entry.categories());
            Platform platform = pick(entry.platforms());
            Region region = pick(entry.regions());
            User seller = pick(sellers);

            ListingTextNormalizer.NormalizedText title = normalizer.normalizeTitle(title(product, category));

            String fingerprint = seller.getId() + "|" + product.getId() + "|" +
                    category.getId() + "|" + platform.getId() + "|" + region.getId() + "|" + title.comparisonKey();

            if (!usedFingerprints.add(fingerprint)) {
                continue;
            }

            CategoryType type = category.getCategoryType();
            ListingType listingType = listingType(type);
            Long stock = listingType == ListingType.AUTODELIVERY ? null : manualStock(type);

            DraftListingDetails details = new DraftListingDetails(title.displayValue(), title.comparisonKey(), description(listingType),
                    price(type), Currency.EUR, stock, listingType);

            Instant createdAt = now.minus(between(4, 90), ChronoUnit.DAYS)
                    .minusSeconds(random.nextInt(86_400));

            Listing listing = Listing.createDraft(details, minimumPricePolicy, seller, product, category, platform, region, createdAt);

            if (listingType == ListingType.AUTODELIVERY) {
                uploadFakeCodes(listing, type, createdAt);
            }

            moveToRandomStatus(listing, seller, createdAt);

            return Optional.of(listing);
        }
        return Optional.empty();
    }

    private void moveToRandomStatus(Listing listing, User seller, Instant createdAt) {
        Instant submittedAt = createdAt.plus(between(5, 120), ChronoUnit.MINUTES);
        Instant reviewedAt = submittedAt.plus(between(1, 48), ChronoUnit.HOURS);
        Instant changedAt = reviewedAt.plus(between(1, 24), ChronoUnit.HOURS);

        int roll = random.nextInt(100);

        if (roll < 6) {
            return; //6% - draft
        }
        listing.submitForReview(submittedAt, submittedAt);
        if (roll < 16) {
            return; //10% - pending review
        }
        if (roll < 20) {
            listing.reject(adminId, reviewedAt, pick(REJECTION_REASONS), reviewedAt);
            return; //4% - rejected
        }
        listing.approve(adminId, reviewedAt, reviewedAt);
        if (roll < 25) {
            //5% - paused
            if (random.nextInt(100) < 80) {
                listing.pause(PauseSource.SELLER, seller.getId(), pick(PAUSE_REASONS), changedAt);
            } else {
                listing.pause(PauseSource.ADMIN, adminId, "Under investigation", changedAt);
            }
        } else if (roll < 28) {
            //3% - deleted
            listing.markDeleted(DeleteSource.SELLER, seller.getId(), "No longer selling this", changedAt);
        }
        //Remaining 72% stay active
    }

    private String title(Product product, Category category) {
        CategoryType type = category.getCategoryType();
        String template = pick(TITLE_TEMPLATES.getOrDefault(type, DEFAULT_TITLE_TEMPLATES));

        return template
                .replace("{game}", product.getName())
                .replace("{category}", category.getName())
                .replace("{n}", String.valueOf(number(type)))
                .replace("{perk}", pick(PERKS));
    }

    private int number(CategoryType type) {
        return switch (type) {
            case CURRENCY -> pick(List.of(10, 25, 50, 100, 250, 500, 1000));
            case TOPUPS -> pick(List.of(5, 10, 20, 50, 100));
            case ACCOUNT -> between(10, 80);
            default -> between(1, 48);
        };
    }

    private String description(ListingType listingType) {
        List<String> delivery = listingType ==
                ListingType.AUTODELIVERY ? AUTO_DELIVERY : MANUAL_DELIVERY;

        return pick(INTROS) + " " + pick(delivery) + " " + pick(CLOSERS);
    }

    private BigDecimal price(CategoryType type) {
        return switch (type) {
            case CURRENCY -> euros(2, 120);
            case ITEMS -> euros(1, 300);
            case ACCOUNT -> euros(15, 450);
            case SERVICE -> euros(10, 250);
            case TOPUPS, GIFTCARDS -> euros(5, 100);
            default -> euros(5, 80);
        };
    }

    private long manualStock(CategoryType type) {
        return type == CategoryType.ACCOUNT ? 1 : between(1, 50);
    }

    private void uploadFakeCodes(Listing listing, CategoryType type, Instant uploadedAt) {
        int count = type == CategoryType.ACCOUNT ? 1 : between(1, MAX_SEED_CODES);
        for (int i = 0; i < count; i++) {
            String code = fakeCode();
            deliveryCodes.add(DeliveryCode.upload(listing, code, cipher.fingerprint(code), uploadedAt));
        }
        listing.addDeliveryStock(count, uploadedAt);
    }

    private String fakeCode() {
        codeSequence++;
        return "SEED-%06d-%04X".formatted(codeSequence, random.nextInt(0x10000));
    }

    private BigDecimal euros(int min, int max) {
        return BigDecimal.valueOf(between(min * 100, max * 100), 2);
    }

    private ListingType listingType(CategoryType type) {
        return switch (type) {
            case CURRENCY, ITEMS, SERVICE, ACCOUNT -> ListingType.INGAMEMANUALTRADE;
            default -> ListingType.AUTODELIVERY;
        };
    }

    private <T> T pick(List<T> options) {
        return options.get(random.nextInt(options.size()));
    }

    private int between(int min, int max) {
        return min + random.nextInt(max - min + 1);
    }

}
