export function findAccountByEmail<T extends {email: string}>(accounts: T[], email: string): T | null;
