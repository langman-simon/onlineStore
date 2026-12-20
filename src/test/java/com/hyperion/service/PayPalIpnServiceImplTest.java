package com.hyperion.service;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.doThrow;

class PayPalIpnServiceImplTest {

    private OrderServiceImpl orderServiceImpl;
    private PayPalIpnService payPalIpnService;
    private HttpServer server;
    private String paypalResponse;
    private int paypalStatus;

    @BeforeEach
    void setUp() throws IOException {
        orderServiceImpl = mock(OrderServiceImpl.class);
        paypalResponse = "VERIFIED";
        paypalStatus = 200;

        server = HttpServer.create(new InetSocketAddress(0), 0);

        server.createContext("/paypal", exchange -> {
            byte[] response =
                    paypalResponse.getBytes(StandardCharsets.UTF_8);

            exchange.sendResponseHeaders(paypalStatus, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });

        server.start();

        payPalIpnService = new PayPalIpnServiceImpl(
                orderServiceImpl,
                "http://localhost:"
                        + server.getAddress().getPort()
                        + "/paypal",
                "seller@example.com",
                "EUR"
        );
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    // Tests de validation du contenu des notifications IPN

    @Test
    void shouldIgnoreNullBody() throws Exception {
        payPalIpnService.process(null);

        verifyNoInteractions(orderServiceImpl);
    }

    @Test
    void shouldIgnoreEmptyBody() throws Exception {
        payPalIpnService.process(new byte[0]);

        verifyNoInteractions(orderServiceImpl);
    }

    // Tests de vérification de l'authenticité et des informations du paiement

    @Test
    void shouldIgnoreInvalidPaypalVerification() throws Exception {
        paypalResponse = "INVALID";

        payPalIpnService.process(validPayload());

        verifyNoInteractions(orderServiceImpl);
    }

    @Test
    void shouldIgnorePaymentWithWrongSellerEmail() throws Exception {
        String payload = validPayloadString()
                .replace(
                        "seller%40example.com",
                        "other%40example.com"
                );

        payPalIpnService.process(
                payload.getBytes(StandardCharsets.UTF_8)
        );

        verifyNoInteractions(orderServiceImpl);
    }

    @Test
    void shouldIgnorePaymentWithWrongCurrency() throws Exception {
        String payload = validPayloadString()
                .replace(
                        "mc_currency=EUR",
                        "mc_currency=USD"
                );

        payPalIpnService.process(
                payload.getBytes(StandardCharsets.UTF_8)
        );

        verifyNoInteractions(orderServiceImpl);
    }

    @Test
    void shouldIgnorePaymentThatIsNotCompleted() throws Exception {
        String payload = validPayloadString()
                .replace(
                        "payment_status=Completed",
                        "payment_status=Pending"
                );

        payPalIpnService.process(
                payload.getBytes(StandardCharsets.UTF_8)
        );

        verifyNoInteractions(orderServiceImpl);
    }

    // Test de validation d'un paiement PayPal conforme

    @Test
    void shouldValidateCompletedPayment() throws Exception {
        payPalIpnService.process(validPayload());

        verify(orderServiceImpl).validatePayment(
                42L,
                new BigDecimal("100.00"),
                "PAYPAL-123"
        );
    }

    // Tests de rejet des notifications dont un champ obligatoire est absent

    @ParameterizedTest
    @ValueSource(strings = {
            "&txn_id=PAYPAL-123",
            "&custom=42",
            "&mc_gross=100.00"
    })
    void shouldIgnorePaymentWithMissingRequiredField(String field) throws Exception {
        String payload = validPayloadString().replace(field, "");

        payPalIpnService.process(
                payload.getBytes(StandardCharsets.UTF_8)
        );

        verifyNoInteractions(orderServiceImpl);
    }

    // Tests de rejet des notifications dont un champ obligatoire est vide

    @ParameterizedTest
    @ValueSource(strings = {
            "txn_id",
            "custom",
            "mc_gross"
    })
    void shouldIgnorePaymentWithBlankRequiredField(String field)
            throws Exception {

        String payload = validPayloadString()
                .replaceFirst(field + "=[^&]*", field + "=");

        payPalIpnService.process(
                payload.getBytes(StandardCharsets.UTF_8)
        );

        verifyNoInteractions(orderServiceImpl);
    }

    // Tests de validation du format des données numériques

    @Test
    void shouldIgnoreInvalidOrderId() throws Exception {
        String payload = validPayloadString()
                .replace("custom=42", "custom=invalid");

        payPalIpnService.process(
                payload.getBytes(StandardCharsets.UTF_8)
        );

        verifyNoInteractions(orderServiceImpl);
    }

    @Test
    void shouldIgnoreInvalidPaymentAmount() throws Exception {
        String payload = validPayloadString()
                .replace("mc_gross=100.00", "mc_gross=invalid");

        payPalIpnService.process(
                payload.getBytes(StandardCharsets.UTF_8)
        );

        verifyNoInteractions(orderServiceImpl);
    }

    // Test de gestion d'une erreur métier lors de la validation du paiement

    @Test
    void shouldHandleOrderValidationFailure() throws Exception {
        doThrow(new IllegalArgumentException("Invalid payment"))
                .when(orderServiceImpl)
                .validatePayment(
                        42L,
                        new BigDecimal("100.00"),
                        "PAYPAL-123"
                );

        payPalIpnService.process(validPayload());

        verify(orderServiceImpl).validatePayment(
                42L,
                new BigDecimal("100.00"),
                "PAYPAL-123"
        );
    }

    // Test de traitement d'un paramètre IPN sans valeur associée

    @Test
    void shouldHandleParameterWithoutValue() throws Exception {
        String payload = validPayloadString() + "&extra";

        payPalIpnService.process(
                payload.getBytes(StandardCharsets.UTF_8)
        );

        verify(orderServiceImpl).validatePayment(
                42L,
                new BigDecimal("100.00"),
                "PAYPAL-123"
        );
    }

    // Test de rejet d'une réponse HTTP incorrecte du serveur PayPal

    @Test
    void shouldIgnoreUnsuccessfulHttpResponse() throws Exception {
        paypalStatus = 500;

        payPalIpnService.process(validPayload());

        verifyNoInteractions(orderServiceImpl);
    }

    // Méthodes utilitaires de construction des notifications IPN

    private byte[] validPayload() {
        return validPayloadString()
                .getBytes(StandardCharsets.UTF_8);
    }

    private String validPayloadString() {
        return "payment_status=Completed"
                + "&receiver_email=seller%40example.com"
                + "&mc_currency=EUR"
                + "&txn_id=PAYPAL-123"
                + "&custom=42"
                + "&mc_gross=100.00";
    }
}
