import { test } from 'node:test';
import assert from 'node:assert/strict';
import { addDays, monthDays, shiftMonth, rentalDays } from '../src/modules/reservations/date-utils.mjs';

test('opera datas sem depender do fuso, inclusive virada de mês e ano bissexto', () => {
  assert.equal(addDays('2028-02-28', 1), '2028-02-29');
  assert.equal(addDays('2028-02-29', 1), '2028-03-01');
  assert.equal(shiftMonth('2027-12', 1), '2028-01');
  assert.equal(monthDays('2028-02').days.length, 29);
  assert.equal(monthDays('2028-02').offset, 2);
});

test('conta diárias sem incluir a devolução', () => {
  assert.equal(rentalDays('2028-02-28', '2028-03-02'), 3);
  assert.equal(rentalDays('2026-12-31', '2027-01-01'), 1);
  assert.equal(rentalDays('2026-12-01', '2026-12-01'), 0);
  assert.equal(rentalDays('', '2026-12-01'), 0);
});
