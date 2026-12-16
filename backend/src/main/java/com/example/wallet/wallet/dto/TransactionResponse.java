package com.example.wallet.wallet.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.example.wallet.wallet.WalletTransaction;

public record TransactionResponse(Long id, String type, BigDecimal amount, BigDecimal balanceAfter, Instant createdAt) {

    public static TransactionResponse from(WalletTransaction t) {
        return new TransactionResponse(t.getId(), t.getType().name(), t.getAmount(), t.getBalanceAfter(), t.getCreatedAt());
    }
}
