package com.example.wallet.wallet;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.wallet.exception.ResourceNotFoundException;

@Service
public class WalletService {

    private final WalletRepository walletRepository;
    private final WalletTransactionRepository transactionRepository;

    public WalletService(WalletRepository walletRepository, WalletTransactionRepository transactionRepository) {
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional(readOnly = true)
    public Wallet getWallet(Long userId) {
        return findWallet(userId);
    }

    /**
     * Adds money and records it in the history, in one transaction.
     * If another request changed this wallet in the meantime, the @Version check
     * fails and the caller gets a 409, so no update is silently lost.
     */
    @Transactional
    public Wallet deposit(Long userId, BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Deposit amount must be positive");
        }
        Wallet wallet = findWallet(userId);
        wallet.setBalance(wallet.getBalance().add(amount));
        Wallet saved = walletRepository.saveAndFlush(wallet);
        transactionRepository.save(
                new WalletTransaction(saved.getId(), TransactionType.DEPOSIT, amount, saved.getBalance()));
        return saved;
    }

    @Transactional(readOnly = true)
    public List<WalletTransaction> getTransactions(Long userId) {
        Wallet wallet = findWallet(userId);
        return transactionRepository.findByWalletIdOrderByCreatedAtDescIdDesc(wallet.getId());
    }

    private Wallet findWallet(Long userId) {
        return walletRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet not found"));
    }
}
