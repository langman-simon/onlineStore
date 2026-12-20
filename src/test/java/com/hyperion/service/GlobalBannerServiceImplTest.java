package com.hyperion.service;

import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.MessageSource;
import org.springframework.web.servlet.i18n.SessionLocaleResolver;
import org.springframework.context.MessageSourceResolvable;

import java.util.Locale;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GlobalBannerServiceImplTest {

    private MessageSource messageSource;
    private HttpSession session;
    private GlobalBannerService bannerService;

    @BeforeEach
    void setUp() {
        messageSource = mock(MessageSource.class);
        session = mock(HttpSession.class);
        bannerService = new GlobalBannerServiceImpl(messageSource);
    }

    // Tests des messages de succès, d'erreur et d'information
    // ainsi que de la gestion de la langue en session.

    @Test
    void shouldStoreSuccessMessageInSession() {
        when(messageSource.getMessage(
                "message.saved",
                new Object[0],
                Locale.FRENCH
        )).thenReturn("Saved");

        bannerService.success(session, "message.saved");

        verify(session).setAttribute(
                "globalBannerMessage",
                "Saved"
        );
        verify(session).setAttribute(
                "globalBannerType",
                "success"
        );
    }

    @Test
    void shouldStoreErrorMessageInSession() {
        when(messageSource.getMessage(
                "message.error",
                new Object[0],
                Locale.FRENCH
        )).thenReturn("Error");

        bannerService.error(session, "message.error");

        verify(session).setAttribute(
                "globalBannerMessage",
                "Error"
        );
        verify(session).setAttribute(
                "globalBannerType",
                "error"
        );
    }

    @Test
    void shouldUseLocaleStoredInSession() {
        Locale locale = Locale.ENGLISH;
        when(session.getAttribute(
                SessionLocaleResolver.LOCALE_SESSION_ATTRIBUTE_NAME
        )).thenReturn(locale);
        when(messageSource.getMessage(
                "message.info",
                new Object[0],
                locale
        )).thenReturn("Information");

        bannerService.info(session, "message.info");

        verify(messageSource).getMessage(
                "message.info",
                new Object[0],
                locale
        );
        verify(session).setAttribute(
                "globalBannerType",
                "info"
        );
    }

    // Test de l'enregistrement des messages d'avertissement

    @Test
    void shouldStoreWarningMessageInSession() {
        when(messageSource.getMessage(
                "message.warning",
                new Object[0],
                Locale.FRENCH
        )).thenReturn("Warning");

        bannerService.warning(session, "message.warning");

        verify(session).setAttribute("globalBannerMessage", "Warning");
        verify(session).setAttribute("globalBannerType", "warning");
    }
    // Test de la résolution des messages d'erreur de validation

    @Test
    void shouldStoreResolvableErrorMessage() {
        MessageSourceResolvable message =
                mock(MessageSourceResolvable.class);

        when(messageSource.getMessage(message, Locale.FRENCH))
                .thenReturn("Validation error");

        bannerService.error(session, message);

        verify(session).setAttribute(
                "globalBannerMessage", "Validation error");

        verify(session).setAttribute("globalBannerType", "error");
    }

    // Vérification de la résolution des messages avec arguments dynamiques

    @Test
    void shouldResolveMessageWithArguments() {
        when(messageSource.getMessage(
                "message.welcome",
                new Object[]{"neo"},
                Locale.FRENCH
        )).thenReturn("Bonjour neo");

        bannerService.success(session, "message.welcome", "neo");

        verify(session).setAttribute("globalBannerMessage", "Bonjour neo");
        verify(session).setAttribute("globalBannerType", "success");
    }
}
