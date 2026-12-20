package com.hyperion.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;

public class AdminProductForm {

    @NotBlank(message = "{validation.admin.product.name.required}")
    @Size(max = 150, message = "{validation.admin.product.name.size}")
    private String name;

    @NotBlank(message = "{validation.admin.product.reference.required}")
    @Size(max = 100, message = "{validation.admin.product.reference.size}")
    private String reference;

    @NotBlank(message = "{validation.admin.product.manufacturer.required}")
    @Size(max = 100, message = "{validation.admin.product.manufacturer.size}")
    private String manufacturer;

    @NotNull(message = "{validation.admin.product.category.required}")
    private Long categoryId;

    @NotNull(message = "{validation.admin.product.price.required}")
    @DecimalMin(
            value = "0.0",
            inclusive = true,
            message = "{validation.admin.product.price.min}"
    )
    private BigDecimal price;

    @NotNull(message = "{validation.admin.product.stock.required}")
    @Min(
            value = 0,
            message = "{validation.admin.product.stock.min}"
    )
    private Integer stock;

    @NotBlank(message = "{validation.admin.product.description.required}")
    @Size(max = 1000, message = "{validation.admin.product.description.size}")
    private String description;

    private MultipartFile image;


    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public String getManufacturer() {
        return manufacturer;
    }

    public void setManufacturer(String manufacturer) {
        this.manufacturer = manufacturer;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public MultipartFile getImage() {
        return image;
    }

    public void setImage(MultipartFile image) {
        this.image = image;
    }
}