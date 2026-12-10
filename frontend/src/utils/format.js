const currency = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });

/** Formats a number (or numeric string) as Brazilian reais, e.g. "R$ 1.234,50". */
export function formatCurrency(value) {
  return currency.format(Number(value) || 0);
}

/**
 * Formats the date part of an API timestamp ("2026-12-10T12:00:00") as dd/MM/yyyy.
 * The string is read literally, never converted between time zones, so a transaction
 * always shows the calendar day it was recorded on.
 */
export function formatDate(dateTime) {
  const match = /^(\d{4})-(\d{2})-(\d{2})/.exec(dateTime || '');
  return match ? `${match[3]}/${match[2]}/${match[1]}` : 'Data inválida';
}

/** Returns the "yyyy-MM-dd" part of an API timestamp, suitable for <input type="date">. */
export function toDateInputValue(dateTime) {
  const match = /^(\d{4}-\d{2}-\d{2})/.exec(dateTime || '');
  return match ? match[1] : '';
}

/** Today's local date as "yyyy-MM-dd". */
export function todayInputValue(now = new Date()) {
  const pad = (n) => String(n).padStart(2, '0');
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
}

/**
 * Builds the timestamp sent to the API for a date chosen in the form.
 * Today keeps the current time of day; other days use noon so the value is stable.
 */
export function buildDateTime(dateValue, now = new Date()) {
  if (dateValue === todayInputValue(now)) {
    const pad = (n) => String(n).padStart(2, '0');
    return `${dateValue}T${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`;
  }
  return `${dateValue}T12:00:00`;
}

/**
 * Parses a user-typed amount ("12,50", "12.5", "1234") into a number with at most two decimals.
 * Returns null when the text is not a valid positive amount.
 */
export function parseAmount(text) {
  const normalized = String(text).trim().replace(',', '.');
  if (!/^\d+(\.\d{1,2})?$/.test(normalized)) return null;
  const value = Number(normalized);
  return value > 0 ? value : null;
}

/** Converts a monetary number to integer cents so sums are exact. */
export const toCents = (value) => Math.round(Number(value) * 100);

/** Short month label from "yyyy-MM", e.g. "dez". */
export function monthLabel(yearMonth) {
  const [year, month] = yearMonth.split('-').map(Number);
  return new Intl.DateTimeFormat('pt-BR', { month: 'short' })
    .format(new Date(year, month - 1, 1))
    .replace('.', '');
}

/** Up to two initials of a name, for avatars. */
export function initials(name) {
  const parts = (name || '').trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return '?';
  return (parts[0][0] + (parts[1] ? parts[1][0] : '')).toUpperCase();
}
