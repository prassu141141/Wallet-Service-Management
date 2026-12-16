export interface TokenResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
}

export interface UserResponse {
  id: number;
  email: string;
  fullName: string;
}

export interface Wallet {
  walletId: number;
  balance: number;
  currency: string;
}

export interface WalletTransaction {
  id: number;
  type: string;
  amount: number;
  balanceAfter: number;
  createdAt: string;
}
