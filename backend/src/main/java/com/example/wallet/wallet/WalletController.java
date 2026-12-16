package com.example.wallet.wallet;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.wallet.wallet.dto.DepositRequest;
import com.example.wallet.wallet.dto.TransactionResponse;
import com.example.wallet.wallet.dto.WalletResponse;

import jakarta.validation.Valid;

/**
 * Every endpoint works on "me": the user id comes from the verified token, never from the URL
 * or request body, so one user can never read or change another user's wallet.
 */
@RestController
@RequestMapping("/api/wallets/me")
public class WalletController {

    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @GetMapping
    public WalletResponse getWallet(@AuthenticationPrincipal Jwt jwt) {
        return WalletResponse.from(walletService.getWallet(userId(jwt)));
    }

    @PostMapping("/deposit")
    public WalletResponse deposit(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody DepositRequest request) {
        return WalletResponse.from(walletService.deposit(userId(jwt), request.amount()));
    }

    @GetMapping("/transactions")
    public List<TransactionResponse> transactions(@AuthenticationPrincipal Jwt jwt) {
        return walletService.getTransactions(userId(jwt)).stream()
                .map(TransactionResponse::from)
                .toList();
    }

    private Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
