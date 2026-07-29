package com.wick66d.gamix_spring.store.product;

import com.wick66d.gamix_spring.store.product.dtos.CreateProductDTO;
import com.wick66d.gamix_spring.store.product.dtos.ProductDTO;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/products")
public class ProductController {
    private final ProductService productService;
    public ProductController(ProductService service) {
        this.productService = service;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/create-product")
    public ResponseEntity<ProductDTO> createProduct(@RequestBody CreateProductDTO dto){
        return ResponseEntity.ok(this.productService.createProduct(dto));
    }

}
