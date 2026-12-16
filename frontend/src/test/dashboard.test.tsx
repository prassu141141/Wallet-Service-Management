import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { callsTo, json, mockFetch, renderApp } from './helpers';

function walletBackend(startingBalance: number) {
  let balance = startingBalance;
  const transactions: unknown[] = [];

  return mockFetch((url, init) => {
    if (url.endsWith('/api/wallets/me/deposit') && init?.method === 'POST') {
      const { amount } = JSON.parse(String(init.body)) as { amount: number };
      balance += amount;
      transactions.unshift({
        id: transactions.length + 1,
        type: 'DEPOSIT',
        amount,
        balanceAfter: balance,
        createdAt: '2026-12-15T10:00:00Z',
      });
      return json({ walletId: 1, balance, currency: 'INR' });
    }
    if (url.endsWith('/api/wallets/me/transactions')) {
      return json(transactions);
    }
    return json({ walletId: 1, balance, currency: 'INR' });
  });
}

describe('dashboard', () => {
  beforeEach(() => {
    sessionStorage.setItem('wallet.token', 'test-token');
  });

  it('shows the balance and an empty history for a new wallet', async () => {
    walletBackend(0);

    renderApp('/');

    expect(await screen.findByLabelText('Current balance')).toHaveTextContent('0.00');
    expect(screen.getByText('No transactions yet.')).toBeInTheDocument();
  });

  it('deposits money and refreshes the balance and history', async () => {
    const fetchMock = walletBackend(100);
    const user = userEvent.setup();
    renderApp('/');

    await screen.findByLabelText('Current balance');
    await user.type(screen.getByLabelText('Amount'), '50.25');
    await user.click(screen.getByRole('button', { name: 'Deposit' }));

    expect(await screen.findByText(/Deposited/)).toBeInTheDocument();
    expect(screen.getByLabelText('Current balance')).toHaveTextContent('150.25');
    expect(await screen.findByRole('cell', { name: 'DEPOSIT' })).toBeInTheDocument();

    const depositCall = callsTo(fetchMock, '/deposit')[0];
    const init = depositCall[1] as RequestInit;
    expect((init.headers as Record<string, string>)['Authorization']).toBe('Bearer test-token');
    expect(JSON.parse(String(init.body))).toEqual({ amount: 50.25 });
  });

  it('rejects an invalid amount without calling the server', async () => {
    const fetchMock = walletBackend(100);
    const user = userEvent.setup();
    renderApp('/');

    await screen.findByLabelText('Current balance');
    await user.type(screen.getByLabelText('Amount'), '10.555');
    await user.click(screen.getByRole('button', { name: 'Deposit' }));

    expect(await screen.findByText(/at most 2 decimal places/)).toBeInTheDocument();
    expect(callsTo(fetchMock, '/deposit')).toHaveLength(0);
  });

  it('shows the field error returned by the server', async () => {
    mockFetch((url, init) => {
      if (url.endsWith('/deposit') && init?.method === 'POST') {
        return json({ title: 'Validation failed', detail: 'One or more fields are invalid', errors: { amount: 'amount must be at least 0.01' } }, 400);
      }
      if (url.endsWith('/transactions')) {
        return json([]);
      }
      return json({ walletId: 1, balance: 100, currency: 'INR' });
    });
    const user = userEvent.setup();
    renderApp('/');

    await screen.findByLabelText('Current balance');
    await user.type(screen.getByLabelText('Amount'), '5');
    await user.click(screen.getByRole('button', { name: 'Deposit' }));

    expect(await screen.findByText('amount must be at least 0.01')).toBeInTheDocument();
  });
});
