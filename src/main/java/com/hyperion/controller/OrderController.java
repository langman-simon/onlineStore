package com.hyperion.controller;

import com.hyperion.cart.Cart;
import com.hyperion.model.Order;
import com.hyperion.model.User;
import com.hyperion.service.GlobalBannerServiceImpl;
import com.hyperion.service.OrderServiceImpl;
import com.hyperion.service.PromotionService;
import com.hyperion.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.SessionAttributes;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/order")
@SessionAttributes(CartController.CART)
public class OrderController {

    private final OrderServiceImpl orderServiceImpl;
    private final UserService userService;
    private final PromotionService promotionService;
    private final GlobalBannerServiceImpl globalBannerService;

    @Value("${paypal.sandbox-url}")
    private String paypalSandboxUrl;

    @Value("${paypal.seller-email}")
    private String paypalSellerEmail;

    @Value("${paypal.currency}")
    private String paypalCurrency;

    @Value("${app.base-url}")
    private String baseUrl;

    public OrderController(
            OrderServiceImpl orderServiceImpl,
            UserService userService,
            PromotionService promotionService,
            GlobalBannerServiceImpl globalBannerService
    ) {
        this.orderServiceImpl = orderServiceImpl;
        this.userService = userService;
        this.promotionService = promotionService;
        this.globalBannerService = globalBannerService;
    }

    @GetMapping("/checkout")
    public String checkout(
            Authentication authentication,
            Model model,
            HttpSession session,
            @ModelAttribute(CartController.CART) Cart cart
    ) {
        model.addAttribute("cart", cart);

        if (cart == null || cart.getItems().isEmpty()) {
            globalBannerService.warning(
                    session,
                    "error.cart.empty"
            );

            return "redirect:/cart";
        }

        boolean authenticated = isAuthenticated(authentication);
        String deliveryAddress = authenticated
                ? userService.findByLogin(authentication.getName())
                .map(User::getDeliveryAddress)
                .orElse(null)
                : null;
        BigDecimal originalPrice = cart.getTotalPrice();
        BigDecimal discountAmount =
                promotionService.calculateDiscount(
                        cart.getItems(),
                        authenticated
                );
        String discountLabel =
                promotionService.getAppliedDiscountLabel(
                        cart.getItems(),
                        authenticated
                );
        BigDecimal finalPrice =
                promotionService.calculateFinalPrice(
                        cart.getItems(),
                        authenticated
                );
        boolean freeDelivery =
                promotionService.isFreeDeliveryApplied(
                        cart.getItems(),
                        authenticated
                );
        BigDecimal deliveryFee =
                freeDelivery
                        ? BigDecimal.ZERO
                        : promotionService.getStandardDeliveryFee();

        model.addAttribute("cart", cart);
        model.addAttribute("deliveryAddress", deliveryAddress);
        model.addAttribute("originalPrice", originalPrice);
        model.addAttribute("discountAmount", discountAmount);
        model.addAttribute("discountLabel", discountLabel);
        model.addAttribute("deliveryFee", deliveryFee);
        model.addAttribute("finalPrice", finalPrice);
        model.addAttribute("freeDelivery", freeDelivery);
        model.addAttribute(
                "standardDeliveryFee",
                promotionService.getStandardDeliveryFee()
        );

        model.addAttribute("titleKey", "page.checkout");

        return "order/checkout";
    }

    @PostMapping("/confirm")
    public String confirmOrder(
            Authentication authentication,
            HttpSession session,
            @ModelAttribute(CartController.CART) Cart cart
    ) {
        try {
            User user = userService
                    .findByLogin(authentication.getName())
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "error.user.notFound"
                            )
                    );

            Order order = orderServiceImpl.validateOrder(
                    cart,
                    user,
                    isAuthenticated(authentication)
            );

            globalBannerService.success(
                    session,
                    "message.order.confirmed"
            );

            return "redirect:/order/" + order.getId();

        } catch (IllegalArgumentException exception) {
            globalBannerService.error(
                    session,
                    exception.getMessage()
            );

            return "redirect:/order/checkout";
        }
    }

    @GetMapping("/{id}")
    public String orderDetails(
            @PathVariable Long id,
            Authentication authentication,
            Model model,
            HttpSession session
    ) {
        Optional<Order> orderOpt =
                findOrderForCurrentUser(id, authentication);

        if (orderOpt.isEmpty()) {
            globalBannerService.error(
                    session,
                    "error.order.notFound"
            );

            return "redirect:/order";
        }

        Order order = orderOpt.get();

        model.addAttribute("order", order);
        model.addAttribute("paypalSandboxUrl", paypalSandboxUrl);
        model.addAttribute("paypalSellerEmail", paypalSellerEmail);
        model.addAttribute("paypalCurrency", paypalCurrency);
        model.addAttribute("baseUrl", baseUrl);
        model.addAttribute("titleKey", "page.orderDetails");
        return "order/details";
    }

    @GetMapping("/{id}/payment/success")
    public String paymentSuccess(
            @PathVariable Long id,
            Authentication authentication,
            HttpSession session
    ) {
        Optional<Order> orderOpt =
                findOrderForCurrentUser(id, authentication);

        if (orderOpt.isEmpty()) {
            globalBannerService.error(
                    session,
                    "error.order.notFound"
            );

            return "redirect:/order";
        }

        if ("PAID".equals(orderOpt.get().getStatus())) {
            globalBannerService.success(
                    session,
                    "message.order.paymentValidated"
            );
        } else {
            globalBannerService.info(
                    session,
                    "message.order.paymentPendingVerification"
            );
        }

        return "redirect:/order/" + id;
    }

    @GetMapping("/{id}/payment/cancel")
    public String paymentCancel(
            @PathVariable Long id,
            Authentication authentication,
            HttpSession session
    ) {
        if (findOrderForCurrentUser(id, authentication).isEmpty()) {
            globalBannerService.error(
                    session,
                    "error.order.notFound"
            );

            return "redirect:/order";
        }

        globalBannerService.warning(
                session,
                "message.order.paymentCancelled"
        );

        return "redirect:/order/" + id;
    }

    @GetMapping
    public String listOrders(
            Authentication authentication,
            Model model
    ) {
        List<Order> orders =
                orderServiceImpl.findOrdersForUser(
                        authentication.getName()
                );

        model.addAttribute("orders", orders);
        model.addAttribute("titleKey", "page.orders");
        return "order/list";
    }

    @PostMapping("/{id}/cancel")
    public String cancelOrder(
            @PathVariable Long id,
            Authentication authentication,
            HttpSession session
    ) {
        try {
            orderServiceImpl.cancelOrder(
                    id,
                    authentication.getName()
            );

            globalBannerService.success(
                    session,
                    "message.order.cancelled"
            );

        } catch (IllegalArgumentException exception) {
            globalBannerService.error(
                    session,
                    exception.getMessage()
            );
        }

        return "redirect:/order";
    }

    private Optional<Order> findOrderForCurrentUser(
            Long id,
            Authentication authentication
    ) {
        return orderServiceImpl.findOrderForUser(
                id,
                authentication.getName()
        );
    }

    private boolean isAuthenticated(
            Authentication authentication
    ) {
        return authentication != null
                && authentication.isAuthenticated()
                && !(authentication
                instanceof AnonymousAuthenticationToken);
    }
}
