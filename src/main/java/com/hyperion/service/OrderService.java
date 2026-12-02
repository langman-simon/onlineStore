package com.hyperion.service;

import com.hyperion.cart.Cart;
import com.hyperion.model.Order;
import com.hyperion.model.User;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface OrderService {

    Order validateOrder(Cart cart, User user, boolean authenticated);

    List<Order> findOrdersForUser(String userLogin);

    Optional<Order> findOrderForUser(Long orderId, String userLogin);

    Order validatePayment(Long orderId, BigDecimal paidAmount, String paymentReference);

    void cancelOrder(Long orderId, String userLogin);
}


