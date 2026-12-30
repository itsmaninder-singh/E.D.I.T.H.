import client from './client';

export function registerUpiId(vpa) {
  return client.post('/upi-ids', { vpa }).then((r) => r.data);
}

export function submitPayment(receiverVpa, amount, idempotencyKey) {
  return client.post('/payments', { receiverVpa, amount, idempotencyKey }).then((r) => r.data);
}

export function listTransactions() {
  return client.get('/payments').then((r) => r.data);
}

export function getTransaction(id) {
  return client.get(`/payments/${id}`).then((r) => r.data);
}

export function exportTransactionsCsv() {
  return client.get('/payments/export', { responseType: 'blob' }).then((r) => r.data);
}

export function listFavoriteContacts() {
  return client.get('/contacts').then((r) => r.data);
}

export function addFavoriteContact(vpa, nickname) {
  return client.post('/contacts', { vpa, nickname }).then((r) => r.data);
}

export function removeFavoriteContact(id) {
  return client.delete(`/contacts/${id}`);
}
