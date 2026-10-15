import client from './client';

export function freezeWallet(email) {
  return client.post(`/admin/users/${email}/freeze-wallet`).then((r) => r.data);
}

export function unfreezeWallet(email) {
  return client.post(`/admin/users/${email}/unfreeze-wallet`).then((r) => r.data);
}

export function blacklistUser(email) {
  return client.post(`/admin/users/${email}/blacklist`).then((r) => r.data);
}

export function searchTransactions(status, page = 0, size = 20) {
  return client
    .get('/admin/transactions/search', { params: { status: status || undefined, page, size } })
    .then((r) => r.data);
}

export function reverseTransaction(id) {
  return client.post(`/admin/transactions/${id}/reverse`).then((r) => r.data);
}

export function getFraudAlerts() {
  return client.get('/admin/fraud-alerts').then((r) => r.data);
}

export function getAuditLogs(page = 0, size = 50) {
  return client.get('/admin/audit-logs', { params: { page, size } }).then((r) => r.data);
}

export function runReconciliation() {
  return client.post('/admin/reconciliation/run').then((r) => r.data);
}

export function getReconciliationIssues() {
  return client.get('/admin/reconciliation/issues').then((r) => r.data);
}

export function getDailyVolume(days = 7) {
  return client.get('/admin/analytics/daily-volume', { params: { days } }).then((r) => r.data);
}

export function getTopUsers(limit = 5) {
  return client.get('/admin/analytics/top-users', { params: { limit } }).then((r) => r.data);
}

export function getSuccessRate() {
  return client.get('/admin/analytics/success-rate').then((r) => r.data);
}

export function getAveragePayment() {
  return client.get('/admin/analytics/average-payment').then((r) => r.data);
}

export function getPeakHour() {
  return client.get('/admin/analytics/peak-hour').then((r) => r.data);
}
