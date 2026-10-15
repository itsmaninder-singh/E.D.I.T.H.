import { useEffect, useState } from 'react';
import { submitPayment, listFavoriteContacts, exportTransactionsCsv } from '../api/payments';

const QUICK_AMOUNTS = [50, 100, 250, 500, 1000, 2000];

export default function PaymentPage() {
  const [receiverVpa, setReceiverVpa] = useState('');
  const [amount, setAmount] = useState('');
  const [contacts, setContacts] = useState([]);
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    listFavoriteContacts().then(setContacts).catch(() => {});
  }, []);

  async function handleSubmit(e) {
    e.preventDefault();
    setError('');
    setResult(null);
    setLoading(true);
    try {
      const idempotencyKey = crypto.randomUUID();
      const txn = await submitPayment(receiverVpa, Number(amount), idempotencyKey);
      setResult(txn);
      setAmount('');
    } catch (err) {
      setError(err.response?.data?.message || 'Payment submission failed. Check balance and limit.');
    } finally {
      setLoading(false);
    }
  }

  async function handleExport() {
    try {
      const blob = await exportTransactionsCsv();
      const url = window.URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `transactions-${new Date().toISOString().slice(0, 10)}.csv`;
      a.click();
      window.URL.revokeObjectURL(url);
    } catch (err) {
      alert('Could not export CSV: ' + (err.message || 'Error'));
    }
  }

  const isSuccess = result && (result.status === 'SUCCESS' || result.status === 'COMPLETED');

  return (
    <div className="page-container">
      <div className="page-header">
        <h1>Send Money</h1>
        <p>Instant peer-to-peer online transfer with cryptographic verification</p>
      </div>

      <form className="card" onSubmit={handleSubmit}>
        <h2>
          <span>💸</span>
          <span>Transfer Details</span>
        </h2>

        <label>Receiver UPI ID (VPA)</label>
        <input
          type="text"
          value={receiverVpa}
          onChange={(e) => setReceiverVpa(e.target.value)}
          placeholder="e.g. bob@demo or carol@demo"
          list="favorite-contacts"
          required
        />
        <datalist id="favorite-contacts">
          {contacts.map((c) => (
            <option key={c.id} value={c.vpa}>{c.nickname || c.vpa}</option>
          ))}
        </datalist>

        {contacts.length > 0 && (
          <div style={{ marginTop: 10 }}>
            <span style={{ fontSize: 11, color: '#94a3b8', textTransform: 'uppercase', fontWeight: 700 }}>
              Quick Contacts:
            </span>
            <div className="quick-pick">
              {contacts.map((c) => (
                <button
                  type="button"
                  key={c.id}
                  onClick={() => setReceiverVpa(c.vpa)}
                >
                  👤 {c.nickname || c.vpa}
                </button>
              ))}
            </div>
          </div>
        )}

        <label style={{ marginTop: 20 }}>Amount (₹)</label>
        <input
          type="number"
          step="0.01"
          min="0.01"
          value={amount}
          onChange={(e) => setAmount(e.target.value)}
          placeholder="0.00"
          required
        />

        <div className="amount-chips">
          {QUICK_AMOUNTS.map((amt) => (
            <div
              key={amt}
              className="amount-chip"
              onClick={() => setAmount(String(amt))}
            >
              +₹{amt}
            </div>
          ))}
        </div>

        {error && <div className="error-banner">❌ {error}</div>}

        {result && (
          <div className={isSuccess ? 'success-banner' : 'error-banner'} style={{ marginTop: 16 }}>
            {isSuccess ? (
              <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                <span style={{ fontSize: 22 }}>✅</span>
                <div>
                  <div style={{ fontWeight: 700 }}>Payment Successful!</div>
                  <div style={{ fontSize: 12, opacity: 0.9 }}>
                    Txn ID: {result.id} • Settled instantly
                  </div>
                </div>
              </div>
            ) : (
              <div>⚠️ Transaction {result.status}: {result.failureReason || 'Declined'}</div>
            )}
          </div>
        )}

        <button type="submit" disabled={loading}>
          {loading ? '⚡ Processing Transaction...' : 'Pay Now'}
        </button>
      </form>

      <div style={{ display: 'flex', justifyContent: 'flex-end', marginTop: 12 }}>
        <button className="link-button" onClick={handleExport}>
          📥 Download Transaction History (CSV)
        </button>
      </div>
    </div>
  );
}
