package com.hyperion.service;

import com.hyperion.cart.Cart;
import com.hyperion.cart.CartItem;
import com.hyperion.dataAccess.dao.OrderDataAccess;
import com.hyperion.dataAccess.dao.ProductDataAccess;
import com.hyperion.model.Order;
import com.hyperion.model.Product;
import com.hyperion.model.OrderItem;
import com.hyperion.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.List;


import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;

class OrderServiceImplTest {

    private ProductDataAccess productDataAccess;
    private OrderDataAccess orderDataAccess;
    private PromotionService promotionService;
    private OrderService orderService;

    @BeforeEach
    void setUp() {
        productDataAccess = mock(ProductDataAccess.class);
        orderDataAccess = mock(OrderDataAccess.class);
        promotionService = mock(PromotionService.class);
        orderService = new OrderServiceImpl(
                productDataAccess,
                orderDataAccess,
                promotionService
        );
    }

    @Test
    void shouldRecalculateOrderFromDatabasePrices() {
        Product cartProduct = mock(Product.class);
        when(cartProduct.getId()).thenReturn(10L);
        when(cartProduct.getPrice())
                .thenReturn(new BigDecimal("5.00"));
        when(cartProduct.getStock()).thenReturn(10);

        Product databaseProduct = mock(Product.class);
        when(databaseProduct.getId()).thenReturn(10L);
        when(databaseProduct.getPrice())
                .thenReturn(new BigDecimal("20.00"));
        when(databaseProduct.getStock()).thenReturn(10);

        Cart cart = new Cart();
        cart.addProduct(cartProduct, 2);

        when(productDataAccess.findById(10L))
                .thenReturn(Optional.of(databaseProduct));
        when(promotionService.calculateDiscount(
                anyList(),
                eq(true)
        )).thenReturn(BigDecimal.ZERO);
        when(promotionService.calculateFinalPrice(
                anyList(),
                eq(true)
        )).thenReturn(new BigDecimal("40.00"));
        when(orderDataAccess.create(any(Order.class), any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Order order = orderService.validateOrder(
                cart,
                new User(),
                true
        );

        assertThat(order.getOriginalPrice())
                .isEqualByComparingTo("40.00");
        assertThat(order.getItems()).hasSize(1);
        assertThat(order.getItems().getFirst().getUnitPrice())
                .isEqualByComparingTo("20.00");
        assertThat(cart.isEmpty()).isTrue();
    }

    @Test
    void shouldRejectPaymentWithWrongAmount() {
        Order order = pendingOrder("100.00");

        when(orderDataAccess.findById(1L))
                .thenReturn(Optional.of(order));

        assertThatThrownBy(() ->
                orderService.validatePayment(
                        1L,
                        new BigDecimal("99.99"),
                        "PAYPAL-123"
                )
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("error.payment.amountMismatch");
    }

    @Test
    void shouldStorePaymentReferenceAfterValidatedPayment() {
        Order order = pendingOrder("100.00");

        when(orderDataAccess.findById(1L))
                .thenReturn(Optional.of(order));
        when(orderDataAccess.existsByPaymentReference(
                "PAYPAL-123"
        )).thenReturn(false);

        Order paidOrder = orderService.validatePayment(
                1L,
                new BigDecimal("100.00"),
                "PAYPAL-123"
        );

        assertThat(paidOrder.getStatus()).isEqualTo("PAID");
        assertThat(paidOrder.getPaymentReference())
                .isEqualTo("PAYPAL-123");
        verify(orderDataAccess).markAsPaid(1L, "PAYPAL-123");
    }

    @Test
    void shouldRejectAlreadyUsedPaymentReference() {
        Order order = pendingOrder("100.00");

        when(orderDataAccess.findById(1L))
                .thenReturn(Optional.of(order));

        when(orderDataAccess.existsByPaymentReference(
                "PAYPAL-123"
        )).thenReturn(true);

        assertThatThrownBy(() ->
                orderService.validatePayment(
                        1L,
                        new BigDecimal("100.00"),
                        "PAYPAL-123"
                )
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("error.payment.duplicateReference");
    }

    // test pour les validations de commandes

    @Test
    void shouldRejectEmptyCart() {
        Cart cart = new Cart();

        assertThatThrownBy(() ->
                orderService.validateOrder(cart, new User(), true)
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("error.cart.empty");
    }

    @Test
    void shouldRejectNullCart() {
        assertThatThrownBy(() ->
                orderService.validateOrder(null, new User(), true))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("error.cart.empty");
    }

    @Test
    void shouldRejectOrderWithoutUser() {
        Cart cart = mock(Cart.class);
        when(cart.isEmpty()).thenReturn(false);

        assertThatThrownBy(() ->
                orderService.validateOrder(cart, null, true))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("error.order.userRequired");
    }

    @Test
    void shouldRejectOrderWithUnknownProduct() {
        Cart cart = mock(Cart.class);
        CartItem item = mock(CartItem.class);
        Product product = mock(Product.class);

        when(product.getId()).thenReturn(10L);
        when(item.getProduct()).thenReturn(product);
        when(cart.getItems()).thenReturn(List.of(item));
        when(productDataAccess.findById(10L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                orderService.validateOrder(cart, new User(), true))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("error.product.notFound");
    }

    @Test
    void shouldRejectInvalidQuantity() {
        Cart cart = mock(Cart.class);
        CartItem item = mock(CartItem.class);
        Product product = mock(Product.class);

        when(product.getId()).thenReturn(10L);
        when(item.getProduct()).thenReturn(product);
        when(item.getQuantity()).thenReturn(0);
        when(cart.getItems()).thenReturn(List.of(item));
        when(productDataAccess.findById(10L))
                .thenReturn(Optional.of(product));

        assertThatThrownBy(() ->
                orderService.validateOrder(cart, new User(), true))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("error.quantity.invalid");
    }

    @Test
    void shouldRejectOrderWithInsufficientStock() {
        Cart cart = mock(Cart.class);
        CartItem item = mock(CartItem.class);
        Product product = mock(Product.class);

        when(product.getId()).thenReturn(10L);
        when(product.getStock()).thenReturn(2);
        when(item.getProduct()).thenReturn(product);
        when(item.getQuantity()).thenReturn(5);
        when(cart.getItems()).thenReturn(List.of(item));
        when(productDataAccess.findById(10L))
                .thenReturn(Optional.of(product));

        assertThatThrownBy(() ->
                orderService.validateOrder(cart, new User(), true))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("error.stock.insufficient");
    }


    // test pour historique et recherche de commandes

    @Test
    void shouldFindOrdersForUser() {
        Order order = pendingOrder("100.00");

        when(orderDataAccess.findByUserLogin("neo"))
                .thenReturn(List.of(order));

        assertThat(orderService.findOrdersForUser("neo"))
                .containsExactly(order);
    }

    @Test
    void shouldReturnEmptyOrderHistory() {
        when(orderDataAccess.findByUserLogin("neo"))
                .thenReturn(List.of());

        assertThat(orderService.findOrdersForUser("neo"))
                .isEmpty();
    }

    @Test
    void shouldFindOrderForUser() {
        Order order = pendingOrder("100.00");

        when(orderDataAccess.findByIdAndUserLogin(1L, "neo"))
                .thenReturn(Optional.of(order));

        assertThat(orderService.findOrderForUser(1L, "neo"))
                .contains(order);
    }

    @Test
    void shouldNotReturnOrderBelongingToAnotherUser() {
        when(orderDataAccess.findByIdAndUserLogin(1L, "trinity"))
                .thenReturn(Optional.empty());

        assertThat(orderService.findOrderForUser(1L, "trinity"))
                .isEmpty();
    }

    // test validation des paiements

    @Test
    void shouldRejectMissingPaymentAmount() {
        assertThatThrownBy(() ->
                orderService.validatePayment(1L, null, "PAYPAL-123"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("error.payment.amountMissing");
    }

    @Test
    void shouldRejectNullPaymentReference() {
        assertThatThrownBy(() ->
                orderService.validatePayment(
                        1L, new BigDecimal("100.00"), null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("error.payment.referenceMissing");
    }

    @Test
    void shouldRejectBlankPaymentReference() {
        assertThatThrownBy(() ->
                orderService.validatePayment(
                        1L, new BigDecimal("100.00"), "   "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("error.payment.referenceMissing");
    }

    @Test
    void shouldRejectPaymentForUnknownOrder() {
        when(orderDataAccess.findById(1L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                orderService.validatePayment(
                        1L, new BigDecimal("100.00"), "PAYPAL-123"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("error.order.notFound");
    }

    @Test
    void shouldAcceptRepeatedPaymentWithSameReference() {
        Order order = pendingOrder("100.00");
        order.setStatus("PAID");
        order.setPaymentReference("PAYPAL-123");

        when(orderDataAccess.findById(1L))
                .thenReturn(Optional.of(order));

        assertThat(orderService.validatePayment(
                1L, new BigDecimal("100.00"), "PAYPAL-123"))
                .isSameAs(order);

        verify(orderDataAccess, never())
                .markAsPaid(1L, "PAYPAL-123");

        verifyNoInteractions(productDataAccess);
    }

    @Test
    void shouldRejectAlreadyPaidOrderWithDifferentReference() {
        Order order = pendingOrder("100.00");
        order.setStatus("PAID");
        order.setPaymentReference("PAYPAL-123");

        when(orderDataAccess.findById(1L))
                .thenReturn(Optional.of(order));

        assertThatThrownBy(() ->
                orderService.validatePayment(
                        1L, new BigDecimal("100.00"), "PAYPAL-456"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("error.order.alreadyPaid");
    }

    // Test du gestion du stock après paiement

    @Test
    void shouldDecreaseStockAfterPayment() {
        Product product = mock(Product.class);
        OrderItem item = mock(OrderItem.class);
        Order order = pendingOrder("100.00");

        when(product.getId()).thenReturn(10L);
        when(product.getStock()).thenReturn(10);
        when(item.getProduct()).thenReturn(product);
        when(item.getQuantity()).thenReturn(3);

        order.setItems(List.of(item));

        when(orderDataAccess.findById(1L))
                .thenReturn(Optional.of(order));

        when(productDataAccess.findById(10L))
                .thenReturn(Optional.of(product));

        Order paidOrder = orderService.validatePayment(
                1L, new BigDecimal("100.00"), " PAYPAL-123 ");

        verify(productDataAccess).updateStock(10L, 7);
        verify(orderDataAccess).markAsPaid(1L, "PAYPAL-123");

        assertThat(paidOrder.getStatus()).isEqualTo("PAID");
        assertThat(paidOrder.getPaymentReference())
                .isEqualTo("PAYPAL-123");
    }

    @Test
    void shouldRejectPaymentWhenStockIsInsufficient() {
        Product product = mock(Product.class);
        OrderItem item = mock(OrderItem.class);
        Order order = pendingOrder("100.00");

        when(product.getId()).thenReturn(10L);
        when(product.getStock()).thenReturn(1);
        when(item.getProduct()).thenReturn(product);
        when(item.getQuantity()).thenReturn(3);

        order.setItems(List.of(item));

        when(orderDataAccess.findById(1L))
                .thenReturn(Optional.of(order));

        when(productDataAccess.findById(10L))
                .thenReturn(Optional.of(product));

        assertThatThrownBy(() ->
                orderService.validatePayment(
                        1L, new BigDecimal("100.00"), "PAYPAL-123"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("error.stock.insufficient");

        verify(orderDataAccess, never())
                .markAsPaid(1L, "PAYPAL-123");
    }

    @Test
    void shouldRejectPaymentWhenProductNoLongerExists() {
        Product product = mock(Product.class);
        OrderItem item = mock(OrderItem.class);
        Order order = pendingOrder("100.00");

        when(product.getId()).thenReturn(10L);
        when(item.getProduct()).thenReturn(product);

        order.setItems(List.of(item));

        when(orderDataAccess.findById(1L))
                .thenReturn(Optional.of(order));

        when(productDataAccess.findById(10L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                orderService.validatePayment(
                        1L, new BigDecimal("100.00"), "PAYPAL-123"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("error.product.notFound");
    }

    // Test des annulations de commandes

    @Test
    void shouldCancelPendingOrder() {
        Order order = pendingOrder("100.00");

        when(orderDataAccess.findByIdAndUserLogin(1L, "neo"))
                .thenReturn(Optional.of(order));

        orderService.cancelOrder(1L, "neo");

        verify(orderDataAccess).delete(1L);
    }

    @Test
    void shouldRejectCancellationOfPaidOrder() {
        Order order = pendingOrder("100.00");
        order.setStatus("PAID");

        when(orderDataAccess.findByIdAndUserLogin(1L, "neo"))
                .thenReturn(Optional.of(order));

        assertThatThrownBy(() ->
                orderService.cancelOrder(1L, "neo"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("error.order.paidCannotCancel");

        verify(orderDataAccess, never()).delete(1L);
    }

    @Test
    void shouldRejectCancellationOfUnknownOrder() {
        when(orderDataAccess.findByIdAndUserLogin(1L, "neo"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                orderService.cancelOrder(1L, "neo"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("error.order.notFound");

        verify(orderDataAccess, never()).delete(1L);
    }


    private Order pendingOrder(String total) {
        Order order = new Order();
        order.setId(1L);
        order.setOriginalPrice(new BigDecimal(total));
        order.setDiscountAmount(BigDecimal.ZERO);
        order.setTotalPrice(new BigDecimal(total));
        order.setStatus("PENDING_PAYMENT");
        return order;
    }
}
