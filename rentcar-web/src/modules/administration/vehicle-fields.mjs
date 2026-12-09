export function formatPlate(value) {
  const plate = value.toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 7);
  if (plate.length <= 3) return plate;
  return plate.slice(0, 3) + (plate.length < 5 || /[0-9]/.test(plate[4]) ? '-' : '') + plate.slice(3);
}
export function plateValue(value) {
  return value.toUpperCase().replace(/[^A-Z0-9]/g, '');
}
export function formatCurrency(value) {
  const digits = value.replace(/\D/g, '');
  if (!digits) return '';
  const cents = BigInt(digits);
  const integer = (cents / 100n).toString().replace(/\B(?=(\d{3})+(?!\d))/g, '.');
  return 'R$ ' + integer + ',' + (cents % 100n).toString().padStart(2, '0');
}
export function currencyCents(value) {
  const digits = value.replace(/\D/g, '');
  return digits ? BigInt(digits) : 0n;
}
