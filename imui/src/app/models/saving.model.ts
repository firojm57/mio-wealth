/** A saving account as the API returns it (`SavingVO`). */
export interface Saving {
  id: string;
  name: string;
  categoryCode: string;
  categoryName: string;
  amount: number;
  interestRate: number | null;
  savingDate: string;
  maturityDate: string | null;
  remarks: string | null;
  tags: string | null;
}

/** Create or update body (`SavingRequestVO`); dates are `yyyy-MM-dd`. */
export interface SavingRequest {
  name: string;
  categoryCode: string;
  amount: number | null;
  interestRate: number | null;
  savingDate: string;
  maturityDate: string | null;
  remarks: string;
  tags: string;
}
