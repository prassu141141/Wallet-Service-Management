package com.example.wallet.wallet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.wallet.exception.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private WalletTransactionRepository transactionRepository;

    @InjectMocks
    private WalletService service;

    private Wallet walletWithBalance(String balance) {
        Wallet wallet = new Wallet(7L);
        wallet.setId(1L);
        wallet.setBalance(new BigDecimal(balance));
        return wallet;
    }

    @Test
    void deposit_addsToBalanceAndRecordsTransaction() {
        Wallet wallet = walletWithBalance("100.00");
        when(walletRepository.findByUserId(7L)).thenReturn(Optional.of(wallet));
        when(walletRepository.saveAndFlush(any(Wallet.class))).thenAnswer(inv -> inv.getArgument(0));

        Wallet result = service.deposit(7L, new BigDecimal("50.25"));

        assertEquals(new BigDecimal("150.25"), result.getBalance());

        ArgumentCaptor<WalletTransaction> captor = ArgumentCaptor.forClass(WalletTransaction.class);
        verify(transactionRepository).save(captor.capture());
        WalletTransaction recorded = captor.getValue();
        assertEquals(TransactionType.DEPOSIT, recorded.getType());
        assertEquals(new BigDecimal("50.25"), recorded.getAmount());
        assertEquals(new BigDecimal("150.25"), recorded.getBalanceAfter());
    }

    @Test
    void deposit_withZeroAmount_isRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.deposit(7L, BigDecimal.ZERO));

        verify(walletRepository, never()).saveAndFlush(any(Wallet.class));
    }

    @Test
    void deposit_withNegativeAmount_isRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.deposit(7L, new BigDecimal("-5.00")));

        verify(transactionRepository, never()).save(any(WalletTransaction.class));
    }

    @Test
    void getWallet_whenMissing_throwsNotFound() {
        when(walletRepository.findByUserId(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.getWallet(99L));
    }
}
