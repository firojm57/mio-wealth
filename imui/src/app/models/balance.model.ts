import { CategoryAmount } from './cash-flow.model';

export interface BalanceMetrics {
  totalAssets: number;
  totalLiabilities: number;
  netWorth: number;
  equityRatio: number;
  assetsByCategory: CategoryAmount[];
}

export interface AssetItem {
  id: string;
  name: string;
  symbol: string;
  domain: string;
  categoryCode: string;
  categoryName: string;
  amount: number;
  quantity: number;
  unitPrice: number;
  tags?: string;
  date?: string;
}

export interface LiabilityItem {
  id: string;
  name: string;
  domain: string;
  categoryCode: string;
  categoryName: string;
  amount: number;
  interestRate: number;
  remarks?: string;
  tags?: string;
  createdAt?: string;
}

export interface LiabilityRequest {
  name: string;
  categoryCode: string;
  amount: number;
  interestRate: number;
  remarks?: string;
  tags?: string;
}

/** @deprecated response of the deprecated GET /balance; use BalanceMetrics. */
export interface BalanceSummary {
  totalAssets: number;
  totalLiabilities: number;
  netWorth: number;
  equityRatio: number;
  assets: AssetItem[];
  liabilities: LiabilityItem[];
}
