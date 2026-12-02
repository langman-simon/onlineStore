package com.hyperion.controller;

import com.hyperion.model.Category;
import com.hyperion.model.Promotion;
import com.hyperion.model.Product;
import com.hyperion.service.CatalogueService;
import com.hyperion.service.GlobalBannerServiceImpl;
import com.hyperion.service.ImageStorageServiceImpl;
import com.hyperion.service.PromotionService;
import jakarta.servlet.http.HttpSession;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import com.hyperion.dto.AdminProductForm;
import jakarta.validation.Valid;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Optional;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final CatalogueService catalogueService;
    private final ImageStorageServiceImpl imageStorageService;
    private final PromotionService promotionService;
    private final GlobalBannerServiceImpl globalBannerService;

    public AdminController(
            CatalogueService catalogueService,
            ImageStorageServiceImpl imageStorageService,
            PromotionService promotionService,
            GlobalBannerServiceImpl globalBannerService
    ) {
        this.catalogueService = catalogueService;
        this.imageStorageService = imageStorageService;
        this.promotionService = promotionService;
        this.globalBannerService = globalBannerService;
    }

    @GetMapping
    public String catalogue(
            @RequestParam(required = false) Long categoryId,
            Model model
    ) {
        model.addAttribute("products", catalogueService.findProducts(categoryId));
        model.addAttribute("categories", catalogueService.findAllCategories());
        model.addAttribute("selectedCategoryId", categoryId);
        model.addAttribute("promotions", promotionService.findAll());
        model.addAttribute("productForm", new AdminProductForm());
        model.addAttribute("titleKey", "page.admin");

        return "admin/admin";
    }


    @PostMapping("/products/add")
    public String addProduct(
            @Valid @ModelAttribute("productForm") AdminProductForm form,
            BindingResult errors,
            Model model,
            HttpSession session
    ) {
        if (errors.hasErrors()) {
            model.addAttribute(
                    "products",
                    catalogueService.findProducts(null)
            );
            model.addAttribute(
                    "categories",
                    catalogueService.findAllCategories()
            );
            model.addAttribute(
                    "promotions",
                    promotionService.findAll()
            );
            model.addAttribute(
                    "titleKey",
                    "page.admin"
            );

            return "admin/admin";
        }

        try {
            String normalizedReference =
                    form.getReference().trim();

            if (catalogueService
                    .findProductByReference(normalizedReference)
                    .isPresent()) {

                throw new IllegalArgumentException(
                        "error.admin.referenceExists"
                );
            }

            Category category =
                    findCategory(form.getCategoryId());

            String imageUrl =
                    form.getImage() == null
                            || form.getImage().isEmpty()
                            ? null
                            : imageStorageService.saveProductImage(
                            form.getImage()
                    );

            Product product = new Product();

            product.setName(form.getName().trim());
            product.setDescription(
                    form.getDescription().trim()
            );
            product.setPrice(form.getPrice());
            product.setStock(form.getStock());
            product.setReference(normalizedReference);
            product.setManufacturer(
                    form.getManufacturer().trim()
            );
            product.setCategory(category);
            product.setImageUrl(imageUrl);

            catalogueService.saveProduct(product);

            globalBannerService.success(
                    session,
                    "message.admin.weaponAdded",
                    product.getName()
            );

        } catch (IllegalArgumentException | IllegalStateException exception) {

            globalBannerService.error(
                    session,
                    exception.getMessage()
            );
        }

        return "redirect:/admin";
    }

    @PostMapping("/products/update/{productId}")
    public String updateProduct(
            @PathVariable Long productId,
            @RequestParam String name,
            @RequestParam String description,
            @RequestParam BigDecimal price,
            @RequestParam int stock,
            @RequestParam String reference,
            @RequestParam String manufacturer,
            @RequestParam Long categoryId,
            @RequestParam(required = false) MultipartFile image,
            HttpSession session
    ) {
        try {
            Product product = findProduct(productId);
            Category category = findCategory(categoryId);

            String normalizedReference = reference.trim();

            Optional<Product> productWithSameReference =
                    catalogueService.findProductByReference(
                            normalizedReference
                    );

            if (productWithSameReference.isPresent()
                    && !productWithSameReference
                    .get()
                    .getId()
                    .equals(productId)) {

                throw new IllegalArgumentException(
                        "error.admin.referenceOther"
                );
            }

            product.setName(name.trim());
            product.setDescription(description.trim());
            product.setPrice(price);
            product.setStock(stock);
            product.setReference(normalizedReference);
            product.setManufacturer(manufacturer.trim());
            product.setCategory(category);

            if (image != null && !image.isEmpty()) {

                String imageUrl =
                        imageStorageService.saveProductImage(image);

                product.setImageUrl(imageUrl);
            }

            catalogueService.saveProduct(product);

            globalBannerService.success(
                    session,
                    "message.admin.weaponUpdated",
                    product.getName()
            );

        } catch (IllegalArgumentException | IllegalStateException exception) {

            globalBannerService.error(
                    session,
                    exception.getMessage()
            );

        }

        return "redirect:/admin";
    }

    @PostMapping("/products/remove/{productId}")
    public String removeProduct(
            @PathVariable Long productId,
            HttpSession session
    ) {
        Product product = catalogueService
                .findProductById(productId)
                .orElse(null);

        if (product == null) {

            globalBannerService.error(
                    session,
                    "error.admin.weaponNotFound"
            );

            return "redirect:/admin";
        }

        try {
            catalogueService.deleteProduct(product);

            globalBannerService.success(
                    session,
                    "message.admin.weaponDeleted",
                    product.getName()
            );

        } catch (DataIntegrityViolationException exception) {

            globalBannerService.error(
                    session,
                    "error.admin.weaponDelete"
            );
        }

        return "redirect:/admin";
    }


    @PostMapping("/promotions/add")
    public String addPromotion(
            @RequestParam String title,
            @RequestParam(required = false) String description,
            @RequestParam(required = false)
            String discountPercentage,
            @RequestParam(
                    required = false,
                    defaultValue = "false"
            )
            boolean freeDelivery,
            @RequestParam(required = false)
            String startDate,
            @RequestParam(required = false)
            String endDate,
            @RequestParam(required = false) Long targetCategoryId,
            @RequestParam(required = false) Long targetProductId,
            @RequestParam(required = false, defaultValue = "false") boolean active,
            HttpSession session
    ) {
        try {
            BigDecimal discount =
                    parseDiscount(discountPercentage);

            validatePromotionData(
                    title,
                    discount
            );

            if (targetCategoryId != null && targetProductId != null) {
                globalBannerService.error(session, "message.admin.noBothChoice");
                return "redirect:/admin";
            }

            Category targetCategory = targetCategoryId != null ? findCategory(targetCategoryId) : null;
            Product targetProduct = targetProductId != null ? findProduct(targetProductId) : null;

            LocalDate parsedStartDate =
                    parseDate(startDate);

            LocalDate parsedEndDate =
                    parseDate(endDate);

            validatePromotionDates(
                    parsedStartDate,
                    parsedEndDate
            );

            Promotion promotion = new Promotion();

            promotion.setTitle(title.trim());

            promotion.setDescription(
                    normalizeOptionalText(description)
            );

            promotion.setDiscountPercentage(discount);
            promotion.setFreeDelivery(freeDelivery);
            promotion.setStartDate(parsedStartDate);
            promotion.setEndDate(parsedEndDate);
            promotion.setActive(active);
            promotion.setTargetCategory(targetCategory);
            promotion.setTargetProduct(targetProduct);

            promotionService.save(promotion);

            globalBannerService.success(
                    session,
                    "message.admin.promotionAdded",
                    promotion.getTitle()
            );

        } catch (IllegalArgumentException exception) {

            globalBannerService.error(
                    session,
                    exception.getMessage()
            );

        }

        return "redirect:/admin";
    }

    @PostMapping("/promotions/update/{promotionId}")
    public String updatePromotion(
            @PathVariable Long promotionId,
            @RequestParam String title,
            @RequestParam(required = false)
            String description,
            @RequestParam(required = false)
            String discountPercentage,
            @RequestParam(
                    required = false,
                    defaultValue = "false"
            )
            boolean freeDelivery,
            @RequestParam(required = false)
            String startDate,
            @RequestParam(required = false)
            String endDate,
            @RequestParam(required = false) Long targetCategoryId,
            @RequestParam(required = false) Long targetProductId,
            @RequestParam(required = false, defaultValue = "false") boolean active,
            HttpSession session
    ) {
        try {
            BigDecimal discount =
                    parseDiscount(discountPercentage);

            validatePromotionData(
                    title,
                    discount
            );

            if (targetCategoryId != null && targetProductId != null) {
                globalBannerService.error(session, "message.admin.noBothChoice");
                return "redirect:/admin";
            }

            Category targetCategory = targetCategoryId != null ? findCategory(targetCategoryId) : null;
            Product targetProduct = targetProductId != null ? findProduct(targetProductId) : null;

            LocalDate parsedStartDate =
                    parseDate(startDate);

            LocalDate parsedEndDate =
                    parseDate(endDate);

            validatePromotionDates(
                    parsedStartDate,
                    parsedEndDate
            );

            Promotion promotion =
                    findPromotion(promotionId);

            promotion.setTitle(title.trim());

            promotion.setDescription(
                    normalizeOptionalText(description)
            );

            promotion.setDiscountPercentage(discount);
            promotion.setFreeDelivery(freeDelivery);
            promotion.setStartDate(parsedStartDate);
            promotion.setEndDate(parsedEndDate);
            promotion.setActive(active);
            promotion.setTargetCategory(targetCategory);
            promotion.setTargetProduct(targetProduct);

            promotionService.save(promotion);

            globalBannerService.success(
                    session,
                    "message.admin.promotionUpdated",
                    promotion.getTitle()
            );

        } catch (IllegalArgumentException exception) {

            globalBannerService.error(
                    session,
                    exception.getMessage()
            );

        }

        return "redirect:/admin";
    }

    @PostMapping("/promotions/remove/{promotionId}")
    public String removePromotion(
            @PathVariable Long promotionId,
            HttpSession session
    ) {
        Optional<Promotion> promotion =
                promotionService.findById(promotionId);

        if (promotion.isEmpty()) {

            globalBannerService.error(
                    session,
                    "error.admin.promotionNotFound"
            );

            return "redirect:/admin";
        }

        try {
            promotionService.deleteById(promotionId);

            globalBannerService.success(
                    session,
                    "message.admin.promotionDeleted",
                    promotion.get().getTitle()
            );

        } catch (DataIntegrityViolationException exception) {

            globalBannerService.error(
                    session,
                    "error.admin.promotionDelete"
            );
        }

        return "redirect:/admin";
    }


    private Product findProduct(Long productId) {
        return catalogueService
                .findProductById(productId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "error.admin.weaponNotFound"
                        )
                );
    }

    private Category findCategory(Long categoryId) {
        return catalogueService
                .findCategoryById(categoryId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "error.admin.categoryNotFound"
                        )
                );
    }

    private Promotion findPromotion(Long promotionId) {
        return promotionService
                .findById(promotionId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "error.admin.promotionNotFound"
                        )
                );
    }

    private void validateProductData(
            String name,
            String description,
            BigDecimal price,
            int stock,
            String reference,
            String manufacturer
    ) {
        if (name == null || name.isBlank()) {

            throw new IllegalArgumentException(
                    "error.admin.nameRequired"
            );
        }

        if (name.trim().length() > 150) {

            throw new IllegalArgumentException(
                    "error.admin.nameLength"
            );
        }

        if (description == null || description.isBlank()) {

            throw new IllegalArgumentException(
                    "error.admin.descriptionRequired"
            );
        }

        if (description.trim().length() > 1000) {

            throw new IllegalArgumentException(
                    "error.admin.descriptionLength"
            );
        }

        if (price == null) {
            throw new IllegalArgumentException(
                    "error.admin.priceRequired"
            );
        }

        if (price.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "error.admin.priceNegative"
            );
        }

        if (stock < 0) {

            throw new IllegalArgumentException(
                    "error.admin.stockNegative"
            );
        }

        if (reference == null || reference.isBlank()) {

            throw new IllegalArgumentException(
                    "error.admin.referenceRequired"
            );
        }

        if (reference.trim().length() > 100) {
            throw new IllegalArgumentException(
                    "error.admin.referenceLength"
            );
        }

        if (manufacturer == null
                || manufacturer.isBlank()) {

            throw new IllegalArgumentException(
                    "error.admin.manufacturerRequired"
            );
        }

        if (manufacturer.trim().length() > 100) {

            throw new IllegalArgumentException(
                    "error.admin.manufacturerLength"
            );
        }
    }

    private void validatePromotionData(
            String title,
            BigDecimal discountPercentage
    ) {
        if (title == null || title.isBlank()) {

            throw new IllegalArgumentException(
                    "error.admin.promotionTitleRequired"
            );
        }

        if (title.trim().length() > 150) {

            throw new IllegalArgumentException(
                    "error.admin.promotionTitleLength"
            );
        }

        if (discountPercentage != null
                && (
                discountPercentage.compareTo(
                        BigDecimal.ZERO
                ) < 0
                        || discountPercentage.compareTo(
                        new BigDecimal("100")
                ) > 0
        )) {

            throw new IllegalArgumentException(
                    "error.admin.discountRange"
            );
        }
    }

    private BigDecimal parseDiscount(
            String discountPercentage
    ) {
        if (discountPercentage == null
                || discountPercentage.isBlank()) {

            return null;
        }

        try {
            return new BigDecimal(
                    discountPercentage
            );

        } catch (NumberFormatException exception) {

            throw new IllegalArgumentException(
                    "error.admin.discountInvalid"
            );
        }
    }

    private LocalDate parseDate(String date) {
        if (date == null || date.isBlank()) {
            return null;
        }

        try {
            return LocalDate.parse(date);

        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException(
                    "error.admin.dateInvalid"
            );
        }
    }

    private void validatePromotionDates(
            LocalDate startDate,
            LocalDate endDate
    ) {
        if (startDate != null
                && endDate != null
                && startDate.isAfter(endDate)) {

            throw new IllegalArgumentException(
                    "error.admin.dateOrder"
            );
        }
    }

    private String normalizeOptionalText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}