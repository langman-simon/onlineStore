package com.hyperion.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class ProductForm {

    @NotBlank(message = "{validation.product.name.required}")
    @Size(max = 150, message = "{validation.product.name.size}")
    private String name;

    @NotBlank(message = "{validation.product.description.required}")
    @Size(max = 1000, message = "{validation.product.description.size}")
    private String description;

    @NotNull(message = "{validation.product.price.required}")
    @DecimalMin(value = "0.00", message = "{validation.product.price.min}")
    @Digits(integer = 8, fraction = 2, message = "{validation.product.price.digits}")
    private BigDecimal price;

    @NotNull(message = "{validation.product.stock.required}")
    @Min(value = 0, message = "{validation.product.stock.min}")
    private Integer stock;

    @NotBlank(message = "{validation.product.reference.required}")
    @Size(max = 100, message = "{validation.product.reference.size}")
    private String reference;

    @NotBlank(message = "{validation.product.manufacturer.required}")
    @Size(max = 100, message = "{validation.product.manufacturer.size}")
    private String manufacturer;

    @NotNull(message = "{validation.product.category.required}")
    private Long categoryId;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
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
}