export function addDays(day, amount) {
  const value = new Date(day + 'T00:00:00Z');
  value.setUTCDate(value.getUTCDate() + amount);
  return value.toISOString().slice(0, 10);
}
export function monthDays(month) {
  const first = new Date(month + '-01T00:00:00Z');
  const count = new Date(Date.UTC(first.getUTCFullYear(), first.getUTCMonth() + 1, 0)).getUTCDate();
  return { offset: first.getUTCDay(), days: Array.from({ length: count }, (_, i) => month + '-' + String(i + 1).padStart(2, '0')) };
}
export function shiftMonth(month, amount) {
  const value = new Date(month + '-01T00:00:00Z');
  value.setUTCMonth(value.getUTCMonth() + amount);
  return value.toISOString().slice(0, 7);
}
export function rentalDays(start, end) {
  if (!start || !end) return 0;
  const difference = (Date.parse(end + 'T00:00:00Z') - Date.parse(start + 'T00:00:00Z')) / 86400000;
  return Number.isFinite(difference) && difference > 0 ? difference : 0;
}
