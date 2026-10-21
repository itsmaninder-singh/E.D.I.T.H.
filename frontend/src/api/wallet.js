import client from './client';

export function getMyWallet() {
  return client.get('/wallets/me').then((r) => r.data);
}

export function replenishQuota(amount) {
  const params = amount ? { amount } : {};
  return client.post('/wallets/me/replenish-quota', null, { params }).then((r) => r.data);
}
