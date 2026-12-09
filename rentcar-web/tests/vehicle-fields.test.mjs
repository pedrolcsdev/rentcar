import { test } from 'node:test';
import assert from 'node:assert/strict';
import { formatPlate, plateValue, formatCurrency, currencyCents } from '../src/modules/administration/vehicle-fields.mjs';

test('formata placas antigas e Mercosul e remove pontuação no envio', () => {
  assert.equal(formatPlate('abc1234'), 'ABC-1234');
  assert.equal(formatPlate('abc1d23'), 'ABC1D23');
  assert.equal(plateValue('abc-1234'), 'ABC1234');
  assert.equal(formatPlate('abc1'), 'ABC-1');
});
test('formata reais por centavos sem perder os zeros', () => {
  assert.equal(formatCurrency(''), '');
  assert.equal(formatCurrency('1'), 'R$ 0,01');
  assert.equal(formatCurrency('123456'), 'R$ 1.234,56');
  assert.equal(currencyCents('R$ 1.234,56'), 123456n);
  assert.equal(currencyCents('R$ 0,00'), 0n);
});
