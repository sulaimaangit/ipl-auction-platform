import { Pipe, PipeTransform } from '@angular/core';

/** Every amount in the app goes through here, so the currency is changed in one place. */
const RUPEES = new Intl.NumberFormat('en-IN', { maximumFractionDigits: 2 });

export function formatMoney(amount: number): string {
  return `₹${RUPEES.format(amount)}`;
}

@Pipe({ name: 'money' })
export class MoneyPipe implements PipeTransform {
  transform(amount: number | null | undefined): string {
    return amount === null || amount === undefined ? '' : formatMoney(amount);
  }
}
