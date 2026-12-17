package com.hyperion.controller;

import com.hyperion.dto.ProductForm;
import com.hyperion.dto.PromotionForm;
import com.hyperion.model.Category;
import com.hyperion.model.Product;
import com.hyperion.model.Promotion;
import com.hyperion.service.CatalogueService;
import com.hyperion.service.GlobalBannerService;
import com.hyperion.service.ImageStorageService;
import com.hyperion.service.PromotionService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private static final String PRODUCT_FORM = "productForm";
    private static final String PRODUCT_EDIT_FORM = "productEditForm";
    private static final String PROMOTION_FORM = "promotionForm";
    private static final String PROMOTION_EDIT_FORM = "promotionEditForm";

    private final CatalogueService catalogueService;
    private final ImageStorageService imageStorageService;
    private final PromotionService promotionService;
    private final GlobalBannerService globalBannerService;

    public AdminController(
            CatalogueService catalogueService,
            ImageStorageService imageStorageService,
            PromotionService promotionService,
            GlobalBannerService globalBannerService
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
        model.addAttribute("titleKey", "page.admin");

        if (!model.containsAttribute(PRODUCT_FORM)) {
            model.addAttribute(PRODUCT_FORM, new ProductForm());
        }

        if (!model.containsAttribute(PROMOTION_FORM)) {
            PromotionForm promotionForm = new PromotionForm();
            promotionForm.setActive(true);
            model.addAttribute(PROMOTION_FORM, promotionForm);
        }

        return "admin/admin";
    }

    @PostMapping("/products/add")
    public String addProduct(
            @Valid @ModelAttribute(PRODUCT_FORM) ProductForm productForm,
            BindingResult result,
            @RequestParam(required = false) MultipartFile image,
            RedirectAttributes redirectAttributes,
            HttpSession session
    ) {
        String reference = trim(productForm.getReference());

        if (reference != null
                && catalogueService.findProductByReference(reference).isPresent()) {
            result.rejectValue("reference", "error.admin.referenceExists");
        }

        if (result.hasErrors()) {
            keepFormErrors(redirectAttributes, PRODUCT_FORM, productForm, result);
            redirectAttributes.addFlashAttribute("openAddProduct", true);
            globalBannerService.error(session, result.getAllErrors().get(0));
            return "redirect:/admin";
        }

        try {
            Product product = new Product();
            fillProduct(product, productForm);

            if (image != null && !image.isEmpty()) {
                product.setImageUrl(imageStorageService.saveProductImage(image));
            }

            catalogueService.saveProduct(product);

            globalBannerService.success(
                    session,
                    "message.admin.weaponAdded",
                    product.getName()
            );

        } catch (IllegalArgumentException | IllegalStateException exception) {
            globalBannerService.error(session, exception.getMessage());
        }

        return "redirect:/admin";
    }

    @PostMapping("/products/update/{productId}")
    public String updateProduct(
            @PathVariable Long productId,
            @Valid @ModelAttribute(PRODUCT_EDIT_FORM) ProductForm productForm,
            BindingResult result,
            @RequestParam(required = false) MultipartFile image,
            RedirectAttributes redirectAttributes,
            HttpSession session
    ) {
        String reference = trim(productForm.getReference());

        if (reference != null) {
            Optional<Product> productWithSameReference =
                    catalogueService.findProductByReference(reference);

            if (productWithSameReference.isPresent()
                    && !productWithSameReference.get().getId().equals(productId)) {
                result.rejectValue("reference", "error.admin.referenceOther");
            }
        }

        if (result.hasErrors()) {
            keepFormErrors(redirectAttributes, PRODUCT_EDIT_FORM, productForm, result);
            redirectAttributes.addFlashAttribute("editProductId", productId);
            globalBannerService.error(session, result.getAllErrors().get(0));
            return "redirect:/admin";
        }

        try {
            Product product = findProduct(productId);
            fillProduct(product, productForm);

            if (image != null && !image.isEmpty()) {
                product.setImageUrl(imageStorageService.saveProductImage(image));
            }

            catalogueService.saveProduct(product);

            globalBannerService.success(
                    session,
                    "message.admin.weaponUpdated",
                    product.getName()
            );

        } catch (IllegalArgumentException | IllegalStateException exception) {
            globalBannerService.error(session, exception.getMessage());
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
            globalBannerService.error(session, "error.admin.weaponNotFound");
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
            globalBannerService.error(session, "error.admin.weaponDelete");
        }

        return "redirect:/admin";
    }

    @PostMapping("/promotions/add")
    public String addPromotion(
            @Valid @ModelAttribute(PROMOTION_FORM) PromotionForm promotionForm,
            BindingResult result,
            RedirectAttributes redirectAttributes,
            HttpSession session
    ) {
        if (result.hasErrors()) {
            keepFormErrors(redirectAttributes, PROMOTION_FORM, promotionForm, result);
            redirectAttributes.addFlashAttribute("openAddPromotion", true);
            globalBannerService.error(session, result.getAllErrors().get(0));
            return "redirect:/admin";
        }

        try {
            Promotion promotion = new Promotion();
            fillPromotion(promotion, promotionForm);

            promotionService.save(promotion);

            globalBannerService.success(
                    session,
                    "message.admin.promotionAdded",
                    promotion.getTitle()
            );

        } catch (IllegalArgumentException exception) {
            globalBannerService.error(session, exception.getMessage());
        }

        return "redirect:/admin";
    }

    @PostMapping("/promotions/update/{promotionId}")
    public String updatePromotion(
            @PathVariable Long promotionId,
            @Valid @ModelAttribute(PROMOTION_EDIT_FORM) PromotionForm promotionForm,
            BindingResult result,
            RedirectAttributes redirectAttributes,
            HttpSession session
    ) {
        if (result.hasErrors()) {
            keepFormErrors(redirectAttributes, PROMOTION_EDIT_FORM, promotionForm, result);
            redirectAttributes.addFlashAttribute("editPromotionId", promotionId);
            globalBannerService.error(session, result.getAllErrors().get(0));
            return "redirect:/admin";
        }

        try {
            Promotion promotion = findPromotion(promotionId);
            fillPromotion(promotion, promotionForm);

            promotionService.save(promotion);

            globalBannerService.success(
                    session,
                    "message.admin.promotionUpdated",
                    promotion.getTitle()
            );

        } catch (IllegalArgumentException exception) {
            globalBannerService.error(session, exception.getMessage());
        }

        return "redirect:/admin";
    }

    @PostMapping("/promotions/remove/{promotionId}")
    public String removePromotion(
            @PathVariable Long promotionId,
            HttpSession session
    ) {
        Optional<Promotion> promotion = promotionService.findById(promotionId);

        if (promotion.isEmpty()) {
            globalBannerService.error(session, "error.admin.promotionNotFound");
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
            globalBannerService.error(session, "error.admin.promotionDelete");
        }

        return "redirect:/admin";
    }

    private void fillProduct(Product product, ProductForm form) {
        product.setName(form.getName().trim());
        product.setDescription(form.getDescription().trim());
        product.setPrice(form.getPrice());
        product.setStock(form.getStock());
        product.setReference(form.getReference().trim());
        product.setManufacturer(form.getManufacturer().trim());
        product.setCategory(findCategory(form.getCategoryId()));
    }

    private void fillPromotion(Promotion promotion, PromotionForm form) {
        Category targetCategory = form.getTargetCategoryId() != null
                ? findCategory(form.getTargetCategoryId())
                : null;

        Product targetProduct = form.getTargetProductId() != null
                ? findProduct(form.getTargetProductId())
                : null;

        promotion.setTitle(form.getTitle().trim());
        promotion.setDescription(trim(form.getDescription()));
        promotion.setDiscountPercentage(form.getDiscountPercentage());
        promotion.setFreeDelivery(form.isFreeDelivery());
        promotion.setStartDate(form.getStartDate());
        promotion.setEndDate(form.getEndDate());
        promotion.setActive(form.isActive());
        promotion.setTargetCategory(targetCategory);
        promotion.setTargetProduct(targetProduct);
    }

    private void keepFormErrors(
            RedirectAttributes redirectAttributes,
            String formName,
            Object form,
            BindingResult result
    ) {
        redirectAttributes.addFlashAttribute(formName, form);
        redirectAttributes.addFlashAttribute(
                BindingResult.MODEL_KEY_PREFIX + formName,
                result
        );
    }

    private Product findProduct(Long productId) {
        return catalogueService
                .findProductById(productId)
                .orElseThrow(() ->
                        new IllegalArgumentException("error.admin.weaponNotFound")
                );
    }

    private Category findCategory(Long categoryId) {
        return catalogueService
                .findCategoryById(categoryId)
                .orElseThrow(() ->
                        new IllegalArgumentException("error.admin.categoryNotFound")
                );
    }

    private Promotion findPromotion(Long promotionId) {
        return promotionService
                .findById(promotionId)
                .orElseThrow(() ->
                        new IllegalArgumentException("error.admin.promotionNotFound")
                );
    }

    private String trim(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}