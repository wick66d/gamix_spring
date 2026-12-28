package com.wick66d.gamix_spring.store.product;

import com.wick66d.gamix_spring.store.product.dtos.CreateProductDTO;
import com.wick66d.gamix_spring.store.product.dtos.ProductDTO;
import com.wick66d.gamix_spring.store.product.dtos.UpdateProductDTO;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/products")
public class ProductController {
    private final ProductService productService;

    public ProductController(ProductService service) {
        this.productService = service;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping()
    public ResponseEntity<ProductDTO> createProduct(@Valid @RequestBody CreateProductDTO dto) {
        return ResponseEntity.ok(this.productService.createProduct(dto));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}")
    public ResponseEntity<ProductDTO> updateProduct(@Valid @RequestBody UpdateProductDTO dto, @PathVariable Long id) {
        return ResponseEntity.ok(this.productService.updateProduct(id, dto));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/delete/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        this.productService.deleteProduct(id);

        return ResponseEntity.noContent().build();
    }


}
