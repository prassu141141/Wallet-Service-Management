package com.example.wallet.wallet.dto;

import java.math.BigDecimal;

import com.example.wallet.wallet.Wallet;

public record WalletResponse(Long walletId, BigDecimal balance, String currency) {

    public static WalletResponse from(Wallet wallet) {
        return new WalletResponse(wallet.getId(), wallet.getBalance(), wallet.getCurrency());
    }
}
