import {
  buildDateTime, formatCurrency, formatDate, initials, monthLabel, parseAmount, toCents, toDateInputValue,
} from './format';

describe('parseAmount', () => {
  it.each([['12,50', 12.5], ['12.5', 12.5], ['1234', 1234], [' 0,01 ', 0.01]])('accepts %s', (text, expected) => {
    expect(parseAmount(text)).toBe(expected);
  });

  it.each(['', '0', '0,00', '-5', '1,234', 'abc', '1,2,3', '12e3'])('rejects "%s"', (text) => {
    expect(parseAmount(text)).toBeNull();
  });
});

describe('dates', () => {
  it('reads the calendar day literally, without time-zone conversion', () => {
    expect(formatDate('2026-12-10T00:00:00')).toBe('10/12/2026');
    expect(formatDate('2026-12-10T23:59:59')).toBe('10/12/2026');
    expect(toDateInputValue('2026-12-10T12:00:00')).toBe('2026-12-10');
  });

  it('flags invalid input', () => {
    expect(formatDate(undefined)).toBe('Data inválida');
    expect(formatDate('garbage')).toBe('Data inválida');
  });

  it('keeps the time of day for today and uses noon otherwise', () => {
    const now = new Date(2026, 11, 10, 9, 5, 7);
    expect(buildDateTime('2026-12-10', now)).toBe('2026-12-10T09:05:07');
    expect(buildDateTime('2026-12-01', now)).toBe('2026-12-01T12:00:00');
  });

  it('labels months', () => {
    expect(monthLabel('2026-12')).toBe('dez');
  });
});

describe('money', () => {
  it('formats Brazilian reais', () => {
    expect(formatCurrency(1234.5).replace(/\s/g, ' ')).toBe('R$ 1.234,50');
  });

  it('sums exactly through integer cents', () => {
    expect((toCents(0.1) + toCents(0.2)) / 100).toBe(0.3);
    expect(0.1 + 0.2).not.toBe(0.3); // the floating-point trap this avoids
  });
});

describe('initials', () => {
  it('uses up to two words', () => {
    expect(initials('maria eduarda brito')).toBe('ME');
    expect(initials('ana')).toBe('A');
    expect(initials('')).toBe('?');
  });
});
