import { useCallback, useEffect, useState } from 'react';
import { api, ApiError } from '../api/client';
import type { Wallet, WalletTransaction } from '../api/types';
import { useAuth } from '../auth/AuthContext';

/** Loads the wallet and its history, and exposes a deposit action that refreshes both. */
export function useWallet() {
  const { token } = useAuth();
  const [wallet, setWallet] = useState<Wallet | null>(null);
  const [transactions, setTransactions] = useState<WalletTransaction[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    if (!token) {
      return;
    }
    setLoading(true);
    setError(null);
    try {
      // Both requests are independent, so run them in parallel
      const [walletData, history] = await Promise.all([api.getWallet(token), api.getTransactions(token)]);
      setWallet(walletData);
      setTransactions(history);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Unexpected error');
    } finally {
      setLoading(false);
    }
  }, [token]);

  useEffect(() => {
    void load();
  }, [load]);

  const deposit = useCallback(
    async (amount: number) => {
      if (!token) {
        return;
      }
      await api.deposit(token, amount);
      await load();
    },
    [token, load],
  );

  return { wallet, transactions, loading, error, deposit, reload: load };
}
