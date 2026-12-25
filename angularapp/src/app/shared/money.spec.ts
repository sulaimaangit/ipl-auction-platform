import { formatMoney, formatShortMoney } from './money';

describe('money', () => {
  it('groups digits the Indian way', () => {
    expect(formatMoney(1_300_000_000)).toBe('₹1,30,00,00,000');
  });

  it.each([
    [1_300_000_000, '₹130 crore'],
    [20_500_000, '₹2.05 crore'],
    [3_000_000, '₹30 lakh'],
    [20_500_001, '₹2,05,00,001'],
    [1500, '₹1,500'],
    [0, '₹0'],
  ])('shortens %d without rounding it', (amount, text) => {
    expect(formatShortMoney(amount)).toBe(text);
  });
});
