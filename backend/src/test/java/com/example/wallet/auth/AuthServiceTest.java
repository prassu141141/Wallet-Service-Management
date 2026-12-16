package com.example.wallet.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.wallet.auth.dto.LoginRequest;
import com.example.wallet.auth.dto.RegisterRequest;
import com.example.wallet.exception.DuplicateResourceException;
import com.example.wallet.exception.InvalidCredentialsException;
import com.example.wallet.security.JwtService;
import com.example.wallet.user.Role;
import com.example.wallet.user.User;
import com.example.wallet.user.UserRepository;
import com.example.wallet.wallet.Wallet;
import com.example.wallet.wallet.WalletRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    void register_hashesPasswordNormalisesEmailAndCreatesWallet() {
        when(userRepository.existsByEmail("sai@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("HASHED");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        authService.register(new RegisterRequest("  Sai@Example.com ", "password123", "Sai"));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals("sai@example.com", captor.getValue().getEmail());
        assertEquals("HASHED", captor.getValue().getPasswordHash());
        assertEquals(Role.USER, captor.getValue().getRole());
        verify(walletRepository).save(any(Wallet.class));
    }

    @Test
    void register_withExistingEmail_isRejected() {
        when(userRepository.existsByEmail("sai@example.com")).thenReturn(true);

        assertThrows(DuplicateResourceException.class,
                () -> authService.register(new RegisterRequest("sai@example.com", "password123", "Sai")));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void login_withWrongPassword_isRejectedAndNoTokenIssued() {
        User user = new User("sai@example.com", "HASHED", "Sai", Role.USER);
        when(userRepository.findByEmail("sai@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-password", "HASHED")).thenReturn(false);

        assertThrows(InvalidCredentialsException.class,
                () -> authService.login(new LoginRequest("sai@example.com", "wrong-password")));

        verify(jwtService, never()).issueToken(any(User.class));
    }
}
