export function findAccountByEmail(accounts, email) {
  const normalized = email.trim().toLocaleLowerCase('en-US');
  const matches = accounts.filter(account => account.email.trim().toLocaleLowerCase('en-US') === normalized);
  return matches.length === 1 ? matches[0] : null;
}
