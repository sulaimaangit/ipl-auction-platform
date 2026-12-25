import { Pipe, PipeTransform } from '@angular/core';

/** Every amount in the app goes through here, so the currency is changed in one place. */
const RUPEES = new Intl.NumberFormat('en-IN', { maximumFractionDigits: 2 });

export const LAKH = 100_000;
export const CRORE = 100 * LAKH;

export function formatMoney(amount: number): string {
  return `₹${RUPEES.format(amount)}`;
}

/** Such as ₹2.05 crore. Never rounds: an amount that does not fit in two decimals is written in full. */
export function formatShortMoney(amount: number): string {
  const [size, unit] = amount >= CRORE ? [CRORE, 'crore'] : [LAKH, 'lakh'];
  return amount >= size && amount % (size / 100) === 0
    ? `${formatMoney(amount / size)} ${unit}`
    : formatMoney(amount);
}

@Pipe({ name: 'money' })
export class MoneyPipe implements PipeTransform {
  transform(amount: number | null | undefined, length: 'full' | 'short' = 'full'): string {
    if (amount === null || amount === undefined) {
      return '';
    }
    return length === 'short' ? formatShortMoney(amount) : formatMoney(amount);
  }
}
