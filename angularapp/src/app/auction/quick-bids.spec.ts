import { quickBids } from './quick-bids';

describe('quickBids', () => {
  it.each([
    [2000, [2000, 2200, 2500, 3000]],
    [2550, [2550, 2800, 3050, 3550]],
    [20_000_000, [20_000_000, 22_000_000, 25_000_000, 30_000_000]],
    [1, [1, 2]],
  ])('suits a minimum of %d', (minimum, expected) => {
    expect(quickBids(minimum)).toEqual(expected);
  });
});
