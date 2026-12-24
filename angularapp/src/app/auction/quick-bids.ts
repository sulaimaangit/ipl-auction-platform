/** Rounds to a figure people would say out loud: 1, 2, 2.5 or 5 followed by zeros. */
function roundStep(value: number): number {
  const power = 10 ** Math.floor(Math.log10(value));
  const nearest = [1, 2, 2.5, 5, 10].reduce((best, step) =>
    Math.abs(step * power - value) < Math.abs(best * power - value) ? step : best,
  );
  return nearest * power;
}

/** The lowest allowed bid and a few higher ones, in steps that suit the price. */
export function quickBids(minimum: number): number[] {
  const higher = [0.1, 0.25, 0.5].map((share) => minimum + Math.max(1, roundStep(minimum * share)));
  return [...new Set([minimum, ...higher])];
}
