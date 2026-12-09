import { test } from 'node:test';
import assert from 'node:assert/strict';
import { findAccountByEmail } from '../src/modules/account/account-utils.mjs';

test('encontra conta pelo email sem depender de maiúsculas e rejeita resultados ambíguos', () => {
  const account = {email: 'Cliente@exemplo.com'};
  assert.equal(findAccountByEmail([account], ' cliente@exemplo.com '), account);
  assert.equal(findAccountByEmail([account], 'outro@exemplo.com'), null);
  assert.equal(findAccountByEmail([account, {email:'cliente@exemplo.com'}], account.email), null);
});
