/** One holding: currentValue only while held; gain is unrealized while held, realized once sold. */
export interface InvestmentHolding {
  id: string;
  name: string;
  categoryCode: string;
  categoryName: string;
  quantity: number;
  unitPrice: number;
  buyingPrice: number;
  percentChange: number;
  investmentDate: string;
  sold: boolean;
  sellingPrice: number | null;
  soldDate: string | null;
  currentValue: number | null;
  gain: number;
  gainPercentage: number;
  remarks?: string;
  tags?: string;
}

export interface InvestmentDTO {
  assetName: string;
  categoryCode: string;
  buyingPrice: number;
  quantity?: number;
  unitPrice?: number;
  investmentDate?: string;
  percentChange?: number | null;
  remarks?: string;
  tags?: string;
}

export interface MarkSoldDTO {
  sellingPrice: number;
  soldDate?: string;
}

export interface InvestmentSummary {
  totalInvested: number;
  currentPortfolioValue: number;
  unrealizedProfitLoss: number;
  unrealizedProfitLossPercentage: number;
  realizedProfitLoss: number;
  realizedProfitLossPercentage: number;
  totalReturn: number;
  totalReturnPercentage: number;
  totalHoldingsCount: number;
  activeHoldingsCount: number;
  soldHoldingsCount: number;
}
