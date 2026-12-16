import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { callsTo, json, mockFetch, renderApp } from './helpers';

describe('authentication flow', () => {
  it('sends logged-out visitors to the login page', async () => {
    mockFetch(() => json({}));

    renderApp('/');

    expect(await screen.findByRole('heading', { name: 'Log in' })).toBeInTheDocument();
  });

  it('shows the server message when the credentials are wrong', async () => {
    mockFetch(() => json({ title: 'Unauthorized', detail: 'Invalid email or password' }, 401));
    const user = userEvent.setup();
    renderApp('/login');

    await user.type(screen.getByLabelText('Email'), 'sai@example.com');
    await user.type(screen.getByLabelText('Password'), 'wrong-password');
    await user.click(screen.getByRole('button', { name: 'Log in' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Invalid email or password');
  });

  it('logs in and shows the wallet dashboard', async () => {
    mockFetch((url) => {
      if (url.endsWith('/api/auth/login')) {
        return json({ accessToken: 'test-token', tokenType: 'Bearer', expiresIn: 3600 });
      }
      if (url.endsWith('/api/wallets/me')) {
        return json({ walletId: 1, balance: 250.5, currency: 'INR' });
      }
      return json([]);
    });
    const user = userEvent.setup();
    renderApp('/login');

    await user.type(screen.getByLabelText('Email'), 'sai@example.com');
    await user.type(screen.getByLabelText('Password'), 'password123');
    await user.click(screen.getByRole('button', { name: 'Log in' }));

    expect(await screen.findByLabelText('Current balance')).toHaveTextContent('250.50');
    expect(sessionStorage.getItem('wallet.token')).toBe('test-token');
  });

  it('validates the registration form in the browser before calling the server', async () => {
    const fetchMock = mockFetch(() => json({}));
    const user = userEvent.setup();
    renderApp('/register');

    await user.type(screen.getByLabelText('Full name'), 'Sai');
    await user.type(screen.getByLabelText('Email'), 'not-an-email');
    await user.type(screen.getByLabelText('Password'), 'short');
    await user.click(screen.getByRole('button', { name: 'Create account' }));

    expect(await screen.findByText('Enter a valid email address')).toBeInTheDocument();
    expect(screen.getByText('Password must be at least 8 characters')).toBeInTheDocument();
    expect(callsTo(fetchMock, '/api/auth/register')).toHaveLength(0);
  });

  it('logs the user out when the token is rejected', async () => {
    sessionStorage.setItem('wallet.token', 'expired-token');
    mockFetch(() => json({}, 401));

    renderApp('/');

    expect(await screen.findByText('Your session expired. Please log in again.')).toBeInTheDocument();
    expect(sessionStorage.getItem('wallet.token')).toBeNull();
  });
});
