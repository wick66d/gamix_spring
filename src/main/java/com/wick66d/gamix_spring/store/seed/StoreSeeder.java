package com.wick66d.gamix_spring.store.seed;

import com.wick66d.gamix_spring.global_enums.Role;
import com.wick66d.gamix_spring.identity.entities.User;
import com.wick66d.gamix_spring.identity.repository.UserRepository;
import com.wick66d.gamix_spring.seller.SellerProfile;
import com.wick66d.gamix_spring.seller.SellerProfileRepository;
import com.wick66d.gamix_spring.store.category.entities.Category;
import com.wick66d.gamix_spring.store.listing.ListingTextNormalizer;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
import com.wick66d.gamix_spring.store.listing.repositories.ListingRepository;
import com.wick66d.gamix_spring.store.platform.Platform;
import com.wick66d.gamix_spring.store.platform.PlatformRepository;
import com.wick66d.gamix_spring.store.product.ProductRepository;
import com.wick66d.gamix_spring.store.product.entities.Product;
import com.wick66d.gamix_spring.store.region.Region;
import com.wick66d.gamix_spring.store.region.RegionRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.time.Instant;
import java.util.*;

@Component
@ConditionalOnProperty(
        name = "gamix.store.seeding.enabled",
        havingValue = "true"
)
@Transactional
public class StoreSeeder implements CommandLineRunner {
    private static final long RANDOM_SEED = 42L;
    private static final int LISTING_COUNT = 400;

    private static final String UNUSED_PASSWORD_HASH =
            "not-used-keycloak-handles-login";
    private static final Logger log = LoggerFactory.getLogger(StoreSeeder.class);

    private final ProductRepository productRepository;
    private final PlatformRepository platformRepository;
    private final RegionRepository regionRepository;
    private final ObjectMapper objectMapper;
    private final ListingRepository listingRepository;
    private final UserRepository userRepository;
    private final SellerProfileRepository sellerProfileRepository;
    private final Clock clock;
    private final ListingTextNormalizer textNormalizer;

    public StoreSeeder(ProductRepository productRepository, PlatformRepository platformRepository, RegionRepository regionRepository, ObjectMapper objectMapper, ListingRepository listingRepository, UserRepository userRepository, SellerProfileRepository sellerProfileRepository, Clock clock, ListingTextNormalizer textNormalizer) {
        this.productRepository = productRepository;
        this.platformRepository = platformRepository;
        this.regionRepository = regionRepository;
        this.objectMapper = objectMapper;
        this.listingRepository = listingRepository;
        this.userRepository = userRepository;
        this.sellerProfileRepository = sellerProfileRepository;
        this.clock = clock;
        this.textNormalizer = textNormalizer;
    }

    @Override
    public void run(String... args) throws Exception {
        if (productRepository.count() > 0) {
            log.info("Store already contains data, skipping seeding");
            return;
        }

        Instant now = clock.instant();

        List<User> users = seedUsers();
        List<User> sellers = users.stream().filter(user ->
                user.getRole() == Role.SELLER).toList();
        UUID adminId = users.stream()
                .filter(user -> user.getRole() == Role.ADMIN)
                .map(User::getId)
                .findFirst()
                .orElseThrow(() -> new
                        IllegalStateException("users.json must contain at least one ADMIN"));
        if (sellers.isEmpty()) {
            throw new IllegalStateException("users.json must contain at least one SELLER");
        }
        seedVerifiedSellerProfiles(sellers, now);

        List<SeededProduct> catalog = seedCatalog();

        ListingSeedGenerator generator = new ListingSeedGenerator(
                new Random(RANDOM_SEED), textNormalizer, now, adminId
        );
        List<Listing> listings = generator.generate(catalog, sellers,
                LISTING_COUNT);
        listingRepository.saveAll(listings);

        log.info("Seeded {} users ({} sellers), {} products and {} listings",
                users.size(), sellers.size(), catalog.size(), listings.size());
    }

    private List<User> seedUsers() throws Exception {
        List<UserSeedDTO> seeds = read("users.json", new TypeReference<>() {
        });

        List<User> saved = new ArrayList<>();
        for (UserSeedDTO seed : seeds) {
            User user = new User(seed.getId(), seed.getEmail(), seed.getUsername(), UNUSED_PASSWORD_HASH);
            user.setRole(seed.getRole());
            saved.add(userRepository.save(user));
        }

        return saved;
    }

    private void seedVerifiedSellerProfiles(List<User> sellers, Instant now) {
        for (User seller : sellers) {
            SellerProfile profile = new SellerProfile(seller, now);
            profile.submitForReview(now);
            profile.verify(now);
            sellerProfileRepository.save(profile);
        }
    }

    private List<SeededProduct> seedCatalog() throws IOException {
        Map<Long, SeededProduct> bySeedId = new LinkedHashMap<>();

        List<ProductSeedDTO> productSeeds = read("products.json", new TypeReference<>() {
        });
        for (ProductSeedDTO seed : productSeeds) {
            Product product = new Product(seed.getName(), seed.getMarketType(), seed.getKeywords());

            List<Category> categories = new ArrayList<>();
            for (CategorySeedDTO categorySeed : seed.getCategories()) {
                categories.add(product.addCategory(categorySeed.getName(),
                        categorySeed.getCategoryType()));
            }

            productRepository.save(product);
            bySeedId.put(seed.getId(), new SeededProduct(product, categories, new ArrayList<>(), new ArrayList<>()));
        }

        List<PlatformSeedDTO> platformSeeds = read("platforms.json", new TypeReference<>() {
        });
        for (PlatformSeedDTO seed : platformSeeds) {
            SeededProduct owner = productFor(bySeedId, seed.getProductId(),
                    "platform '" + seed.getName() + "'");
            Platform platform = platformRepository.save(new Platform(seed.getName(), owner.product()));
            owner.platforms().add(platform);
        }

        List<RegionSeedDTO> regionSeeds = read("regions.json", new TypeReference<>() {
        });
        for (RegionSeedDTO seed : regionSeeds) {
            SeededProduct owner = productFor(bySeedId, seed.getProductId(),
                    "region '" + seed.getName() + "'");
            Region region = regionRepository.save(new Region(seed.getName(), owner.product()));
            owner.regions().add(region);
        }

        for (SeededProduct entry : bySeedId.values()) {
            if (entry.categories().isEmpty() || entry.platforms().isEmpty() ||
                    entry.regions().isEmpty()) {
                throw new IllegalStateException("Product '" + entry.product().getName() + "' needs at least one category," +
                        "platform and region in the seed files");
            }
        }

        return List.copyOf(bySeedId.values());
    }

    private static SeededProduct productFor(Map<Long, SeededProduct> bySeedId, Long productSeedId, String what) {
        SeededProduct owner = bySeedId.get(productSeedId);
        if (owner == null) {
            throw new IllegalStateException("Seed " + what + " points at unknown product id " + productSeedId);
        }
        return owner;
    }

    private <T> List<T> read(String fileName, TypeReference<List<T>> type) throws IOException {
        try (InputStream input = new ClassPathResource("mock_data/" + fileName).getInputStream()) {
            return objectMapper.readValue(input, type);
        }
    }

}
