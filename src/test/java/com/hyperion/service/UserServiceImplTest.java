package com.hyperion.service;

import com.hyperion.dataAccess.dao.UserDataAccess;
import com.hyperion.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.Optional;

class UserServiceImplTest {

    private UserDataAccess userDataAccess;
    private PasswordEncoder passwordEncoder;
    private UserServiceImpl userService;

    @BeforeEach
    void setUp() {
        userDataAccess = mock(UserDataAccess.class);
        passwordEncoder = mock(PasswordEncoder.class);
        userService = new UserServiceImpl(
                userDataAccess,
                passwordEncoder
        );
    }

    @Test
    void shouldHashPasswordBeforeRegistration() {
        User user = new User();
        user.setLogin("neo");

        when(userDataAccess.existsByLogin("neo"))
                .thenReturn(false);
        when(passwordEncoder.encode("secret123"))
                .thenReturn("hashed-password");
        when(userDataAccess.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        User saved = userService.register(
                user,
                "secret123"
        );

        assertThat(saved.getPassword())
                .isEqualTo("hashed-password");
        verify(passwordEncoder).encode("secret123");
        verify(userDataAccess).save(user);
    }

    @Test
    void shouldRejectDuplicateLoginOnRegistration() {
        User user = new User();
        user.setLogin("neo");

        when(userDataAccess.existsByLogin("neo"))
                .thenReturn(true);

        assertThatThrownBy(() ->
                userService.register(user, "secret123")
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("error.login.used");
    }

    @Test
    void shouldAuthenticateWithValidCredentials() {
        User user = new User();
        user.setLogin("neo");
        user.setPassword("hashed-password");

        when(userDataAccess.findByLogin("neo"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches("secret123", "hashed-password"))
                .thenReturn(true);

        assertThat(userService.authenticate("neo", "secret123"))
                .contains(user);
    }

    @Test
    void shouldRejectInvalidPassword() {
        User user = new User();
        user.setLogin("neo");
        user.setPassword("hashed-password");

        when(userDataAccess.findByLogin("neo"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches("wrong-password", "hashed-password"))
                .thenReturn(false);

        assertThat(userService.authenticate("neo", "wrong-password"))
                .isEmpty();
    }

    @Test
    void shouldRejectUnknownUser() {
        when(userDataAccess.findByLogin("unknown"))
                .thenReturn(Optional.empty());

        assertThat(userService.authenticate("unknown", "secret123"))
                .isEmpty();

        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void shouldReturnTrueWhenLoginExists() {
        when(userDataAccess.existsByLogin("neo"))
                .thenReturn(true);

        assertThat(userService.loginExists("neo")).isTrue();
    }

    @Test
    void shouldReturnFalseWhenLoginDoesNotExist() {
        when(userDataAccess.existsByLogin("unknown"))
                .thenReturn(false);

        assertThat(userService.loginExists("unknown")).isFalse();
    }

    @Test
    void shouldFindExistingUserByLogin() {
        User user = new User();
        user.setLogin("neo");

        when(userDataAccess.findByLogin("neo"))
                .thenReturn(Optional.of(user));

        assertThat(userService.findByLogin("neo"))
                .contains(user);
    }

    @Test
    void shouldReturnEmptyWhenUserNotFound() {
        when(userDataAccess.findByLogin("unknown"))
                .thenReturn(Optional.empty());

        assertThat(userService.findByLogin("unknown"))
                .isEmpty();
    }

    @Test
    void shouldUpdateUserProfile() {
        User user = new User();
        user.setLogin("neo");

        when(userDataAccess.findByLogin("neo"))
                .thenReturn(Optional.of(user));

        when(userDataAccess.existsByLogin("neo2"))
                .thenReturn(false);

        when(userDataAccess.save(user))
                .thenReturn(user);

        User updated = userService.updateProfile(
                "neo",
                "neo2",
                "Dupont",
                "Jean",
                "Rue de Namur 10",
                "jean@example.com",
                "0470123456",
                null
        );

        assertThat(updated.getLogin()).isEqualTo("neo2");
        assertThat(updated.getLastName()).isEqualTo("Dupont");
        assertThat(updated.getFirstName()).isEqualTo("Jean");
        assertThat(updated.getDeliveryAddress()).isEqualTo("Rue de Namur 10");
        assertThat(updated.getEmail()).isEqualTo("jean@example.com");
        assertThat(updated.getPhone()).isEqualTo("0470123456");
        assertThat(updated.getSecondaryPhone()).isNull();

        verify(userDataAccess).save(user);
    }

    @Test
    void shouldRejectDuplicateLoginOnProfileUpdate() {
        User user = new User();
        user.setLogin("neo");

        when(userDataAccess.findByLogin("neo"))
                .thenReturn(Optional.of(user));

        when(userDataAccess.existsByLogin("trinity"))
                .thenReturn(true);

        assertThatThrownBy(() -> userService.updateProfile(
                "neo", "trinity", "Dupont", "Jean",
                "Rue de Namur 10", "jean@example.com",
                "0470123456", null
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("error.login.used");
    }

    @Test
    void shouldRejectProfileUpdateForUnknownUser() {
        when(userDataAccess.findByLogin("unknown"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.updateProfile(
                "unknown", "neo", "Dupont", "Jean",
                "Rue de Namur 10", "jean@example.com",
                "0470123456", null
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("error.user.notFound");
    }

    @Test
    void shouldUpdateProfileWithoutChangingLogin() {
        User user = new User();
        user.setLogin("neo");

        when(userDataAccess.findByLogin("neo"))
                .thenReturn(Optional.of(user));

        when(userDataAccess.save(user))
                .thenReturn(user);

        User updated = userService.updateProfile(
                "neo", "neo", "Dupont", "Jean",
                "Rue de Namur 10", "jean@example.com",
                "0470123456", null
        );

        assertThat(updated.getLogin()).isEqualTo("neo");
        verify(userDataAccess).save(user);
    }


}
