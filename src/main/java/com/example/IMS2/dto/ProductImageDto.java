package com.example.IMS2.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductImageDto {
    private Long id;
    private String sku;
    private String name;
    private String imageUrl;
}
