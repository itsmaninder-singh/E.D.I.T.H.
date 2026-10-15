import client from './client';

export function getMyWallet() {
  return client.get('/wallets/me').then((r) => r.data);
}
