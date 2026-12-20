package com.hyperion.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

public class PromotionForm {

    @NotBlank(message = "{validation.promotion.title.required}")
    @Size(max = 150, message = "{validation.promotion.title.size}")
    private String title;

    @Size(max = 1000, message = "{validation.promotion.description.size}")
    private String description;

    @DecimalMin(value = "0", message = "{validation.promotion.discount.range}")
    @DecimalMax(value = "100", message = "{validation.promotion.discount.range}")
    private BigDecimal discountPercentage;

    private boolean freeDelivery;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;

    private Long targetCategoryId;

    private Long targetProductId;

    private boolean active;

    @AssertTrue(message = "{validation.promotion.dateOrder}")
    public boolean isDateOrderValid() {
        return startDate == null
                || endDate == null
                || !startDate.isAfter(endDate);
    }

    @AssertTrue(message = "{validation.promotion.singleTarget}")
    public boolean isSingleTarget() {
        return targetCategoryId == null || targetProductId == null;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getDiscountPercentage() {
        return discountPercentage;
    }

    public void setDiscountPercentage(BigDecimal discountPercentage) {
        this.discountPercentage = discountPercentage;
    }

    public boolean isFreeDelivery() {
        return freeDelivery;
    }

    public void setFreeDelivery(boolean freeDelivery) {
        this.freeDelivery = freeDelivery;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public Long getTargetCategoryId() {
        return targetCategoryId;
    }

    public void setTargetCategoryId(Long targetCategoryId) {
        this.targetCategoryId = targetCategoryId;
    }

    public Long getTargetProductId() {
        return targetProductId;
    }

    public void setTargetProductId(Long targetProductId) {
        this.targetProductId = targetProductId;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
