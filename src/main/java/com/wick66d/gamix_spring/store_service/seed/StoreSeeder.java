package com.wick66d.gamix_spring.store_service.seed;

import com.wick66d.gamix_spring.identity_service.entities.User;
import com.wick66d.gamix_spring.identity_service.repository.UserRepository;
import com.wick66d.gamix_spring.store_service.category.CategoryRepository;
import com.wick66d.gamix_spring.store_service.category.entities.Category;
import com.wick66d.gamix_spring.store_service.listing.ListingRepository;
import com.wick66d.gamix_spring.store_service.listing.entities.Listing;
import com.wick66d.gamix_spring.store_service.platform.Platform;
import com.wick66d.gamix_spring.store_service.platform.PlatformRepository;
import com.wick66d.gamix_spring.store_service.product.ProductRepository;
import com.wick66d.gamix_spring.store_service.product.entities.Product;
import com.wick66d.gamix_spring.store_service.region.Region;
import com.wick66d.gamix_spring.store_service.region.RegionRepository;
import jakarta.transaction.Transactional;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;


import java.io.InputStream;
import java.util.List;
import java.util.UUID;

@Component
@Transactional
public class StoreSeeder implements CommandLineRunner {
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final PlatformRepository platformRepository;
    private final RegionRepository regionRepository;
    private final ObjectMapper objectMapper;
    private final ListingRepository listingRepository;
    private final UserRepository userRepository;

    public StoreSeeder(ProductRepository productRepository, CategoryRepository categoryRepository, PlatformRepository platformRepository, RegionRepository regionRepository, ObjectMapper objectMapper, ListingRepository listingRepository, UserRepository userRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.platformRepository = platformRepository;
        this.regionRepository = regionRepository;
        this.objectMapper = objectMapper;
        this.listingRepository = listingRepository;
        this.userRepository = userRepository;
    }

    @Override
    public void run(String... args) throws Exception {
        if (productRepository.count() > 0) {
            return;
        }
        seedUsers();
        seedProducts();
        seedPlatforms();
        seedRegions();
        seedListings();
    }

    private void seedProducts() throws Exception{
        InputStream inputStream = new ClassPathResource("mock_data/products.json").getInputStream();

        List<ProductSeedDTO> products = objectMapper.readValue(inputStream, new TypeReference<>() {
        });

        for(ProductSeedDTO dto : products){
            Product product = new Product();
            product.setId(dto.getId());
            product.setName(dto.getName());
            product.setMarketType(dto.getMarketType());
            product.setKeywords(dto.getKeywords());
            List<Category> categories = dto.getCategories()
                    .stream().map(categorySeedDTO -> {
                        Category category = new Category();
                        category.setId(categorySeedDTO.getId());
                        category.setName(categorySeedDTO.getName());
                        category.setCategoryType(categorySeedDTO.getCategoryType());
                        category.setProduct(product);

                        return category;
                    }).toList();
            product.setCategories(categories);
            productRepository.save(product);
        }
    }


    private void seedPlatforms() throws Exception{
        InputStream inputStream = new ClassPathResource("mock_data/platforms.json").getInputStream();

        List<PlatformSeedDTO> platforms = objectMapper.readValue(inputStream, new TypeReference<>() {
        });

        for(PlatformSeedDTO dto : platforms){
            Platform platform = new Platform();
            platform.setId(dto.getId());
            platform.setName(dto.getName());
            platform.setProduct(productRepository.findById(dto.getProductId()).orElseThrow());
            platformRepository.save(platform);
        }
    }

    private void seedRegions() throws Exception{
        InputStream inputStream = new ClassPathResource("mock_data/regions.json").getInputStream();

        List<RegionSeedDTO> regions = objectMapper.readValue(inputStream, new TypeReference<>() {
        });

        for(RegionSeedDTO dto : regions){
            Region region = new Region();
            region.setId(dto.getId());
            region.setName(dto.getName());
            region.setProduct(productRepository.findById(dto.getProductId()).orElseThrow());
            regionRepository.save(region);
        }
    }

    private void seedUsers() throws Exception{
        InputStream inputStream = new ClassPathResource("mock_data/users.json").getInputStream();

        List<UserSeedDTO> users = objectMapper.readValue(inputStream, new TypeReference<>() {});

        for(UserSeedDTO dto : users){
            User user = new User();
            user.setId(dto.getId());
            user.setEmail(dto.getEmail());
            user.setUsername(dto.getUsername());
            user.setPasswordHash(dto.getPasswordHash());
            user.setRole(dto.getRole());

            userRepository.save(user);
        }
    }

    private void seedListings() throws Exception{
        InputStream inputStream = new ClassPathResource("mock_data/listings.json").getInputStream();

        List<ListingSeedDTO> listings = objectMapper.readValue(inputStream, new TypeReference<>() {
        });

        for (ListingSeedDTO dto : listings) {
            Product product = productRepository.findById(dto.getProductId()).orElseThrow();
            Category category = categoryRepository.findById(dto.getCategoryId()).orElseThrow();
            Platform platform = platformRepository.findById(dto.getPlatformId()).orElseThrow();
            Region region = regionRepository.findById(dto.getRegionId()).orElseThrow();

            User seller = userRepository.findById(dto.getSellerId()).orElseThrow();
            Listing listing = new Listing();
            listing.setTitle(dto.getTitle());
            listing.setDescription(dto.getDescription());
            listing.setPrice(dto.getPrice());
            listing.setQuantityInStock(dto.getQuantityInStock());
            listing.setListingType(dto.getListingType());
            listing.setMarketType(dto.getMarketType());

            listing.setProduct(product);
            listing.setCategory(category);
            listing.setPlatform(platform);
            listing.setRegion(region);
            listing.setSeller(seller);

            listingRepository.save(listing);
        }
    }


}
