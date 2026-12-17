/** Largest money amount the API stores: 13 digits before the decimal point, just under ₹10 lakh crore. */
export const MAX_AMOUNT = 9999999999999.99;

/** True when the amount is more than 0 and fits what the API stores. */
export const isValidAmount = (value: number | null | undefined): boolean => !!value && value > 0 && value <= MAX_AMOUNT;
