package com.example.wallet.auth;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.wallet.auth.dto.LoginRequest;
import com.example.wallet.auth.dto.RegisterRequest;
import com.example.wallet.auth.dto.TokenResponse;
import com.example.wallet.exception.DuplicateResourceException;
import com.example.wallet.exception.InvalidCredentialsException;
import com.example.wallet.security.JwtService;
import com.example.wallet.user.Role;
import com.example.wallet.user.User;
import com.example.wallet.user.UserRepository;
import com.example.wallet.wallet.Wallet;
import com.example.wallet.wallet.WalletRepository;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, WalletRepository walletRepository,
                       PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.walletRepository = walletRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    // User and wallet are created in one transaction: either both exist or neither does
    @Transactional
    public User register(RegisterRequest request) {
        String email = normalise(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("An account with this email already exists");
        }
        User user = userRepository.save(new User(
                email,
                passwordEncoder.encode(request.password()),
                request.fullName().trim(),
                Role.USER));          // self-registration can only ever create a normal user
        walletRepository.save(new Wallet(user.getId()));
        return user;
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest request) {
        // Same error for "no such user" and "wrong password" so attackers cannot probe for accounts
        User user = userRepository.findByEmail(normalise(request.email()))
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new InvalidCredentialsException("Invalid email or password"));
        return TokenResponse.bearer(jwtService.issueToken(user), jwtService.getTtlSeconds());
    }

    private String normalise(String email) {
        return email.trim().toLowerCase();
    }
}
