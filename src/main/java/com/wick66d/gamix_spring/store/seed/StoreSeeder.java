package com.wick66d.gamix_spring.store.seed;

import com.wick66d.gamix_spring.identity.UserDirectory;
import com.wick66d.gamix_spring.identity.entities.User;
import com.wick66d.gamix_spring.seller.SellerProfile;
import com.wick66d.gamix_spring.seller.SellerProfileRepository;
import com.wick66d.gamix_spring.store.MinimumPricePolicy;
import com.wick66d.gamix_spring.store.category.entities.Category;
import com.wick66d.gamix_spring.store.listing.ListingTextNormalizer;
import com.wick66d.gamix_spring.store.listing.delivery.DeliveryCodeRepository;
import com.wick66d.gamix_spring.store.listing.delivery.DeliverySecretCipher;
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
    private static final Logger log = LoggerFactory.getLogger(StoreSeeder.class);

    private final ProductRepository productRepository;
    private final PlatformRepository platformRepository;
    private final RegionRepository regionRepository;
    private final ObjectMapper objectMapper;
    private final ListingRepository listingRepository;
    private final UserDirectory userDirectory;
    private final SellerProfileRepository sellerProfileRepository;
    private final DeliverySecretCipher cipher;
    private final DeliveryCodeRepository deliveryCodeRepository;
    private final Clock clock;
    private final ListingTextNormalizer textNormalizer;
    private final MinimumPricePolicy minimumPricePolicy;

    public StoreSeeder(ProductRepository productRepository, PlatformRepository platformRepository, RegionRepository regionRepository, ObjectMapper objectMapper, ListingRepository listingRepository, UserDirectory userDirectory, SellerProfileRepository sellerProfileRepository, DeliverySecretCipher cipher, DeliveryCodeRepository deliveryCodeRepository, Clock clock, ListingTextNormalizer textNormalizer, MinimumPricePolicy minimumPricePolicy) {
        this.productRepository = productRepository;
        this.platformRepository = platformRepository;
        this.regionRepository = regionRepository;
        this.objectMapper = objectMapper;
        this.listingRepository = listingRepository;
        this.userDirectory = userDirectory;
        this.sellerProfileRepository = sellerProfileRepository;
        this.cipher = cipher;
        this.deliveryCodeRepository = deliveryCodeRepository;
        this.clock = clock;
        this.textNormalizer = textNormalizer;
        this.minimumPricePolicy = minimumPricePolicy;
    }

    @Override
    public void run(String... args) throws Exception {
        if (productRepository.count() > 0) {
            log.info("Store already contains data, skipping seeding");
            return;
        }

        Instant now = clock.instant();

        Map<Role, List<User>> byRole = seedUsers();
        int size = byRole.values().stream().mapToInt(List::size).sum();
        List<User> sellers = byRole.get(Role.SELLER);
        UUID adminId = byRole.get(Role.ADMIN).getFirst().getId();
        seedVerifiedSellerProfiles(sellers, now);

        List<SeededProduct> catalog = seedCatalog();

        ListingSeedGenerator generator = new ListingSeedGenerator(
                new Random(RANDOM_SEED), textNormalizer, cipher, minimumPricePolicy, now, adminId
        );
        ListingSeedGenerator.GeneratedListings generated = generator.generate(catalog, sellers,
                LISTING_COUNT);

        listingRepository.saveAll(generated.listings());
        deliveryCodeRepository.saveAll(generated.deliveredCodes());

        log.info("Seeded {} users ({} sellers), {} products and {} listings and {} delivery codes",
                size, sellers.size(), catalog.size(), generated.listings().size(), generated.deliveredCodes().size());
    }

    private Map<Role, List<User>> seedUsers() throws Exception {
        List<UserSeedDTO> seeds = read("users.json", new TypeReference<>() {
        });

        Map<Role, List<User>> saved = new EnumMap<>(Role.class);
        for (UserSeedDTO seed : seeds) {
            User user = new User(seed.getId(), seed.getEmail(), seed.getUsername());
            User savedUser = userDirectory.register(seed.getId(), seed.getEmail(), seed.getUsername());
            saved.computeIfAbsent(seed.getRole(), key -> new ArrayList<User>()).add(savedUser);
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
