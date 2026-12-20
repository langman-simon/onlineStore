package com.hyperion.service;
import com.hyperion.cart.CartItem;

import com.hyperion.dataAccess.dao.PromotionDataAccess;
import com.hyperion.model.Category;
import com.hyperion.model.Product;
import com.hyperion.model.Promotion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PromotionServiceImplTest {

    private PromotionDataAccess promotionDataAccess;
    private PromotionServiceImpl promotionService;

    @BeforeEach
    void setup() {
        promotionDataAccess = Mockito.mock(PromotionDataAccess.class);
        promotionService = new PromotionServiceImpl(promotionDataAccess);
    }

    // Tests des règles métier de promotion :
    // paliers de réduction, frais de livraison et éligibilité des clients.

    @Test
    void shouldApplyNoDiscountWhenBelowFirstThreshold() {
        BigDecimal cartTotal = new BigDecimal("150.00");

        BigDecimal discount = promotionService.calculateDiscount(cartTotal, true);

        assertThat(discount).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void shouldApplyNoDiscountWhenNotAuthenticated() {
        BigDecimal cartTotal = new BigDecimal("400.00");

        BigDecimal discount = promotionService.calculateDiscount(cartTotal, false);

        assertThat(discount).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void shouldApply10PercentDiscountBetweenTier2AndTier3() {
        BigDecimal cartTotal = new BigDecimal("250.00");

        BigDecimal discount = promotionService.calculateDiscount(cartTotal, true);

        assertThat(discount).isEqualByComparingTo("25.00");
    }

    @Test
    void shouldApply10PercentDiscountExactlyAtTier2Threshold() {
        BigDecimal cartTotal = new BigDecimal("200.00");

        BigDecimal discount = promotionService.calculateDiscount(cartTotal, true);

        assertThat(discount).isEqualByComparingTo("20.00");
    }

    @Test
    void shouldApply15PercentDiscountAboveTier3Threshold() {
        BigDecimal cartTotal = new BigDecimal("400.00");

        BigDecimal discount = promotionService.calculateDiscount(cartTotal, true);

        assertThat(discount).isEqualByComparingTo("60.00");
    }

    @Test
    void shouldApply15PercentDiscountExactlyAtTier3Threshold() {
        BigDecimal cartTotal = new BigDecimal("350.00");

        BigDecimal discount = promotionService.calculateDiscount(cartTotal, true);

        assertThat(discount).isEqualByComparingTo("52.50");
    }

    @Test
    void shouldChargeStandardDeliveryFeeBelowThreshold() {
        BigDecimal cartTotal = new BigDecimal("50.00");

        BigDecimal fee = promotionService.calculateDeliveryFee(cartTotal, true);

        assertThat(fee).isEqualByComparingTo("6.95");
    }

    @Test
    void shouldOfferFreeDeliveryAtExactThreshold() {
        BigDecimal cartTotal = new BigDecimal("100.00");

        BigDecimal fee = promotionService.calculateDeliveryFee(cartTotal, true);

        assertThat(fee).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void shouldOfferFreeDeliveryAboveThreshold() {
        BigDecimal cartTotal = new BigDecimal("350.00");

        BigDecimal fee = promotionService.calculateDeliveryFee(cartTotal, true);

        assertThat(fee).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void shouldChargeDeliveryFeeWhenNotAuthenticatedEvenAboveThreshold() {
        BigDecimal cartTotal = new BigDecimal("350.00");

        BigDecimal fee = promotionService.calculateDeliveryFee(cartTotal, false);

        assertThat(fee).isEqualByComparingTo("6.95");
    }

    @Test
    void shouldIndicateFreeDeliveryAppliedWhenEligible() {
        boolean result = promotionService.isFreeDeliveryApplied(new BigDecimal("100.00"), true);

        assertThat(result).isTrue();
    }

    @Test
    void shouldIndicateNoFreeDeliveryWhenBelowThreshold() {
        boolean result = promotionService.isFreeDeliveryApplied(new BigDecimal("99.99"), true);

        assertThat(result).isFalse();
    }

    @Test
    void shouldCalculateFinalPriceWithFeeOnlyBelowFreeDeliveryThreshold() {
        BigDecimal cartTotal = new BigDecimal("50.00");

        BigDecimal finalPrice = promotionService.calculateFinalPrice(cartTotal, true);

        assertThat(finalPrice).isEqualByComparingTo("56.95");
    }

    @Test
    void shouldCalculateFinalPriceWithFreeDeliveryOnly() {
        BigDecimal cartTotal = new BigDecimal("150.00");

        BigDecimal finalPrice = promotionService.calculateFinalPrice(cartTotal, true);

        assertThat(finalPrice).isEqualByComparingTo("150.00");
    }

    @Test
    void shouldCalculateFinalPriceWithDiscountAndFreeDelivery() {
        BigDecimal cartTotal = new BigDecimal("250.00");

        BigDecimal finalPrice = promotionService.calculateFinalPrice(cartTotal, true);

        assertThat(finalPrice).isEqualByComparingTo("225.00");
    }

    @Test
    void shouldCalculateFinalPriceWithTopTierDiscount() {
        BigDecimal cartTotal = new BigDecimal("400.00");

        BigDecimal finalPrice = promotionService.calculateFinalPrice(cartTotal, true);

        assertThat(finalPrice).isEqualByComparingTo("340.00");
    }

    @Test
    void shouldCalculateFinalPriceWithoutAnyPromotionWhenNotAuthenticated() {
        BigDecimal cartTotal = new BigDecimal("250.00");

        BigDecimal finalPrice = promotionService.calculateFinalPrice(cartTotal, false);

        assertThat(finalPrice).isEqualByComparingTo("256.95");
    }

    @Test
    void shouldThrowWhenCartTotalIsNull() {
        assertThatThrownBy(() -> promotionService.calculateFinalPrice((BigDecimal) null, true))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldSuggestNextTierWhenNoBetterDiscountApplies() {
        PromotionService.NextTierIncentive incentive =
                promotionService.getNextTierIncentive(new BigDecimal("150.00"), BigDecimal.ZERO);

        assertThat(incentive).isNotNull();
        assertThat(incentive.remainingAmount()).isEqualByComparingTo("50.00");
        assertThat(incentive.ratePercent()).isEqualByComparingTo("10");
    }

    @Test
    void shouldNotSuggestNextTierWhenCurrentDiscountIsBetter() {
        PromotionService.NextTierIncentive incentive =
                promotionService.getNextTierIncentive(new BigDecimal("24.99"), new BigDecimal("12.50"));

        assertThat(incentive).isNull();
    }

    @Test
    void shouldFindPromotionTargetingProductCategory() {
        Category replicas = category(1L);
        Product product = product(10L, replicas);
        Promotion onCategory = promotionOn(replicas);

        Mockito.when(promotionDataAccess.findAll()).thenReturn(List.of(onCategory));

        assertThat(promotionService.findActivePromotionsFor(product)).containsExactly(onCategory);
    }

    @Test
    void shouldIgnorePromotionTargetingAnotherCategory() {
        Product product = product(10L, category(1L));
        Promotion onOtherCategory = promotionOn(category(2L));

        Mockito.when(promotionDataAccess.findAll()).thenReturn(List.of(onOtherCategory));

        assertThat(promotionService.findActivePromotionsFor(product)).isEmpty();
    }

    // Tests des promotions globales et ciblées

    @Test
    void shouldApplyBestGlobalPromotion() {
        Promotion first = promotionOn(null);
        first.setDiscountPercentage(new BigDecimal("20"));

        Promotion second = promotionOn(null);
        second.setDiscountPercentage(new BigDecimal("30"));

        Mockito.when(promotionDataAccess.findAll())
                .thenReturn(List.of(first, second));

        assertThat(promotionService.calculateDiscount(
                new BigDecimal("200"), true))
                .isEqualByComparingTo("60.00");
    }

    @Test
    void shouldIgnoreInactivePromotion() {
        Promotion promotion = promotionOn(null);
        promotion.setActive(false);

        Mockito.when(promotionDataAccess.findAll())
                .thenReturn(List.of(promotion));

        assertThat(promotionService.calculateDiscount(
                new BigDecimal("50"), true))
                .isEqualByComparingTo("0");
    }

    @Test
    void shouldPreferTierDiscountOverLowerGlobalPromotion() {
        Promotion promotion = promotionOn(null);
        promotion.setDiscountPercentage(new BigDecimal("5"));

        Mockito.when(promotionDataAccess.findAll())
                .thenReturn(List.of(promotion));

        assertThat(promotionService.calculateDiscount(
                new BigDecimal("400"), true))
                .isEqualByComparingTo("60.00");
    }

    @Test
    void shouldReturnZeroDiscountWhenTotalIsNull() {
        assertThat(promotionService.calculateDiscount(
                (BigDecimal) null, true))
                .isEqualByComparingTo("0");
    }

    // Tests des promotions appliquées aux articles du panier

    @Test
    void shouldApplyGlobalDiscountToCartItems() {
        List<CartItem> items = List.of(
                cartItem(1L, category(1L), "50", 2)
        );

        Promotion promotion = promotionOn(null);

        Mockito.when(promotionDataAccess.findAll())
                .thenReturn(List.of(promotion));

        assertThat(promotionService.calculateDiscount(items, true))
                .isEqualByComparingTo("20.00");

        assertThat(promotionService.getAppliedDiscountLabel(items, true))
                .isEqualTo("Promo");
    }

    @Test
    void shouldApplyCategoryDiscountOnlyToMatchingItems() {
        Category target = category(1L);

        List<CartItem> items = List.of(
                cartItem(1L, target, "50", 2),
                cartItem(2L, category(2L), "30", 1)
        );

        Mockito.when(promotionDataAccess.findAll())
                .thenReturn(List.of(promotionOn(target)));

        assertThat(promotionService.calculateDiscount(items, true))
                .isEqualByComparingTo("20.00");
    }

    @Test
    void shouldIgnorePromotionWithoutMatchingItems() {
        List<CartItem> items = List.of(
                cartItem(1L, category(1L), "50", 1)
        );

        Mockito.when(promotionDataAccess.findAll())
                .thenReturn(List.of(promotionOn(category(2L))));

        assertThat(promotionService.calculateDiscount(items, true))
                .isEqualByComparingTo("0");
    }

    @Test
    void shouldApplyDiscountToSpecificProduct() {
        CartItem first = cartItem(1L, category(1L), "50", 2);
        CartItem second = cartItem(2L, category(1L), "30", 1);

        Promotion promotion = promotionOn(null);
        promotion.setTargetProduct(first.getProduct());

        Mockito.when(promotionDataAccess.findAll())
                .thenReturn(List.of(promotion));

        assertThat(promotionService.calculateDiscount(
                List.of(first, second), true))
                .isEqualByComparingTo("20.00");
    }

    @Test
    void shouldIgnoreDiscountForUnauthenticatedCart() {
        List<CartItem> items = List.of(
                cartItem(1L, category(1L), "400", 1)
        );

        assertThat(promotionService.calculateDiscount(items, false))
                .isEqualByComparingTo("0");

        assertThat(promotionService.getAppliedDiscountLabel(items, false))
                .isNull();
    }

    @Test
    void shouldReturnZeroDiscountForEmptyCart() {
        assertThat(promotionService.calculateDiscount(List.of(), true))
                .isEqualByComparingTo("0");
    }

    @Test
    void shouldReturnZeroDiscountForNullItems() {
        assertThat(promotionService.calculateDiscount(
                (List<CartItem>) null, true))
                .isEqualByComparingTo("0");
    }

    @Test
    void shouldPreferTierOverLowerCartPromotion() {
        List<CartItem> items = List.of(
                cartItem(1L, category(1L), "400", 1)
        );

        Promotion promotion = promotionOn(null);
        promotion.setDiscountPercentage(new BigDecimal("5"));

        Mockito.when(promotionDataAccess.findAll())
                .thenReturn(List.of(promotion));

        assertThat(promotionService.calculateDiscount(items, true))
                .isEqualByComparingTo("60.00");

        assertThat(promotionService.getAppliedDiscountLabel(items, true))
                .isNull();
    }

    // Tests des frais de livraison et du prix final

    @Test
    void shouldApplyGlobalFreeDeliveryPromotion() {
        Promotion promotion = promotionOn(null);
        promotion.setFreeDelivery(true);

        Mockito.when(promotionDataAccess.findAll())
                .thenReturn(List.of(promotion));

        assertThat(promotionService.calculateDeliveryFee(
                new BigDecimal("50"), true))
                .isEqualByComparingTo("0");
    }

    @Test
    void shouldApplyFreeDeliveryForMatchingCategory() {
        Category target = category(1L);
        Promotion promotion = promotionOn(target);
        promotion.setFreeDelivery(true);

        Mockito.when(promotionDataAccess.findAll())
                .thenReturn(List.of(promotion));

        List<CartItem> items = List.of(
                cartItem(1L, target, "50", 1)
        );

        assertThat(promotionService.isFreeDeliveryApplied(items, true))
                .isTrue();
    }

    @Test
    void shouldRejectFreeDeliveryForNonMatchingCategory() {
        Promotion promotion = promotionOn(category(2L));
        promotion.setFreeDelivery(true);

        Mockito.when(promotionDataAccess.findAll())
                .thenReturn(List.of(promotion));

        List<CartItem> items = List.of(
                cartItem(1L, category(1L), "50", 1)
        );

        assertThat(promotionService.isFreeDeliveryApplied(items, true))
                .isFalse();
    }

    @Test
    void shouldCalculateFinalPriceFromCartItems() {
        List<CartItem> items = List.of(
                cartItem(1L, category(1L), "250", 1)
        );

        assertThat(promotionService.calculateFinalPrice(items, true))
                .isEqualByComparingTo("225.00");
    }

    @Test
    void shouldCalculateCartPriceWithDeliveryFee() {
        List<CartItem> items = List.of(
                cartItem(1L, category(1L), "50", 1)
        );

        assertThat(promotionService.calculateFinalPrice(items, true))
                .isEqualByComparingTo("56.95");
    }

    @Test
    void shouldRejectNullCartItemsForFinalPrice() {
        assertThatThrownBy(() ->
                promotionService.calculateFinalPrice(
                        (List<CartItem>) null, true))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldReturnFalseForFreeDeliveryWithEmptyCart() {
        assertThat(promotionService.isFreeDeliveryApplied(List.of(), true))
                .isFalse();
    }

    @Test
    void shouldReturnFalseForFreeDeliveryWithNullCart() {
        assertThat(promotionService.isFreeDeliveryApplied(
                (List<CartItem>) null, true))
                .isFalse();
    }

    // Tests des opérations CRUD des promotions

    @Test
    void shouldFindAllPromotions() {
        Promotion promotion = promotionOn(null);

        Mockito.when(promotionDataAccess.findAll())
                .thenReturn(List.of(promotion));

        assertThat(promotionService.findAll())
                .containsExactly(promotion);
    }

    @Test
    void shouldFindPromotionById() {
        Promotion promotion = promotionOn(null);

        Mockito.when(promotionDataAccess.findById(1L))
                .thenReturn(Optional.of(promotion));

        assertThat(promotionService.findById(1L))
                .contains(promotion);
    }

    @Test
    void shouldReturnEmptyForUnknownPromotion() {
        Mockito.when(promotionDataAccess.findById(99L))
                .thenReturn(Optional.empty());

        assertThat(promotionService.findById(99L))
                .isEmpty();
    }

    @Test
    void shouldSavePromotion() {
        Promotion promotion = promotionOn(null);

        Mockito.when(promotionDataAccess.save(promotion))
                .thenReturn(promotion);

        assertThat(promotionService.save(promotion))
                .isSameAs(promotion);

        Mockito.verify(promotionDataAccess).save(promotion);
    }

    @Test
    void shouldDeletePromotion() {
        promotionService.deleteById(1L);

        Mockito.verify(promotionDataAccess).deleteById(1L);
    }

    @Test
    void shouldReturnEmptyPromotionsForNullProduct() {
        assertThat(promotionService.findActivePromotionsFor(null))
                .isEmpty();
    }

    // Tests des seuils et des montants restants

    @Test
    void shouldReturnCorrectPromotionThresholdsAndRates() {
        assertThat(promotionService.getStandardDeliveryFee())
                .isEqualByComparingTo("6.95");

        assertThat(promotionService.getFreeDeliveryThreshold())
                .isEqualByComparingTo("100");

        assertThat(promotionService.getTier2Threshold())
                .isEqualByComparingTo("200");

        assertThat(promotionService.getTier2RatePercent())
                .isEqualByComparingTo("10");

        assertThat(promotionService.getTier3Threshold())
                .isEqualByComparingTo("350");

        assertThat(promotionService.getTier3RatePercent())
                .isEqualByComparingTo("15");
    }

    @Test
    void shouldCalculateRemainingAmountForFreeDelivery() {
        assertThat(promotionService.getRemainingForFreeDelivery(
                new BigDecimal("70"), false))
                .isEqualByComparingTo("30");
    }

    @Test
    void shouldReturnZeroRemainingWhenFreeDeliveryApplied() {
        assertThat(promotionService.getRemainingForFreeDelivery(
                new BigDecimal("50"), true))
                .isEqualByComparingTo("0");
    }

    @Test
    void shouldNeverReturnNegativeRemainingAmount() {
        assertThat(promotionService.getRemainingForFreeDelivery(
                new BigDecimal("150"), false))
                .isEqualByComparingTo("0");
    }

    @Test
    void shouldSuggestThirdTier() {
        PromotionService.NextTierIncentive incentive =
                promotionService.getNextTierIncentive(
                        new BigDecimal("250"), new BigDecimal("25"));

        assertThat(incentive).isNotNull();
        assertThat(incentive.remainingAmount()).isEqualByComparingTo("100");
        assertThat(incentive.ratePercent()).isEqualByComparingTo("15");
    }

    @Test
    void shouldNotSuggestNextTierWhenMaximumReached() {
        assertThat(promotionService.getNextTierIncentive(
                new BigDecimal("350"), new BigDecimal("52.50")))
                .isNull();
    }

    private Category category(Long id) {
        Category category = new Category();
        category.setId(id);
        return category;
    }

    private Product product(Long id, Category category) {
        Product product = new Product();
        product.setId(id);
        product.setCategory(category);
        return product;
    }

    private Promotion promotionOn(Category category) {
        Promotion promotion = new Promotion();
        promotion.setTitle("Promo");
        promotion.setDiscountPercentage(new BigDecimal("20"));
        promotion.setActive(true);
        promotion.setTargetCategory(category);
        return promotion;
    }

    private CartItem cartItem(Long id, Category category,
                              String price, int quantity) {
        Product product = product(id, category);
        product.setPrice(new BigDecimal(price));
        return new CartItem(product, quantity);
    }
}
