package com.wick66d.gamix_spring.store;

import com.wick66d.gamix_spring.search.searchPlatform.SearchPlatform;
import com.wick66d.gamix_spring.search.searchPlatform.SearchPlatformService;
import com.wick66d.gamix_spring.search.searchProduct.service.SearchProductService;
import com.wick66d.gamix_spring.search.searchRegion.SearchRegion;
import com.wick66d.gamix_spring.search.searchRegion.SearchRegionService;
import com.wick66d.gamix_spring.store.category.CategoryService;
import com.wick66d.gamix_spring.store.category.dtos.CategoryDTO;
import com.wick66d.gamix_spring.store.category.dtos.CreateCategoryDTO;
import com.wick66d.gamix_spring.store.category.dtos.UpdateCategoryDTO;
import com.wick66d.gamix_spring.store.platform.CreatePlatformDTO;
import com.wick66d.gamix_spring.store.platform.PlatformDTO;
import com.wick66d.gamix_spring.store.platform.PlatformService;
import com.wick66d.gamix_spring.store.platform.UpdatePlatformDTO;
import com.wick66d.gamix_spring.store.product.ProductService;
import com.wick66d.gamix_spring.store.product.dtos.CreateProductDTO;
import com.wick66d.gamix_spring.store.product.dtos.ProductDTO;
import com.wick66d.gamix_spring.store.product.dtos.UpdateProductDTO;
import com.wick66d.gamix_spring.store.region.CreateRegionDTO;
import com.wick66d.gamix_spring.store.region.RegionDTO;
import com.wick66d.gamix_spring.store.region.RegionService;
import com.wick66d.gamix_spring.store.region.UpdateRegionDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * No @Transactional on purpose: the setup has to commit, so that each update loads its product lazily like in the
 * running app. In one shared transaction the product is already in memory and a broken update would still pass.
 */
@Testcontainers
@ActiveProfiles("test")
@SpringBootTest
class CatalogUpdateIntegrationTest {
    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Autowired
    private ProductService productService;
    @Autowired
    private CategoryService categoryService;
    @Autowired
    private PlatformService platformService;
    @Autowired
    private RegionService regionService;
    @Autowired
    private SearchProductService searchProductService;
    @Autowired
    private SearchPlatformService searchPlatformService;
    @Autowired
    private SearchRegionService searchRegionService;

    private String productName;
    private Long productId;

    @BeforeEach
    void setUp() {
        productName = "Game " + UUID.randomUUID().toString().replace("-", "");   // the search ignores names with a hyphen
        productId = productService.createProduct(new CreateProductDTO(productName, MarketType.INGAME, List.of("tag"))).id();
    }

    @Test
    void renamedPlatformIsSavedAndCopiedToSearch() {
        PlatformDTO platform = platformService.createPlatform(new CreatePlatformDTO(productId, "PC"));

        PlatformDTO renamed = platformService.updatePlatform(platform.id(), new UpdatePlatformDTO("Steam"));

        assertEquals("Steam", renamed.name());
        assertEquals(productName, renamed.productName());
        assertEquals(List.of("Steam"), searchPlatformService.getActivePlatforms(productId).stream().map(SearchPlatform::getName).toList());
    }

    @Test
    void renamedRegionIsSavedAndCopiedToSearch() {
        RegionDTO region = regionService.createRegion(new CreateRegionDTO("EU", productId));

        RegionDTO renamed = regionService.updateRegion(region.id(), new UpdateRegionDTO("Europe"));

        assertEquals("Europe", renamed.name());
        assertEquals(List.of("Europe"), searchRegionService.getActiveRegions(productId).stream().map(SearchRegion::getName).toList());
    }

    @Test
    void renamedCategoryIsSavedAndCopiedToSearch() {
        CategoryDTO category = categoryService.createCategory(new CreateCategoryDTO(productId, "Gold", CategoryType.CURRENCY));

        CategoryDTO renamed = categoryService.updateCategory(category.id(), new UpdateCategoryDTO("Gold coins"));

        assertEquals("Gold coins", renamed.name());
        assertEquals("Gold coins", searchProductService.getCategoriesByProductId(productId, MarketType.INGAME).getFirst().getName());
    }

    @Test
    void updatedProductKeepsItsCategories() {
        categoryService.createCategory(new CreateCategoryDTO(productId, "Gold", CategoryType.CURRENCY));
        String newName = productName + " II";

        ProductDTO updated = productService.updateProduct(productId, new UpdateProductDTO(newName, null));

        assertEquals(newName, updated.name());
        assertEquals(1, updated.categories().size());
        assertEquals(1, searchProductService.getProductsAndCategories(newName, MarketType.INGAME).size());
    }
}
