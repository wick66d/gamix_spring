package com.wick66d.gamix_spring.payment;

import com.wick66d.gamix_spring.global_enums.*;
import com.wick66d.gamix_spring.identity.entities.User;
import com.wick66d.gamix_spring.identity.repository.UserRepository;
import com.wick66d.gamix_spring.order.Order;
import com.wick66d.gamix_spring.order.OrderRepository;
import com.wick66d.gamix_spring.order.OrderResponse;
import com.wick66d.gamix_spring.order.OrderService;
import com.wick66d.gamix_spring.store.category.CategoryRepository;
import com.wick66d.gamix_spring.store.category.entities.Category;
import com.wick66d.gamix_spring.store.listing.ListingRepository;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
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

import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;


@Testcontainers
@SpringBootTest(properties = {"gamix.payment.provider=mock",
        "gamix.store.seeding.enabled=false"}
    )
@Transactional
public class PaymentWorkflowIntegrationTest {
    private static final UUID BUYER_ID = UUID.fromString("10000000-0000-0000-0000-000000000001");
    private static final UUID SELLER_ID = UUID.fromString("20000000-0000-0000-0000-000000000002");

    private Listing listing;
    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private OrderService orderService;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private ListingRepository listingRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private PlatformRepository platformRepository;

    @Autowired
    private RegionRepository regionRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    private void arrangeUsers(){
        User seller = new User(
                SELLER_ID,
                "seller@gamix.test",
                "test-seller",
                "unused-test-password-hash"
        );

        seller.setRole(Role.SELLER);

        User buyer = new User(
                BUYER_ID,
                "buyer@gamix.test",
                "test-buyer",
                "unused-test-password-hash"
        );

        buyer.setRole(Role.CUSTOMER);

        userRepository.save(seller);
        userRepository.save(buyer);
    }

//    helper arrange methods

    private Product arrangeProduct(){
        Product product = new Product("World of Warcraft", MarketType.INGAME,
                List.of("wow", "warcraft"), new ArrayList<>());

        return productRepository.saveAndFlush(product);
    }

    private Category arrangeCategory(Product product){
        Category category = new Category("Gold", CategoryType.CURRENCY,
                product);

        Category savedCategory = categoryRepository.saveAndFlush(category);

        product.getCategories().add(savedCategory);

        return savedCategory;
    }

    private Platform arrangePlatform(Product product){
        Platform platform = new Platform("PC", product);

        return platformRepository.saveAndFlush(platform);
    }

    private Region arrangeRegion(Product product){
        Region region = new Region("EU", product);

        return regionRepository.saveAndFlush(region);
    }

    private Listing arrangeListing(User seller, Product product, Category category, Platform platform, Region region){
        Listing listing = new Listing();
        listing.setTitle("10000 WoW gold");
        listing.setDescription(
                "Integration-test listing"
        );
        listing.setPrice(
                new BigDecimal("10.00")
        );
        listing.setQuantityInStock(10L);
        listing.setMinimumQuantity(1);

        listing.setListingType(
                ListingType.INGAMEMANUALTRADE
        );
        listing.setMarketType(
                MarketType.INGAME
        );
        listing.setStatus(
                ListingStatus.ACTIVE
        );

        listing.setSeller(seller);
        listing.setProduct(product);
        listing.setCategory(category);
        listing.setPlatform(platform);
        listing.setRegion(region);

        return listingRepository.saveAndFlush(listing);
    }

    @BeforeEach
    void setUp(){
        arrangeUsers();

        User seller = userRepository.findById(SELLER_ID).orElseThrow();

        Product product = arrangeProduct();

        Category category = arrangeCategory(product);

        Platform platform = arrangePlatform(product);

        Region region = arrangeRegion(product);

        listing = arrangeListing(seller, product, category, platform, region);
    }

//    Tests
    @Test
    void buyNowThroughCaptureConfirmsOrder(){
        // Arrange: persist seller, product, category,
        // platform, region and active listing.


        // Act 1: orderService.buyNow(...)
        OrderResponse createOrder = orderService.buyNow(BUYER_ID, listing.getId(), 2L);

        // Assert: stock reserved and order pending.

        // Act 2: paymentService.startPayment(...)
        PaymentResponse startedPayment = paymentService.startPayment(createOrder.id(),
                BUYER_ID, UUID.randomUUID());

        // Assert: payment processing.

        // Act 3: paymentService.captureMockPayment(...)

        PaymentResponse capturedPayment = paymentService.captureMockPayment(startedPayment.providerPaymentId(),
                BUYER_ID);

        entityManager.flush();
        entityManager.clear();

        Listing persistedListing = listingRepository.findById(listing.getId()).orElseThrow();

        Order persistedOrder = orderRepository.findById(createOrder.id()).orElseThrow();

        Payment persistedPayment = paymentRepository.findById(capturedPayment.paymentId()).orElseThrow();

        // Assert:
        // payment CAPTURED
        // order CONFIRMED
        // fulfillment AWAITING_SELLER
        // stock not deducted twice

        assertEquals(8L, persistedListing.getQuantityInStock());

        assertEquals(PaymentStatus.CAPTURED, persistedPayment.getStatus());
        assertEquals(PaymentStatus.CAPTURED, persistedOrder.getPaymentStatus());

        assertEquals(OrderStatus.CONFIRMED, persistedOrder.getOrderStatus());
        assertEquals(FulfillmentState.AWAITING_SELLER, persistedOrder.getFulfillmentStatus());
    }
}
