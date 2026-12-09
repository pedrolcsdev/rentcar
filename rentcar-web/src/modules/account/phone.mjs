export function phoneDigits(value) {
  return value.replace(/\D/g, '').slice(0, 11);
}

export function formatPhone(value) {
  const digits = phoneDigits(value);
  if (!digits) return '';
  if (digits.length <= 2) return '(' + digits;
  const area = '(' + digits.slice(0, 2) + ') ';
  const number = digits.slice(2);
  const split = digits.length > 10 ? 5 : 4;
  return area + number.slice(0, split) + (number.length > split ? '-' + number.slice(split) : '');
}

export function validPhone(value) {
  return /^[1-9][0-9](?:[2-5][0-9]{7}|9[0-9]{8})$/.test(value);
}
