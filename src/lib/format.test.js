import { describe, expect, it } from 'vitest';
import { csvCell, formatMoney, initialsOf, toCsv, titleCase } from './format';

describe('csvCell — spreadsheet formula injection guard', () => {
  it('prefixes formula-leading characters with an apostrophe', () => {
    expect(csvCell('=cmd|/c calc')).toBe('"\'=cmd|/c calc"');
    expect(csvCell('+1234')).toBe('"\'+1234"');
    expect(csvCell('@SUM(A1)')).toBe('"\'@SUM(A1)"');
    expect(csvCell('-10')).toBe('"\'-10"');
  });

  it('quotes and escapes regular values', () => {
    expect(csvCell('Olivia Bennett')).toBe('"Olivia Bennett"');
    expect(csvCell('say "hi"')).toBe('"say ""hi"""');
    expect(csvCell(null)).toBe('""');
  });
});

describe('toCsv', () => {
  it('joins headers and rows', () => {
    expect(toCsv(['A', 'B'], [['1', '2'], ['3', '4']])).toBe('"A","B"\n"1","2"\n"3","4"');
  });
});

describe('formatMoney', () => {
  it('formats NGN amounts with grouping', () => {
    expect(formatMoney(125000)).toContain('125,000');
    expect(formatMoney(0)).toContain('0');
  });
});

describe('initialsOf / titleCase', () => {
  it('derives initials', () => {
    expect(initialsOf('Olivia Bennett')).toBe('OB');
    expect(initialsOf('cher')).toBe('C');
  });
  it('title-cases enum values', () => {
    expect(titleCase('PARTIALLY_PAID')).toBe('Partially Paid');
    expect(titleCase('PRESENT')).toBe('Present');
  });
});
