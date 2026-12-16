import type { TokenResponse, UserResponse, Wallet, WalletTransaction } from './types';

/** Error thrown for any failed API call. Carries the status and per-field validation messages. */
export class ApiError extends Error {
  readonly status: number;
  readonly fieldErrors: Record<string, string>;

  constructor(status: number, message: string, fieldErrors: Record<string, string> = {}) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

// The auth context registers a callback here, so an expired token logs the user out from one place
let unauthorizedHandler: (() => void) | null = null;

export function onUnauthorized(handler: (() => void) | null): void {
  unauthorizedHandler = handler;
}

interface RequestOptions {
  method?: string;
  body?: unknown;
  token?: string | null;
}

async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const headers: Record<string, string> = {};
  if (options.body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }
  if (options.token) {
    headers['Authorization'] = `Bearer ${options.token}`;
  }

  let response: Response;
  try {
    response = await fetch(path, {
      method: options.method ?? 'GET',
      headers,
      body: options.body !== undefined ? JSON.stringify(options.body) : undefined,
    });
  } catch {
    throw new ApiError(0, 'Cannot reach the server. Please try again.');
  }

  if (!response.ok) {
    // The backend sends RFC 7807 problem details: { title, detail, errors? }
    let message = 'Something went wrong. Please try again.';
    let fieldErrors: Record<string, string> = {};
    try {
      const problem = await response.json();
      message = problem.detail ?? problem.title ?? message;
      fieldErrors = problem.errors ?? {};
    } catch {
      // empty or non-JSON body (for example a bare 401): keep the default message
    }
    if (response.status === 401 && options.token) {
      unauthorizedHandler?.();
    }
    throw new ApiError(response.status, message, fieldErrors);
  }

  return (await response.json()) as T;
}

export const api = {
  register: (email: string, password: string, fullName: string) =>
    request<UserResponse>('/api/auth/register', { method: 'POST', body: { email, password, fullName } }),

  login: (email: string, password: string) =>
    request<TokenResponse>('/api/auth/login', { method: 'POST', body: { email, password } }),

  getWallet: (token: string) => request<Wallet>('/api/wallets/me', { token }),

  deposit: (token: string, amount: number) =>
    request<Wallet>('/api/wallets/me/deposit', { method: 'POST', body: { amount }, token }),

  getTransactions: (token: string) => request<WalletTransaction[]>('/api/wallets/me/transactions', { token }),
};
