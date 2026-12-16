import { formatMoney, parseAmount } from './format';

describe('parseAmount', () => {
  it('accepts whole numbers and up to two decimals', () => {
    expect(parseAmount('500')).toBe(500);
    expect(parseAmount('100.5')).toBe(100.5);
    expect(parseAmount(' 25.75 ')).toBe(25.75);
  });

  it.each(['', 'abc', '-5', '0', '0.00', '10.555', '1,000', '1e3'])('rejects %j', (input) => {
    expect(parseAmount(input)).toBeNull();
  });
});

describe('formatMoney', () => {
  it('formats rupees with Indian digit grouping', () => {
    expect(formatMoney(125000.5, 'INR')).toContain('1,25,000.50');
  });
});
