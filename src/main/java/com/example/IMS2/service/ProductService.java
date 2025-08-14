package com.example.IMS2.service;

import com.example.IMS2.dto.CreateProductRequest;
import com.example.IMS2.dto.ProductDto;
import com.example.IMS2.dto.ProductImageDto;
import com.example.IMS2.dto.UpdateProductRequest;
import com.example.IMS2.entity.Product;
import com.example.IMS2.repository.ProductRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final Path uploadDir;

    public ProductService(ProductRepository productRepository, @Value("${app.upload.dir}") String uploadDir) throws IOException {
        this.productRepository = productRepository;
        this.uploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(this.uploadDir);
    }

    public ProductDto toDto(Product p) {
        return ProductDto.builder()
                .id(p.getId())
                .sku(p.getSku())
                .name(p.getName())
                .description(p.getDescription())
                .category(p.getCategory())
                .price(p.getPrice())
                .stockQuantity(p.getStockQuantity())
                .imageUrl(p.getImageUrl())
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .build();
    }

    public Page<ProductDto> list(String q, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());
        Page<Product> pageRes;
        if (q == null || q.isBlank()) {
            pageRes = productRepository.findAll(pageable);
        } else {
            pageRes = productRepository.findByNameContainingIgnoreCaseOrSkuContainingIgnoreCase(q, q, pageable);
        }
        return pageRes.map(this::toDto);
    }

    public ProductDto get(Long id) {
        Product p = productRepository.findById(id).orElseThrow(() -> new RuntimeException("Product not found"));
        return toDto(p);
    }

    public ProductDto create(CreateProductRequest req) {
        if(productRepository.existsBySku(req.getSku())){
            throw new RuntimeException("SKU already exists");
        }
        Product p = Product.builder()
                .sku(req.getSku())
                .name(req.getName())
                .description(req.getDescription())
                .category(req.getCategory())
                .price(req.getPrice())
                .stockQuantity(req.getStockQuantity())
                .build();
        Product saved = productRepository.save(p);
        return toDto(saved);
    }

    @Transactional
    public ProductDto update(Long id, UpdateProductRequest req) {
        Product p = productRepository.findById(id).orElseThrow(() -> new RuntimeException("Product not found"));
        p.setName(req.getName());
        p.setDescription(req.getDescription());
        p.setCategory(req.getCategory());
        p.setPrice(req.getPrice());
        p.setStockQuantity(req.getStockQuantity());
        Product updated = productRepository.save(p);
        return toDto(updated);
    }

    public void delete(Long id) {
        if(!productRepository.existsById(id)) throw new RuntimeException("Product not found");
        productRepository.deleteById(id);
    }

    // save image to local folder and update product.imageUrl
    @Transactional
    public ProductDto uploadImage(Long productId, MultipartFile file) throws IOException {
        Product p = productRepository.findById(productId).orElseThrow(() -> new RuntimeException("Product not found"));
        String ext = "";

        String original = file.getOriginalFilename();
        if (original != null && original.contains(".")) {
            ext = original.substring(original.lastIndexOf("."));
        }
        String filename = UUID.randomUUID().toString() + ext;
        Path target = this.uploadDir.resolve(filename);
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        }
        // store relative URL (frontend can use /uploads/{filename} if you expose static folder)
        p.setImageUrl("/uploads/" + filename);
        Product saved = productRepository.save(p);
        return toDto(saved);
    }

    // optional helper to compute stock value
    public BigDecimal computeStockValue(Long productId) {
        Product p = productRepository.findById(productId).orElseThrow(() -> new RuntimeException("Product not found"));
        return p.getPrice().multiply(BigDecimal.valueOf(p.getStockQuantity()));
    }


    public ProductImageDto updateImageUrl(Long id, String imageUrl) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found with id: " + id));

        product.setImageUrl(imageUrl);
        product.setUpdatedAt(LocalDateTime.now());

        Product savedProduct = productRepository.save(product);

        return ProductImageDto.builder()
                .id(savedProduct.getId())
                .sku(savedProduct.getSku())
                .name(savedProduct.getName())
                .imageUrl(savedProduct.getImageUrl())
                .build();
    }
}

