import { test } from 'node:test';
import assert from 'node:assert/strict';
import { formatPhone, phoneDigits, validPhone } from '../src/modules/account/phone.mjs';

test('formata fixo, celular e valores parciais mantendo só os dígitos no envio', () => {
  assert.equal(formatPhone(''), '');
  assert.equal(formatPhone('85'), '(85');
  assert.equal(formatPhone('85987654321'), '(85) 98765-4321');
  assert.equal(formatPhone('8533334444'), '(85) 3333-4444');
  assert.equal(formatPhone('(85) 98765-4321'), '(85) 98765-4321');
  assert.equal(phoneDigits('(85) 98765-4321'), '85987654321');
});

test("valida telefone completo com DDD", () => {
  assert.equal(validPhone("11999999999"), true);
  assert.equal(validPhone("1133334444"), true);
  assert.equal(validPhone("1199999"), false);
  assert.equal(validPhone("1101234567"), false);
});
