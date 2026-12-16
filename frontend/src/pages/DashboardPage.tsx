import { useState, type FormEvent } from 'react';
import { ApiError } from '../api/client';
import { TextField } from '../components/TextField';
import { useWallet } from '../hooks/useWallet';
import { formatDateTime, formatMoney, parseAmount } from '../utils/format';

export default function DashboardPage() {
  const { wallet, transactions, loading, error, deposit } = useWallet();
  const [amount, setAmount] = useState('');
  const [amountError, setAmountError] = useState<string | undefined>();
  const [message, setMessage] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  async function handleDeposit(event: FormEvent) {
    event.preventDefault();
    setMessage(null);

    const value = parseAmount(amount);
    if (value === null) {
      setAmountError('Enter an amount greater than 0 with at most 2 decimal places');
      return;
    }

    setAmountError(undefined);
    setSubmitting(true);
    try {
      await deposit(value);
      setAmount('');
      setMessage(`Deposited ${formatMoney(value, wallet?.currency)}`);
    } catch (e) {
      if (e instanceof ApiError) {
        setAmountError(e.fieldErrors.amount ?? e.message);
      } else {
        setAmountError('Unexpected error');
      }
    } finally {
      setSubmitting(false);
    }
  }

  if (loading && !wallet) {
    return <p>Loading your wallet…</p>;
  }
  if (error && !wallet) {
    return (
      <p role="alert" className="form-error">
        {error}
      </p>
    );
  }
  if (!wallet) {
    return null;
  }

  return (
    <>
      <section className="card">
        <h2 className="muted">Balance</h2>
        <p className="balance" aria-label="Current balance">
          {formatMoney(wallet.balance, wallet.currency)}
        </p>
      </section>

      <section className="card">
        <h2>Add money</h2>
        <form onSubmit={handleDeposit} noValidate>
          <TextField
            id="amount"
            label="Amount"
            value={amount}
            onChange={setAmount}
            inputMode="decimal"
            placeholder="e.g. 500.00"
            error={amountError}
          />
          <button type="submit" disabled={submitting}>
            {submitting ? 'Depositing…' : 'Deposit'}
          </button>
        </form>
        <p role="status" className="notice">
          {message}
        </p>
      </section>

      <section className="card">
        <h2>Transactions</h2>
        {transactions.length === 0 ? (
          <p className="muted">No transactions yet.</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Date</th>
                  <th>Type</th>
                  <th className="num">Amount</th>
                  <th className="num">Balance after</th>
                </tr>
              </thead>
              <tbody>
                {transactions.map((t) => (
                  <tr key={t.id}>
                    <td>{formatDateTime(t.createdAt)}</td>
                    <td>{t.type}</td>
                    <td className="num">{formatMoney(t.amount, wallet.currency)}</td>
                    <td className="num">{formatMoney(t.balanceAfter, wallet.currency)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </>
  );
}
